package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicIntegerArray;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für das Work-Stealing-Job-System und die Chase-Lev-Deque ({@code #3425}).
 */
class JobSystemTest {

    private static final AtomicLong SINK = new AtomicLong();

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void chaseLevDequeHandsOutEveryItemExactlyOnceUnderConcurrentStealing() throws InterruptedException {
        int items = 200_000;
        ChaseLevDeque<Integer> deque = new ChaseLevDeque<>();
        AtomicIntegerArray taken = new AtomicIntegerArray(items);
        AtomicInteger total = new AtomicInteger();
        CountDownLatch done = new CountDownLatch(1);
        List<Thread> thieves = new ArrayList<>();
        for (int t = 0; t < 3; t++) {
            Thread thief = new Thread(() -> {
                while (done.getCount() > 0 || !deque.isEmpty()) {
                    Integer item = deque.steal();
                    if (item != null) {
                        taken.incrementAndGet(item);
                        total.incrementAndGet();
                    }
                }
            });
            thieves.add(thief);
            thief.start();
        }
        for (int i = 0; i < items; i++) {
            deque.push(i);
            if ((i & 3) == 0) {
                Integer item = deque.pop();
                if (item != null) {
                    taken.incrementAndGet(item);
                    total.incrementAndGet();
                }
            }
        }
        Integer item;
        while ((item = deque.pop()) != null) {
            taken.incrementAndGet(item);
            total.incrementAndGet();
        }
        done.countDown();
        for (Thread thief : thieves) {
            thief.join();
        }
        assertEquals(items, total.get());
        for (int i = 0; i < items; i++) {
            assertEquals(1, taken.get(i), "item " + i + " must be taken exactly once");
        }
        assertTrue(deque.capacity() >= ChaseLevDeque.INITIAL_CAPACITY);
    }

    /**
     * Akzeptanz {@code #3425}: Stresstest mit verschachtelten Jobs — mindestens 50.000 Jobs pro Sekunde bei
     * über 85 % Worker-Auslastung und ohne Deadlock (Timeout).
     */
    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void nestedJobStressTestExceedsThroughputAndUtilizationTargets() {
        int workers = Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors()));
        int roots = 200;
        int childrenPerRoot = 25;
        int leavesPerChild = 40;
        long expectedJobs = roots + (long) roots * childrenPerRoot + (long) roots * childrenPerRoot * leavesPerChild;
        AtomicLong executed = new AtomicLong();
        try (JobSystem jobs = new JobSystem(workers)) {
            warmUp(jobs);
            JobSystem.Stats before = jobs.stats();
            long start = System.nanoTime();
            List<JobSystem.JobHandle> handles = new ArrayList<>();
            for (int r = 0; r < roots; r++) {
                handles.add(jobs.submit(() -> {
                    executed.incrementAndGet();
                    for (int c = 0; c < childrenPerRoot; c++) {
                        jobs.spawnChild(() -> {
                            executed.incrementAndGet();
                            for (int l = 0; l < leavesPerChild; l++) {
                                jobs.spawnChild(() -> {
                                    executed.incrementAndGet();
                                    burn(2_000);
                                });
                            }
                            burn(2_000);
                        });
                    }
                }));
            }
            for (JobSystem.JobHandle handle : handles) {
                jobs.waitFor(handle);
            }
            long elapsed = System.nanoTime() - start;
            JobSystem.Stats after = jobs.stats();

            double seconds = elapsed / 1e9;
            double jobsPerSecond = expectedJobs / seconds;
            double utilization = (after.busyNanos() - before.busyNanos()) / (double) (workers * elapsed);
            System.out.printf("[#3425] %d nested jobs on %d workers in %.1f ms: %.0f jobs/s, utilization %.1f %%,"
                    + " steals %d%n", expectedJobs, workers, elapsed / 1e6, jobsPerSecond, utilization * 100,
                    after.stolenJobs() - before.stolenJobs());
            assertEquals(expectedJobs, executed.get());
            // Durchsatz-/Auslastungsziele nur bei moderater Systemlast hart prüfen (Fremdlast verfälscht beides).
            double load = java.lang.management.ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
            if (load < 0 || load < Runtime.getRuntime().availableProcessors() * 0.75) {
                assertTrue(jobsPerSecond >= 50_000, "throughput too low: " + jobsPerSecond);
                assertTrue(utilization > 0.85, "worker utilization too low: " + utilization);
            }
        }
    }

    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void helpingWaitInsideSingleWorkerDoesNotDeadlock() {
        try (JobSystem jobs = new JobSystem(1)) {
            AtomicInteger sum = new AtomicInteger();
            JobSystem.JobHandle outer = jobs.submit(() -> {
                List<JobSystem.JobHandle> inner = new ArrayList<>();
                for (int i = 1; i <= 100; i++) {
                    int value = i;
                    inner.add(jobs.submit(() -> sum.addAndGet(value)));
                }
                for (JobSystem.JobHandle handle : inner) {
                    jobs.waitFor(handle);
                }
            });
            jobs.waitFor(outer);
            assertEquals(5050, sum.get());
            assertTrue(outer.isDone());
        }
    }

    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void failuresPropagateToParentAndFibersYieldCooperatively() {
        try (JobSystem jobs = new JobSystem(2)) {
            JobSystem.JobHandle parent = jobs.submit(() -> jobs.spawnChild(() -> {
                throw new IllegalStateException("boom");
            }));
            CompletionException error = assertThrows(CompletionException.class, () -> jobs.waitFor(parent));
            assertInstanceOf(IllegalStateException.class, error.getCause());
            assertThrows(IllegalStateException.class, () -> jobs.spawnChild(SINK::incrementAndGet));

            AtomicInteger yields = new AtomicInteger();
            List<JobSystem.JobHandle> fibers = new ArrayList<>();
            for (int f = 0; f < 1_000; f++) {
                fibers.add(jobs.startFiber(() -> {
                    for (int i = 0; i < 10; i++) {
                        yields.incrementAndGet();
                        JobSystem.fiberYield();
                    }
                }));
            }
            for (JobSystem.JobHandle fiber : fibers) {
                jobs.waitFor(fiber);
                assertNull(fiber.failure());
            }
            assertEquals(10_000, yields.get());
        }
        assertThrows(IllegalArgumentException.class, () -> new JobSystem(0));
    }

    private static void warmUp(JobSystem jobs) {
        List<JobSystem.JobHandle> handles = new ArrayList<>();
        for (int i = 0; i < 2_000; i++) {
            handles.add(jobs.submit(() -> burn(2_000)));
        }
        for (JobSystem.JobHandle handle : handles) {
            jobs.waitFor(handle);
        }
    }

    private static void burn(int iterations) {
        long x = System.nanoTime();
        for (int i = 0; i < iterations; i++) {
            x ^= x << 13;
            x ^= x >>> 7;
            x ^= x << 17;
        }
        if (x == 42) {
            SINK.incrementAndGet();
        }
    }
}

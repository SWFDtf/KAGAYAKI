package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLongArray;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link JobHandle} und wait-free DAG-Continuations ({@code #3440}).
 */
class JobHandleTest {

    /**
     * Akzeptanz {@code #3440}: 10.000 Diamond-Dependency-Graphen ({@code A -> {B, C} -> D}) lösen über
     * Continuation-Wakeups deterministisch und ohne verlorene Wakeups auf.
     */
    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void tenThousandDiamondGraphsResolveDeterministicallyWithoutLostWakeups() {
        final int diamonds = 10_000;
        AtomicLongArray results = new AtomicLongArray(diamonds);
        AtomicLongArray orderSeq = new AtomicLongArray(diamonds * 4);
        List<JobHandle> sinks = new ArrayList<>(diamonds);

        try (JobSystem jobs = new JobSystem(Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors())))) {
            long startNanos = System.nanoTime();
            for (int i = 0; i < diamonds; i++) {
                final int id = i;
                final int base = i * 4;
                AtomicInteger stepCounter = new AtomicInteger();

                JobHandle a = JobHandle.submit(jobs, () -> {
                    results.set(id, id + 1L);
                    orderSeq.set(base, stepCounter.incrementAndGet());
                });
                JobHandle b = JobHandle.submit(jobs, () -> {
                    results.addAndGet(id, 10L);
                    orderSeq.set(base + 1, stepCounter.incrementAndGet());
                }, a);
                JobHandle c = JobHandle.submit(jobs, () -> {
                    results.addAndGet(id, 100L);
                    orderSeq.set(base + 2, stepCounter.incrementAndGet());
                }, a);
                JobHandle d = JobHandle.submit(jobs, () -> {
                    results.addAndGet(id, 1_000L);
                    orderSeq.set(base + 3, stepCounter.incrementAndGet());
                }, b, c);
                sinks.add(d);
            }

            JobHandle.awaitAll(sinks);
            long elapsedMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);
            System.out.printf("[#3440] 10.000 Diamond-DAGs per Continuation aufgelöst in %d ms%n", elapsedMillis);
        }

        for (int i = 0; i < diamonds; i++) {
            assertTrue(sinks.get(i).isDone());
            assertNull(sinks.get(i).failure());
            assertEquals(i + 1L + 10L + 100L + 1_000L, results.get(i));

            int base = i * 4;
            long seqA = orderSeq.get(base);
            long seqB = orderSeq.get(base + 1);
            long seqC = orderSeq.get(base + 2);
            long seqD = orderSeq.get(base + 3);
            assertEquals(1L, seqA);
            assertTrue(seqB == 2L || seqB == 3L);
            assertTrue(seqC == 2L || seqC == 3L);
            assertEquals(4L, seqD);
        }
    }

    /**
     * Ergänzender Nachweis {@code #3440}: 10.000 Diamond-DAGs mit wartenden Virtual-Threads per
     * {@link JobHandle#await()} blockieren keine 10.000 OS-Threads (Continuation-Unmounting).
     */
    @Test
    @Timeout(value = 30, unit = TimeUnit.SECONDS)
    void tenThousandDiamondGraphsWithVirtualThreadAwaitWithoutOsThreadBlocking() throws InterruptedException {
        final int diamonds = 10_000;
        Executor virtualExec = task -> Thread.ofVirtual().start(task);
        ThreadMXBean mx = ManagementFactory.getThreadMXBean();
        int initialLiveThreads = mx.getThreadCount();
        AtomicInteger peakPlatformThreads = new AtomicInteger(initialLiveThreads);
        AtomicInteger completedDiamonds = new AtomicInteger();
        CountDownLatch allDone = new CountDownLatch(diamonds);

        for (int i = 0; i < diamonds; i++) {
            final int id = i;
            Thread.ofVirtual().start(() -> {
                JobHandle a = JobHandle.single();
                JobHandle b = JobHandle.single();
                JobHandle c = JobHandle.single();
                JobHandle d = JobHandle.single();

                virtualExec.execute(() -> {
                    a.signal();
                    virtualExec.execute(() -> {
                        a.await();
                        b.signal();
                    });
                    virtualExec.execute(() -> {
                        a.await();
                        c.signal();
                    });
                    virtualExec.execute(() -> {
                        b.await();
                        c.await();
                        d.signal();
                    });
                });

                d.await();
                if ((id & 255) == 0) {
                    peakPlatformThreads.accumulateAndGet(mx.getThreadCount(), Math::max);
                }
                completedDiamonds.incrementAndGet();
                allDone.countDown();
            });
        }

        assertTrue(allDone.await(25, TimeUnit.SECONDS), "Alle 10.000 Virtual-Thread-Diamonds müssen auflösen");
        assertEquals(diamonds, completedDiamonds.get());
        int threadGrowth = peakPlatformThreads.get() - initialLiveThreads;
        System.out.printf("[#3440] 10.000 Virtual-Thread-Diamonds: max OS-Thread-Zuwachs = %d%n", threadGrowth);
        assertTrue(threadGrowth < 512,
                "Virtual-Thread-await() darf keine OS-Threads proportional zu 10.000 Jobs binden: +" + threadGrowth);
    }

    @Test
    @Timeout(value = 20, unit = TimeUnit.SECONDS)
    void highContentionSignalAndAwaitRaceNeverLosesWakeup() throws InterruptedException {
        final int rounds = 25_000;
        AtomicInteger callbackCount = new AtomicInteger();
        for (int r = 0; r < rounds; r++) {
            JobHandle handle = JobHandle.withCount(2);
            CountDownLatch ready = new CountDownLatch(2);
            Thread t1 = new Thread(() -> {
                ready.countDown();
                handle.signal();
            });
            Thread t2 = new Thread(() -> {
                ready.countDown();
                handle.onComplete(callbackCount::incrementAndGet);
                handle.signal();
            });
            t1.start();
            t2.start();
            ready.await();
            handle.await();
            t1.join();
            t2.join();
        }
        assertEquals(rounds, callbackCount.get());
    }

    @Test
    void failurePropagationAndContractChecksWorkDeterministically() throws InterruptedException {
        JobHandle done = JobHandle.completed();
        assertTrue(done.isDone());
        assertEquals(0, done.remainingDependencies());
        done.await();
        assertThrows(IllegalStateException.class, done::signal);
        assertThrows(IllegalStateException.class, done::addDependency);

        JobHandle expandable = JobHandle.single();
        expandable.addDependency();
        assertEquals(2, expandable.remainingDependencies());
        assertFalse(expandable.signal());
        assertFalse(expandable.isDone());
        assertTrue(expandable.signal());
        assertTrue(expandable.isDone());

        JobHandle failedDep = JobHandle.single();
        failedDep.fail(new IllegalStateException("root-cause"));
        JobHandle downstream = JobHandle.submit(Runnable::run, () -> { }, failedDep);
        CompletionException thrown = assertThrows(CompletionException.class, downstream::await);
        assertInstanceOf(IllegalStateException.class, thrown.getCause());
        assertEquals("root-cause", thrown.getCause().getMessage());

        JobHandle slow = JobHandle.single();
        assertFalse(slow.await(1, TimeUnit.MILLISECONDS));
        slow.signal();
        assertTrue(slow.await(1, TimeUnit.SECONDS));
    }
}

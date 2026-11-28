package de.swfdtf.assets;

import de.swfdtf.assets.AssetIoScheduler.Priority;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests des Prioritäts-I/O-Planers {@link AssetIoScheduler} ({@code #5627}).
 */
class AssetIoSchedulerTest {

    private static void spin(long nanos) {
        long end = System.nanoTime() + nanos;
        while (System.nanoTime() < end) {
            Thread.onSpinWait();
        }
    }

    private static void await(CountDownLatch latch) throws IOException {
        try {
            latch.await();
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IOException(ex);
        }
    }

    /**
     * Akzeptanz {@code #5627}: Ein szenenkritisches Asset überholt 500 wartende Prefetch-Aufträge in unter
     * 5 ms (bester von 5 Läufen; 1 Plattenslot, jeder Prefetch-Lesevorgang ≈ 0,2 ms).
     */
    @Test
    void sceneCriticalAssetOvertakes500WaitingPrefetchJobsInUnder5Ms() throws Exception {
        long best = Long.MAX_VALUE;
        for (int run = 0; run < 5; run++) {
            try (AssetIoScheduler scheduler = new AssetIoScheduler(1, Runnable::run)) {
                CountDownLatch gate = new CountDownLatch(1);
                CountDownLatch blockerRunning = new CountDownLatch(1);
                AtomicInteger prefetchStarted = new AtomicInteger();
                scheduler.submitRead(Priority.PREFETCH, () -> {
                    blockerRunning.countDown();
                    await(gate);
                    return new byte[0];
                });
                blockerRunning.await();
                List<CompletableFuture<byte[]>> prefetch = new ArrayList<>();
                for (int i = 0; i < 500; i++) {
                    prefetch.add(scheduler.submitRead(Priority.PREFETCH, () -> {
                        prefetchStarted.incrementAndGet();
                        spin(200_000);
                        return new byte[] {1};
                    }));
                }
                assertEquals(500, scheduler.queuedCount(Priority.PREFETCH));
                gate.countDown();
                spin(300_000);

                AtomicLong sceneStart = new AtomicLong();
                AtomicInteger prefetchBeforeScene = new AtomicInteger();
                long submitted = System.nanoTime();
                CompletableFuture<byte[]> scene = scheduler.submitRead(Priority.SCENE, () -> {
                    sceneStart.set(System.nanoTime());
                    prefetchBeforeScene.set(prefetchStarted.get());
                    return new byte[] {42};
                });
                assertArrayEquals(new byte[] {42}, scene.get(5, TimeUnit.SECONDS));
                long latency = sceneStart.get() - submitted;
                best = Math.min(best, latency);
                assertTrue(prefetchBeforeScene.get() < 50,
                        "Szenenauftrag muss die wartenden Prefetch-Aufträge überholen: " + prefetchBeforeScene);
                CompletableFuture.allOf(prefetch.toArray(new CompletableFuture[0])).get(30, TimeUnit.SECONDS);
            }
        }
        assertTrue(best < TimeUnit.MILLISECONDS.toNanos(5),
                "Szenenkritischer Auftrag wartete " + best / 1_000 + " µs (> 5 ms)");
    }

    @Test
    void ordersByPriorityClassThenFifo() throws Exception {
        ConcurrentLinkedQueue<String> order = new ConcurrentLinkedQueue<>();
        try (AssetIoScheduler scheduler = new AssetIoScheduler(1, Runnable::run)) {
            CountDownLatch gate = new CountDownLatch(1);
            CountDownLatch running = new CountDownLatch(1);
            scheduler.submitRead(Priority.BACKGROUND, () -> {
                running.countDown();
                await(gate);
                return new byte[0];
            });
            running.await();
            List<CompletableFuture<byte[]>> all = new ArrayList<>();
            String[] labels = {"bg1", "pf1", "sc1", "im1", "pf2", "sc2", "bg2", "im2"};
            Priority[] priorities = {Priority.BACKGROUND, Priority.PREFETCH, Priority.SCENE, Priority.IMMEDIATE,
                Priority.PREFETCH, Priority.SCENE, Priority.BACKGROUND, Priority.IMMEDIATE};
            for (int i = 0; i < labels.length; i++) {
                String label = labels[i];
                all.add(scheduler.submitRead(priorities[i], () -> {
                    order.add(label);
                    return new byte[0];
                }));
            }
            CompletableFuture<byte[]> cancelled = scheduler.submitRead(Priority.IMMEDIATE, () -> {
                order.add("cancelled");
                return new byte[0];
            });
            cancelled.cancel(false);
            gate.countDown();
            CompletableFuture.allOf(all.toArray(new CompletableFuture[0])).get(5, TimeUnit.SECONDS);
        }
        assertEquals(List.of("im1", "im2", "sc1", "sc2", "pf1", "pf2", "bg1", "bg2"), new ArrayList<>(order));
    }

    @Test
    void limitsConcurrentDiskReadsAndDecodesSeparately() throws Exception {
        ExecutorService decoders = Executors.newFixedThreadPool(4);
        AtomicInteger concurrent = new AtomicInteger();
        AtomicInteger peak = new AtomicInteger();
        try (AssetIoScheduler scheduler = new AssetIoScheduler(3, decoders)) {
            List<CompletableFuture<String>> results = new ArrayList<>();
            for (int i = 0; i < 120; i++) {
                int id = i;
                results.add(scheduler.submit(Priority.values()[i % 4], () -> {
                    int now = concurrent.incrementAndGet();
                    peak.accumulateAndGet(now, Math::max);
                    spin(300_000);
                    concurrent.decrementAndGet();
                    return new byte[] {(byte) id};
                }, bytes -> Thread.currentThread().getName().startsWith("kagayaki-asset-io")
                        ? "falscher Thread" : "asset-" + (bytes[0] & 0xFF)));
            }
            for (int i = 0; i < results.size(); i++) {
                assertEquals("asset-" + i, results.get(i).get(10, TimeUnit.SECONDS));
            }
            assertTrue(peak.get() <= 3, "Mehr als 3 gleichzeitige Plattenzugriffe: " + peak);
            assertTrue(scheduler.maxObservedConcurrentReads() <= 3);
            assertEquals(120, scheduler.completedReads());

            CompletableFuture<byte[]> failing = scheduler.submitRead(Priority.SCENE, () -> {
                throw new IOException("Sektor defekt");
            });
            ExecutionException ex = assertThrows(ExecutionException.class, () -> failing.get(5, TimeUnit.SECONDS));
            assertTrue(ex.getCause() instanceof IOException);
        } finally {
            decoders.shutdown();
        }
    }

    @Test
    void closeCancelsPendingJobs() throws Exception {
        AssetIoScheduler scheduler = new AssetIoScheduler(1, Runnable::run);
        CountDownLatch gate = new CountDownLatch(1);
        CountDownLatch running = new CountDownLatch(1);
        CompletableFuture<byte[]> blocker = scheduler.submitRead(Priority.SCENE, () -> {
            running.countDown();
            await(gate);
            return new byte[] {7};
        });
        running.await();
        CompletableFuture<byte[]> pending = scheduler.submitRead(Priority.PREFETCH, () -> new byte[0]);
        scheduler.close();
        assertThrows(IllegalStateException.class, () -> scheduler.submitRead(Priority.SCENE, () -> new byte[0]));
        assertThrows(CancellationException.class, () -> pending.get(5, TimeUnit.SECONDS));
        gate.countDown();
        assertArrayEquals(new byte[] {7}, blocker.get(5, TimeUnit.SECONDS));
    }
}

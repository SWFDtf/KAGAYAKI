package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.SplittableRandom;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1649}: Streaming-Sektor-Lifecycle-Manager mit LRU-VRAM-Budgetierung.
 */
class StreamingSectorManagerTest {

    private static final long MIB = 1024L * 1024L;
    private static final long BUDGET = 512 * MIB;

    /** Unabhängige Buchführung der tatsächlich „allozierten“ VRAM-Bytes im Backend. */
    private static final class TrackingBackend implements StreamingSectorManager.SectorBackend {
        final AtomicLong allocated = new AtomicLong();
        final AtomicLong maxAllocated = new AtomicLong();
        final Set<Integer> everUploaded = new HashSet<>();
        final SplittableRandom rnd = new SplittableRandom(1649);
        final Thread renderThread = Thread.currentThread();

        @Override
        public Object loadCpu(StreamingSectorManager.Sector sector) throws Exception {
            long sleep;
            synchronized (rnd) {
                sleep = rnd.nextInt(4);
            }
            Thread.sleep(sleep);
            return "cpu-" + sector.id();
        }

        @Override
        public void upload(StreamingSectorManager.Sector sector, Object cpuData) {
            assertEquals(renderThread, Thread.currentThread(), "Upload nur auf dem Render-Thread");
            assertEquals("cpu-" + sector.id(), cpuData);
            long now = allocated.addAndGet(sector.vramBytes());
            maxAllocated.accumulateAndGet(now, Math::max);
            assertTrue(now <= BUDGET, "Budget überschritten: " + now / MIB + " MiB");
            everUploaded.add(sector.id());
        }

        @Override
        public void release(StreamingSectorManager.Sector sector) {
            allocated.addAndGet(-sector.vramBytes());
        }
    }

    static List<StreamingSectorManager.Sector> twentySectors() {
        List<StreamingSectorManager.Sector> sectors = new ArrayList<>();
        SplittableRandom rnd = new SplittableRandom(20);
        for (int i = 0; i < 20; i++) {
            long size = (96 + rnd.nextInt(65)) * MIB;
            sectors.add(new StreamingSectorManager.Sector(i, i * 100f, 0f, (i % 3) * 20f, size));
        }
        return sectors;
    }

    @Test
    void fastFlightThroughTwentySectorsNeverExceeds512MiBBudget() throws Exception {
        List<StreamingSectorManager.Sector> sectors = twentySectors();
        long total = sectors.stream().mapToLong(StreamingSectorManager.Sector::vramBytes).sum();
        assertTrue(total > 3 * BUDGET, "Welt muss das Budget deutlich übersteigen");
        TrackingBackend backend = new TrackingBackend();
        ExecutorService io = Executors.newFixedThreadPool(4);
        try {
            StreamingSectorManager mgr = new StreamingSectorManager(sectors, BUDGET, 260f, io, backend);
            long maxObserved = 0;
            // Schnelle Fahrt: 25 Einheiten pro Frame (ein Sektor alle 4 Frames), hin und zurück, dann Halt
            List<Float> path = new ArrayList<>();
            for (float x = -100; x <= 2000; x += 25) {
                path.add(x);
            }
            for (float x = 2000; x >= -100; x -= 40) {
                path.add(x);
            }
            for (int i = 0; i < 400; i++) {
                path.add(950f);
            }
            for (float camX : path) {
                mgr.update(camX, 0f, 0f);
                maxObserved = Math.max(maxObserved, mgr.residentBytes());
                assertTrue(mgr.residentBytes() <= BUDGET);
                assertEquals(backend.allocated.get(), mgr.residentBytes());
                Thread.sleep(1);
            }
            System.out.printf("#1649: Peak %d MiB von %d MiB Budget (Welt %d MiB), %d Entladungen, %d zurückgestellt,"
                            + " %d/20 Sektoren hochgeladen%n", backend.maxAllocated.get() / MIB, BUDGET / MIB,
                    total / MIB, mgr.evictions(), mgr.deferredUploads(), backend.everUploaded.size());
            assertTrue(backend.maxAllocated.get() <= BUDGET);
            assertTrue(mgr.peakBytes() <= BUDGET);
            assertEquals(20, backend.everUploaded.size(), "jeder Sektor wurde unterwegs gestreamt");
            assertTrue(mgr.evictions() > 0);
            // Nach dem Halt bei x = 950 ist der nächste Sektor resident
            assertEquals(StreamingSectorManager.State.RESIDENT, mgr.state(9));
            assertEquals(StreamingSectorManager.State.RESIDENT, mgr.state(10));
            mgr.releaseAll();
            assertEquals(0, backend.allocated.get());
        } finally {
            io.shutdownNow();
            assertTrue(io.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    @Test
    void leastRecentlyUsedSectorIsEvictedFirst() {
        List<StreamingSectorManager.Sector> sectors = List.of(
                new StreamingSectorManager.Sector(0, 0f, 0f, 0f, 200 * MIB),
                new StreamingSectorManager.Sector(1, 100f, 0f, 0f, 200 * MIB),
                new StreamingSectorManager.Sector(2, 200f, 0f, 0f, 200 * MIB));
        TrackingBackend backend = new TrackingBackend();
        StreamingSectorManager mgr = new StreamingSectorManager(sectors, BUDGET, 10f, Runnable::run, backend);
        mgr.update(0f, 0f, 0f);
        mgr.update(0f, 0f, 0f);
        mgr.update(100f, 0f, 0f);
        mgr.update(100f, 0f, 0f);
        assertEquals(StreamingSectorManager.State.RESIDENT, mgr.state(0));
        assertEquals(StreamingSectorManager.State.RESIDENT, mgr.state(1));
        mgr.update(200f, 0f, 0f);
        mgr.update(200f, 0f, 0f);
        assertEquals(StreamingSectorManager.State.UNLOADED, mgr.state(0), "ältester Sektor (LRU) entladen");
        assertEquals(StreamingSectorManager.State.RESIDENT, mgr.state(1));
        assertEquals(StreamingSectorManager.State.RESIDENT, mgr.state(2));
        assertEquals(400 * MIB, mgr.residentBytes());
    }
}

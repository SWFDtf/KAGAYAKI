package de.swfdtf.world;

import de.swfdtf.assets.AssetIoScheduler;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * WorldPartition-Zellengraph und asynchroner Streaming-Scheduler ({@code #3822}).
 */
class WorldStreamingSchedulerTest {

    private static final long FRAME_NANOS = 16_666_667L;
    private static final long MAIN_THREAD_BUDGET_NANOS = 1_500_000L;
    private static final long FRAME_DROP_NANOS = 16_600_000L;

    /** Ergebnis eines Streaming-Laufs. */
    private record RunResult(int active, long maxUpdateNanos, int frameDrops, int frames, long dependencyLoads,
                             long cellLoads, boolean onlyVirtualLoaders, boolean dependenciesBeforeCells) {
    }

    @Test
    void streamsSixtyFourCellsAtSixtyFpsWithinOnePointFiveMillisecondMainThreadBudget() {
        runStreaming(4, 64.0);
        RunResult best = null;
        for (int attempt = 0; attempt < 3; attempt++) {
            RunResult r = runStreaming(8, 64.0);
            System.out.printf("WorldPartition-Streaming Lauf %d: aktiv=%d Frames=%d max=%.3f ms Drops=%d%n",
                    attempt, r.active(), r.frames(), r.maxUpdateNanos() / 1e6, r.frameDrops());
            assertEquals(64, r.active(), "alle 64 Zellen aktiv");
            assertEquals(5, r.dependencyLoads(), "4 Biome + gemeinsames Asset je genau einmal geladen");
            assertEquals(64, r.cellLoads());
            assertTrue(r.onlyVirtualLoaders(), "Laden nur auf virtuellen Threads");
            assertTrue(r.dependenciesBeforeCells(), "Zellen erst nach ihren Abhängigkeiten geladen");
            if (best == null || r.maxUpdateNanos() < best.maxUpdateNanos()) {
                best = r;
            }
            if (r.maxUpdateNanos() <= MAIN_THREAD_BUDGET_NANOS && r.frameDrops() == 0) {
                break;
            }
        }
        assertTrue(best.maxUpdateNanos() <= MAIN_THREAD_BUDGET_NANOS,
                "max. Hauptthread-Zeit pro Frame " + best.maxUpdateNanos() / 1e6 + " ms > 1,5 ms");
        assertEquals(0, best.frameDrops(), "Frames über 16,6 ms");
    }

    private RunResult runStreaming(int cellsPerSide, double cellSize) {
        WorldPartitionGrid grid = WorldPartitionGrid.planar(cellsPerSide, cellsPerSide, cellSize);
        for (WorldGridCell c : grid.cells()) {
            c.addDependency("common");
            c.addDependency("biome-" + (c.x() / 4) + "-" + (c.z() / 4));
        }
        AtomicBoolean virtualOnly = new AtomicBoolean(true);
        AtomicBoolean ordered = new AtomicBoolean(true);
        Map<String, Boolean> loadedDeps = new ConcurrentHashMap<>();
        WorldStreamingScheduler.DependencyLoader deps = key -> {
            virtualOnly.compareAndSet(true, Thread.currentThread().isVirtual());
            Thread.sleep(3);
            loadedDeps.put(key, Boolean.TRUE);
            return key.getBytes(StandardCharsets.UTF_8);
        };
        WorldStreamingScheduler.CellLoader<float[]> loader = (cell, depMap) -> {
            virtualOnly.compareAndSet(true, Thread.currentThread().isVirtual());
            for (String key : cell.dependencies()) {
                if (!loadedDeps.containsKey(key) || !(depMap.get(key) instanceof byte[])) {
                    ordered.set(false);
                }
            }
            Thread.sleep(2 + cell.index() % 7);
            float[] data = new float[4096];
            for (int i = 0; i < data.length; i++) {
                data[i] = cell.index() * 0.5f + i;
            }
            return data;
        };
        float[][] entities = new float[grid.cellCount()][];
        WorldStreamingScheduler.CellActivator<float[]> activator = (cell, payload) -> {
            float[] target = new float[payload.length];
            entities[cell.index()] = target;
            int[] cursor = {0};
            return () -> {
                int end = Math.min(payload.length, cursor[0] + 128);
                for (int i = cursor[0]; i < end; i++) {
                    target[i] = payload[i] * 2.0f + 1.0f;
                }
                cursor[0] = end;
                return end == payload.length;
            };
        };
        try (WorldStreamingScheduler<float[]> scheduler = new WorldStreamingScheduler<>(grid, deps, loader,
                activator, (cell, payload) -> entities[cell.index()] = null, 300.0, 10_000.0,
                1_000_000L)) {
            double extent = cellsPerSide * cellSize;
            long next = System.nanoTime();
            int frames = 0;
            int drops = 0;
            long maxUpdate = 0;
            while (frames < 1200) {
                double t = Math.min(1.0, frames / 120.0);
                double cam = t * extent;
                long start = System.nanoTime();
                scheduler.update(cam, 0.0, cam);
                long work = System.nanoTime() - start;
                maxUpdate = Math.max(maxUpdate, work);
                if (work > FRAME_DROP_NANOS) {
                    drops++;
                }
                frames++;
                if (scheduler.activeCellCount() == grid.cellCount()) {
                    break;
                }
                next += FRAME_NANOS;
                long sleep = next - System.nanoTime();
                if (sleep > 0) {
                    LockSupport.parkNanos(sleep);
                }
            }
            for (WorldGridCell c : grid.cells()) {
                assertNotNull(entities[c.index()], "Zelle aktiviert " + c);
                assertEquals(c.index() * 0.5f * 2.0f + 1.0f, entities[c.index()][0]);
            }
            return new RunResult(scheduler.activeCellCount(), maxUpdate, drops, frames,
                    scheduler.dependencyLoadCount(), scheduler.cellLoadCount(), virtualOnly.get(), ordered.get());
        }
    }

    @Test
    void unloadingReleasesSharedDependenciesAndCallsUnloaderWithHysteresis() {
        WorldPartitionGrid grid = WorldPartitionGrid.planar(2, 1, 10.0);
        for (WorldGridCell c : grid.cells()) {
            c.addDependency("shared");
        }
        AtomicInteger unloaded = new AtomicInteger();
        try (WorldStreamingScheduler<String> s = new WorldStreamingScheduler<>(grid, key -> key,
                (cell, d) -> "cell" + cell.index(), (cell, p) -> () -> true, (cell, p) -> unloaded.incrementAndGet(),
                15.0, 25.0, 1_000_000L)) {
            pumpUntil(s, 4.0, () -> s.activeCellCount() == 2);
            assertEquals(WorldGridCell.State.ACTIVE, grid.cell(0, 0, 0).state());
            assertEquals(WorldGridCell.State.ACTIVE, grid.cell(1, 0, 0).state());
            assertEquals(1, s.residentDependencyCount());
            s.update(28.0, 0.0, 5.0);
            assertEquals(0, unloaded.get(), "innerhalb der Hysterese bleibt Zelle 0 geladen");
            s.update(200.0, 0.0, 5.0);
            assertEquals(2, unloaded.get());
            assertEquals(0, s.residentDependencyCount(), "Referenzzählung gibt gemeinsame Abhängigkeit frei");
            assertEquals(1, s.dependencyLoadCount());
            assertTrue(s.isIdle());
        }
    }

    @Test
    void failingDependencyMarksCellFailedWithoutBlockingOthers() {
        WorldPartitionGrid grid = WorldPartitionGrid.planar(2, 1, 10.0);
        grid.cell(0, 0, 0).addDependency("broken");
        grid.cell(1, 0, 0).addDependency("ok");
        WorldStreamingScheduler.DependencyLoader deps = key -> {
            if (key.equals("broken")) {
                throw new IOException("Datei fehlt: " + key);
            }
            return key;
        };
        try (WorldStreamingScheduler<String> s = new WorldStreamingScheduler<>(grid, deps, (c, d) -> "x",
                (c, p) -> () -> true, (c, p) -> { }, 100.0, 100.0, 1_000_000L)) {
            pumpUntil(s, 0.0, () -> s.activeCellCount() == 1
                    && grid.cell(0, 0, 0).state() == WorldGridCell.State.FAILED);
            Throwable error = s.error(grid.cell(0, 0, 0));
            assertNotNull(error);
            assertTrue(String.valueOf(error.getMessage()).contains("broken")
                    || String.valueOf(error.getCause()).contains("broken"), String.valueOf(error));
            assertEquals(WorldGridCell.State.ACTIVE, grid.cell(1, 0, 0).state());
        }
    }

    @Test
    void assetIoSchedulerAdapterLoadsDependenciesThroughPriorityIo() {
        WorldPartitionGrid grid = WorldPartitionGrid.planar(3, 3, 10.0);
        for (WorldGridCell c : grid.cells()) {
            c.addDependency("tex/" + (c.index() % 2));
        }
        List<String> reads = new ArrayList<>();
        try (AssetIoScheduler io = new AssetIoScheduler(2, Runnable::run)) {
            WorldStreamingScheduler.DependencyLoader deps = WorldStreamingScheduler.assetIoDependencies(io,
                    AssetIoScheduler.Priority.PREFETCH, key -> () -> {
                        synchronized (reads) {
                            reads.add(key);
                        }
                        return key.getBytes(StandardCharsets.UTF_8);
                    });
            try (WorldStreamingScheduler<Integer> s = new WorldStreamingScheduler<>(grid, deps,
                    (c, d) -> ((byte[]) d.values().iterator().next()).length, (c, p) -> () -> true, (c, p) -> { },
                    100.0, 100.0, 1_000_000L)) {
                pumpUntil(s, 0.0, () -> s.activeCellCount() == 9);
                assertEquals(2, reads.size(), "jede Textur genau einmal über den I/O-Planer gelesen");
                assertFalse(io.completedReads() < 2);
            }
        }
    }

    private static void pumpUntil(WorldStreamingScheduler<?> s, double x, BooleanSupplier done) {
        long deadline = System.nanoTime() + 10_000_000_000L;
        while (!done.getAsBoolean()) {
            assertTrue(System.nanoTime() < deadline, "Zeitüberschreitung beim Streaming");
            s.update(x, 0.0, 5.0);
            LockSupport.parkNanos(1_000_000L);
        }
    }
}

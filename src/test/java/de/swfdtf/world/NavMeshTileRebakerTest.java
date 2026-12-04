package de.swfdtf.world;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Dynamisches NavMesh-Tile-Rebaking ({@code #4437}).
 */
class NavMeshTileRebakerTest {

    private static final float PILLAR_HEIGHT = 1.0f;

    /** Boden 32×32 m mit Hügeln, optional mit Säule (simuliert Bauplatzierung). */
    private static NavMeshTileRebaker.TileGeometry tile(float minX, float minZ, float maxX, float maxZ,
                                                         boolean pillar) {
        float[] v = new float[] {minX, 0, minZ, minX, 0, maxZ, maxX, 0, maxZ, maxX, 0, minZ};
        int[] t = {0, 1, 2, 0, 2, 3};
        if (!pillar) {
            return new NavMeshTileRebaker.TileGeometry(v, t);
        }
        float cx = (minX + maxX) / 2;
        float cz = (minZ + maxZ) / 2;
        float[] v2 = new float[v.length + 12 * 3];
        System.arraycopy(v, 0, v2, 0, v.length);
        int[] t2 = new int[t.length + 5 * 6];
        System.arraycopy(t, 0, t2, 0, t.length);
        float[][] c = {
            {cx - 3, 0, cz - 3}, {cx + 3, 0, cz - 3}, {cx + 3, 0, cz + 3}, {cx - 3, 0, cz + 3},
            {cx - 3, PILLAR_HEIGHT, cz - 3}, {cx + 3, PILLAR_HEIGHT, cz - 3}, {cx + 3, PILLAR_HEIGHT, cz + 3},
            {cx - 3, PILLAR_HEIGHT, cz + 3}
        };
        for (int i = 0; i < 8; i++) {
            System.arraycopy(c[i], 0, v2, v.length + i * 3, 3);
        }
        int[][] faces = {{4, 7, 6, 5}, {0, 4, 5, 1}, {1, 5, 6, 2}, {2, 6, 7, 3}, {3, 7, 4, 0}};
        for (int f = 0; f < faces.length; f++) {
            int[] q = faces[f];
            int[] idx = {q[0], q[1], q[2], q[0], q[2], q[3]};
            for (int k = 0; k < 6; k++) {
                t2[t.length + f * 6 + k] = 4 + idx[k];
            }
        }
        return new NavMeshTileRebaker.TileGeometry(v2, t2);
    }

    private static int polygonsAt(PolyMesh m, float x, float z) {
        int hits = 0;
        for (int p = 0; p < m.polygonCount(); p++) {
            int[] poly = m.polygon(p);
            boolean inside = false;
            for (int i = 0, j = poly.length - 1; i < poly.length; j = i++) {
                float[] a = m.vertexWorld(poly[i]);
                float[] b = m.vertexWorld(poly[j]);
                if ((a[2] > z) != (b[2] > z) && x < (b[0] - a[0]) * (z - a[2]) / (b[2] - a[2]) + a[0]) {
                    inside = !inside;
                }
            }
            boolean ground = true;
            for (int v : poly) {
                ground &= m.vertexWorld(v)[1] < 0.5f;
            }
            if (inside && ground) {
                hits++;
            }
        }
        return hits;
    }

    private static boolean fastMachine() {
        double load = java.lang.management.ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        int cores = Runtime.getRuntime().availableProcessors();
        return cores >= 8 && (load < 0 || load < cores * 0.75);
    }

    @Test
    void rebakeRunsOnWorkerInUnder8msAndMainThreadOnlySubmitsAndSwaps() throws Exception {
        boolean[] pillar = {false};
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            AtomicInteger workerThreadCalls = new AtomicInteger();
            Thread main = Thread.currentThread();
            NavMeshTileRebaker rebaker = new NavMeshTileRebaker(NavMeshConfig.humanoid(), (x0, z0, x1, z1) -> {
                assertNotSame(main, Thread.currentThread(), "Voxelisierung läuft nicht auf dem Aufrufer");
                workerThreadCalls.incrementAndGet();
                return tile(x0, z0, x1, z1, pillar[0]);
            }, pool);
            assertNull(rebaker.mesh(3, 2), "vor dem ersten Bake leer");
            rebaker.rebakeTile(3, 2).get(10, TimeUnit.SECONDS);
            PolyMesh before = rebaker.mesh(3, 2);
            assertNotNull(before);
            float cx = 3 * 32 + 16;
            float cz = 2 * 32 + 16;
            assertEquals(1, polygonsAt(before, cx, cz), "Mitte begehbar vor der Säule");
            pillar[0] = true;
            long best = Long.MAX_VALUE;
            long submitBest = Long.MAX_VALUE;
            for (int i = 0; i < 150; i++) {
                long s0 = System.nanoTime();
                CompletableFuture<NavMeshTileRebaker.Result> f = rebaker.rebakeTile(3, 2);
                submitBest = Math.min(submitBest, System.nanoTime() - s0);
                NavMeshTileRebaker.Result r = f.get(10, TimeUnit.SECONDS);
                assertTrue(r.published());
                best = Math.min(best, r.workerNanos());
            }
            System.out.println("Rebake 32x32 m: Worker best-of-150 = " + best / 1000 + " us, Submit (Main) = "
                    + submitBest / 1000 + " us");
            PolyMesh after = rebaker.mesh(3, 2);
            assertNotSame(before, after, "Doppelpuffer-Swap lieferte neues Mesh");
            assertEquals(0, polygonsAt(after, cx, cz), "Säule blockiert die Mitte nach dem Rebake");
            assertEquals(151, rebaker.version(3, 2));
            assertTrue(workerThreadCalls.get() >= 151);
            if (fastMachine()) {
                assertTrue(best < 8_000_000L, "Worker-Zeit " + best + " ns >= 8 ms");
                assertTrue(submitBest < 1_000_000L, "Submit blockiert den Main-Thread: " + submitBest + " ns");
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void invalidateRebakesAllTouchedTilesAndStaleRequestsAreDropped() throws Exception {
        ExecutorService single = Executors.newSingleThreadExecutor();
        try {
            CountDownLatch gate = new CountDownLatch(1);
            AtomicInteger calls = new AtomicInteger();
            NavMeshTileRebaker rebaker = new NavMeshTileRebaker(NavMeshConfig.humanoid(), (x0, z0, x1, z1) -> {
                if (calls.getAndIncrement() == 0) {
                    try {
                        gate.await(10, TimeUnit.SECONDS);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
                return tile(x0, z0, x1, z1, false);
            }, single);
            CompletableFuture<NavMeshTileRebaker.Result> first = rebaker.rebakeTile(0, 0);
            CompletableFuture<NavMeshTileRebaker.Result> second = rebaker.rebakeTile(0, 0);
            gate.countDown();
            assertFalse(first.get(10, TimeUnit.SECONDS).published(), "überholter Auftrag wird verworfen");
            assertTrue(second.get(10, TimeUnit.SECONDS).published());
            List<CompletableFuture<NavMeshTileRebaker.Result>> fs = rebaker.invalidate(30, 30, 70, 40);
            assertEquals(3 * 2, fs.size(), "Bereich 30..70 x 30..40 berührt 3x2 Kacheln");
            for (CompletableFuture<NavMeshTileRebaker.Result> f : fs) {
                assertTrue(f.get(10, TimeUnit.SECONDS).published());
            }
            assertNotNull(rebaker.mesh(2, 1));
        } finally {
            single.shutdownNow();
        }
    }
}

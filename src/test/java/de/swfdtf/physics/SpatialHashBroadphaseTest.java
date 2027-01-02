package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link SpatialHashBroadphase} ({@code #3653}): deterministisches Gitter, keine Verluste bei
 * Hash-Kollisionen und 20.000 einheitliche Partikel in unter 1,5 ms pro Tick.
 */
class SpatialHashBroadphaseTest {

    private static final int PARTICLES = 20_000;

    @Test
    void forcedHashCollisionsLoseZeroOverlapsAndMatchBruteForce() {
        SplittableRandom rnd = new SplittableRandom(3653);
        int count = 300;
        double[][] boxes = new double[count][6];
        SpatialHashBroadphase grid = new SpatialHashBroadphase(1.0);
        grid.forceTableSize(1); // Erzwingt 100 % Hash-Kollisionen in einem einzigen Bucket.
        int[] ids = new int[count];
        for (int i = 0; i < count; i++) {
            double x = rnd.nextDouble(0, 10.0);
            double y = rnd.nextDouble(0, 10.0);
            double s = rnd.nextDouble(0.2, 0.8);
            boxes[i] = new double[] {x, y, 5.0, x + s, y + s, 5.0};
            ids[i] = grid.createProxy(toAabb(boxes[i]), i);
        }
        // Übergroßer Boden-Collider und Entfernung einiger Proxies testen.
        boxes[0] = new double[] {0.0, 0.0, 5.0, 10.0, 0.5, 5.0};
        grid.moveProxy(ids[0], toAabb(boxes[0]), Vec3.ZERO);
        grid.updatePairs();
        Set<Long> actual = collectUserPairs(grid);
        Set<Long> expected = bruteForce(boxes);
        assertEquals(expected, actual, "hash collisions must never drop or fabricate pairs");
        assertTrue(actual.size() > 100);
        assertEquals(actual.size(), grid.pairCount(), "no duplicate pairs");

        // Mit normaler Tabellengröße exakt dieselbe Paarmenge.
        grid.forceTableSize(1024);
        grid.updatePairs();
        assertEquals(expected, collectUserPairs(grid));
    }

    @Test
    void threeDimensionalBoxesAndRemovalsMatchBruteForce() {
        SplittableRandom rnd = new SplittableRandom(36531);
        int count = 250;
        double[][] boxes = new double[count][6];
        SpatialHashBroadphase grid = new SpatialHashBroadphase(1.5);
        int[] ids = new int[count];
        for (int i = 0; i < count; i++) {
            double x = rnd.nextDouble(0, 8.0);
            double y = rnd.nextDouble(0, 8.0);
            double z = rnd.nextDouble(0, 8.0);
            double s = rnd.nextDouble(0.3, 1.2);
            boxes[i] = new double[] {x, y, z, x + s, y + s, z + s};
            ids[i] = grid.createProxy(toAabb(boxes[i]), i);
        }
        grid.destroyProxy(ids[5]);
        grid.destroyProxy(ids[42]);
        boxes[5] = null;
        boxes[42] = null;
        grid.updatePairs();
        assertEquals(bruteForce(boxes), collectUserPairs(grid));
    }

    @Test
    void twentyThousandUniformParticlesRunDeterministicallyUnderOnePointFiveMilliseconds() {
        SplittableRandom rnd = new SplittableRandom(36532);
        SpatialHashBroadphase grid = new SpatialHashBroadphase(1.0);
        double[] px = new double[PARTICLES];
        double[] py = new double[PARTICLES];
        double[] vx = new double[PARTICLES];
        double[] vy = new double[PARTICLES];
        int[] ids = new int[PARTICLES];
        double half = 0.25;
        for (int i = 0; i < PARTICLES; i++) {
            px[i] = rnd.nextDouble(0, 200.0);
            py[i] = rnd.nextDouble(0, 200.0);
            vx[i] = rnd.nextDouble(-0.05, 0.05);
            vy[i] = rnd.nextDouble(-0.05, 0.05);
            ids[i] = grid.createProxy(new Aabb(px[i] - half, py[i] - half, 0.0, px[i] + half, py[i] + half, 0.0), i);
        }
        grid.updatePairs();
        int frames = 60;
        long[] times = new long[frames];
        for (int frame = 0; frame < frames; frame++) {
            long t0 = System.nanoTime();
            for (int i = 0; i < PARTICLES; i++) {
                px[i] += vx[i];
                py[i] += vy[i];
                grid.moveProxy(ids[i],
                        new Aabb(px[i] - half, py[i] - half, 0.0, px[i] + half, py[i] + half, 0.0), Vec3.ZERO);
            }
            grid.updatePairs();
            times[frame] = System.nanoTime() - t0;
        }
        long[] measured = Arrays.copyOfRange(times, frames / 2, frames);
        Arrays.sort(measured);
        double medianMs = measured[measured.length / 2] / 1.0e6;
        System.out.printf("[#3653] SpatialHash 20.000 Partikel: Median %.3f ms, Paare %d%n",
                medianMs, grid.pairCount());
        int firstCount = grid.pairCount();
        long[] snapshot = new long[firstCount];
        for (int i = 0; i < firstCount; i++) {
            snapshot[i] = grid.pairAt(i);
        }
        grid.updatePairs();
        assertEquals(firstCount, grid.pairCount());
        for (int i = 0; i < firstCount; i++) {
            assertEquals(snapshot[i], grid.pairAt(i), "determinism broken at index " + i);
        }
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        if (cores >= 8 && load >= 0 && load < cores * 0.75) {
            assertTrue(medianMs < 1.5, "SpatialHash median tick time " + medianMs + " ms >= 1.5 ms");
        }
    }

    @Test
    void worldIntegratesSpatialHashBroadphase() {
        PhysicsWorld bvhWorld = new PhysicsWorld();
        PhysicsWorld hashWorld = new PhysicsWorld();
        hashWorld.setSpatialHashCellSize(1.5);
        hashWorld.setBroadphaseMode(BroadphaseMode.SPATIAL_HASH);
        assertEquals(BroadphaseMode.SPATIAL_HASH, hashWorld.broadphaseMode());
        bvhWorld.createBody(new BoxShape(new Vec3(10, 0.5, 10)), 0.0, new Vec3(0, -0.5, 0), Quat.IDENTITY);
        bvhWorld.createBody(new SphereShape(0.4), 1.0, new Vec3(0, 2.0, 0), Quat.IDENTITY);
        hashWorld.createBody(new BoxShape(new Vec3(10, 0.5, 10)), 0.0, new Vec3(0, -0.5, 0), Quat.IDENTITY);
        hashWorld.createBody(new SphereShape(0.4), 1.0, new Vec3(0, 2.0, 0), Quat.IDENTITY);
        for (int i = 0; i < 120; i++) {
            bvhWorld.step(1.0 / 60.0);
            hashWorld.step(1.0 / 60.0);
        }
        assertEquals(bvhWorld.bodies().get(1).position().y(), hashWorld.bodies().get(1).position().y(), 1e-12);
    }

    private static Set<Long> collectUserPairs(SpatialHashBroadphase grid) {
        Set<Long> out = new HashSet<>(grid.pairCount() * 2 + 16);
        for (int i = 0; i < grid.pairCount(); i++) {
            long key = grid.pairAt(i);
            int u = grid.userData(BroadphasePairCache.proxyA(key));
            int v = grid.userData(BroadphasePairCache.proxyB(key));
            int lo = Math.min(u, v);
            int hi = Math.max(u, v);
            out.add(((long) lo << 32) | (hi & 0xFFFF_FFFFL));
        }
        return out;
    }

    private static Set<Long> bruteForce(double[][] boxes) {
        Set<Long> out = new HashSet<>();
        for (int i = 0; i < boxes.length; i++) {
            double[] a = boxes[i];
            if (a == null) {
                continue;
            }
            for (int j = i + 1; j < boxes.length; j++) {
                double[] b = boxes[j];
                if (b == null) {
                    continue;
                }
                if (a[0] <= b[3] && a[3] >= b[0] && a[1] <= b[4] && a[4] >= b[1] && a[2] <= b[5] && a[5] >= b[2]) {
                    out.add(((long) i << 32) | (j & 0xFFFF_FFFFL));
                }
            }
        }
        return out;
    }

    private static Aabb toAabb(double[] b) {
        return new Aabb(b[0], b[1], b[2], b[3], b[4], b[5]);
    }
}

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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link SweepAndPruneBroadphase} ({@code #3652}): liefert exakt dieselben Paare wie die
 * BVH-Broadphase und bleibt bei 5.000 Körpern mit unter 5 % Positionsänderung unter 0,4 ms pro Tick.
 */
class SweepAndPruneBroadphaseTest {

    private static final int COUNT = 5_000;
    private static final double WORLD = 100.0;

    @Test
    void sap3dAndSap1dMatchBvhPairsExactlyAcrossUpdatesAndRemovals() {
        verifyAgainstBvh(SweepAndPruneBroadphase.Mode.SAP_3D);
        verifyAgainstBvh(SweepAndPruneBroadphase.Mode.SAP_1D);
    }

    private static void verifyAgainstBvh(SweepAndPruneBroadphase.Mode mode) {
        SplittableRandom rnd = new SplittableRandom(3652);
        int count = 400;
        double[][] boxes = new double[count][6];
        SweepAndPruneBroadphase sap = new SweepAndPruneBroadphase(mode, 0.0);
        BroadphasePairCache bvh = new BroadphasePairCache(new DynamicAabbTree(0.0));
        int[] sapIds = new int[count];
        int[] bvhIds = new int[count];
        boolean[] alive = new boolean[count];
        for (int i = 0; i < count; i++) {
            double size = rnd.nextDouble(0.5, 3.0);
            double x = rnd.nextDouble(0, 20.0);
            double y = rnd.nextDouble(0, 20.0);
            double z = rnd.nextDouble(0, 20.0);
            boxes[i] = new double[] {x, y, z, x + size, y + size, z + size};
            sapIds[i] = sap.createProxy(toAabb(boxes[i]), i);
            bvhIds[i] = bvh.createProxy(toAabb(boxes[i]), i);
            alive[i] = true;
        }
        // Exakte Berührung auf einer Achse hinzufügen.
        boxes[0] = new double[] {10.0, 10.0, 10.0, 11.0, 11.0, 11.0};
        boxes[1] = new double[] {11.0, 10.0, 10.0, 12.0, 11.0, 11.0};
        sap.moveProxy(sapIds[0], toAabb(boxes[0]), Vec3.ZERO);
        sap.moveProxy(sapIds[1], toAabb(boxes[1]), Vec3.ZERO);
        bvh.moveProxy(bvhIds[0], toAabb(boxes[0]), Vec3.ZERO);
        bvh.moveProxy(bvhIds[1], toAabb(boxes[1]), Vec3.ZERO);

        for (int frame = 0; frame < 40; frame++) {
            if (frame == 20) {
                for (int i = 10; i < 60; i++) {
                    sap.destroyProxy(sapIds[i]);
                    bvh.destroyProxy(bvhIds[i]);
                    alive[i] = false;
                }
            }
            for (int k = 0; k < 25; k++) {
                int i = rnd.nextInt(count);
                if (!alive[i] || i < 2) { // das sich berührende Paar (0, 1) bleibt an seinem Platz
                    continue;
                }
                double dx = rnd.nextDouble(-2.0, 2.0);
                double dy = rnd.nextDouble(-2.0, 2.0);
                double dz = rnd.nextDouble(-2.0, 2.0);
                boxes[i][0] += dx;
                boxes[i][3] += dx;
                boxes[i][1] += dy;
                boxes[i][4] += dy;
                boxes[i][2] += dz;
                boxes[i][5] += dz;
                Aabb moved = toAabb(boxes[i]);
                sap.moveProxy(sapIds[i], moved, new Vec3(dx, dy, dz));
                bvh.moveProxy(bvhIds[i], moved, Vec3.ZERO);
            }
            sap.updatePairs();
            bvh.updatePairs();
            Set<Long> sapSet = collectUserPairs(sap);
            Set<Long> bvhSet = collectBvhUserPairs(bvh);
            assertEquals(bvhSet, sapSet, "mismatch for " + mode + " at frame " + frame);
            assertTrue(sapSet.contains(pair(0, 1)) || !alive[0] || !alive[1], "touching pair missing");
        }
    }

    @Test
    void fiveThousandBodiesWithFourPercentMovingUpdateFastAndMatchBvh() {
        SplittableRandom rnd = new SplittableRandom(36520);
        double[][] boxes = new double[COUNT][6];
        double[][] vel = new double[COUNT][3];
        SweepAndPruneBroadphase sap = new SweepAndPruneBroadphase(SweepAndPruneBroadphase.Mode.SAP_3D, 0.0);
        BroadphasePairCache bvh = new BroadphasePairCache(new DynamicAabbTree(0.0));
        int[] sapIds = new int[COUNT];
        int[] bvhIds = new int[COUNT];
        for (int i = 0; i < COUNT; i++) {
            double size = rnd.nextDouble(0.5, 1.5);
            double x = rnd.nextDouble(0, WORLD);
            double y = rnd.nextDouble(0, WORLD);
            double z = rnd.nextDouble(0, WORLD);
            boxes[i] = new double[] {x, y, z, x + size, y + size, z + size};
            vel[i] = new double[] {rnd.nextDouble(-0.08, 0.08), rnd.nextDouble(-0.08, 0.08),
                rnd.nextDouble(-0.08, 0.08)};
            Aabb aabb = toAabb(boxes[i]);
            sapIds[i] = sap.createProxy(aabb, i);
            bvhIds[i] = bvh.createProxy(aabb, i);
        }
        sap.updatePairs();
        bvh.updatePairs();
        assertEquals(collectBvhUserPairs(bvh), collectUserPairs(sap));

        int moving = 200; // 4 % < 5 %
        int frames = 200;
        long[] times = new long[frames];
        for (int frame = 0; frame < frames; frame++) {
            int start = (frame * moving) % COUNT;
            long t0 = System.nanoTime();
            for (int k = 0; k < moving; k++) {
                int i = (start + k) % COUNT;
                double[] b = boxes[i];
                double[] v = vel[i];
                for (int d = 0; d < 3; d++) {
                    b[d] += v[d];
                    b[d + 3] += v[d];
                }
                sap.moveProxy(sapIds[i], toAabb(b), new Vec3(v[0], v[1], v[2]));
            }
            sap.updatePairs();
            times[frame] = System.nanoTime() - t0;
            for (int k = 0; k < moving; k++) {
                int i = (start + k) % COUNT;
                bvh.moveProxy(bvhIds[i], toAabb(boxes[i]), Vec3.ZERO);
            }
            bvh.updatePairs();
        }
        assertEquals(collectBvhUserPairs(bvh), collectUserPairs(sap));
        long[] measured = Arrays.copyOfRange(times, frames / 2, frames);
        Arrays.sort(measured);
        double medianMs = measured[measured.length / 2] / 1.0e6;
        System.out.printf("[#3652] SAP_3D 5.000 Körper / 4 %% bewegt: Median %.3f ms, Paare %d%n",
                medianMs, sap.pairCount());
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        if (cores >= 8 && load >= 0 && load < cores * 0.75) {
            assertTrue(medianMs < 0.4, "SAP median tick time " + medianMs + " ms >= 0.4 ms");
        }
    }

    @Test
    void pairFilterAndWorldIntegrationWorkInSapModes() {
        SweepAndPruneBroadphase sap = new SweepAndPruneBroadphase(SweepAndPruneBroadphase.Mode.SAP_3D);
        int a = sap.createProxy(new Aabb(0, 0, 0, 2, 2, 2), 0);
        int b = sap.createProxy(new Aabb(1, 0, 0, 3, 2, 2), 1);
        assertEquals(1, sap.updatePairs());
        sap.setPairFilter((u, v) -> false);
        assertEquals(0, sap.pairCount());
        assertFalse(sap.containsPair(a, b));
        sap.setPairFilter(null);
        sap.requeue(a);
        assertEquals(1, sap.updatePairs());
        assertTrue(sap.containsPair(a, b));

        PhysicsWorld bvhWorld = new PhysicsWorld();
        PhysicsWorld sapWorld = new PhysicsWorld();
        sapWorld.setBroadphaseMode(BroadphaseMode.SAP_3D);
        assertEquals(BroadphaseMode.SAP_3D, sapWorld.broadphaseMode());
        populateFallingScene(bvhWorld);
        populateFallingScene(sapWorld);
        for (int i = 0; i < 120; i++) {
            bvhWorld.step(1.0 / 60.0);
            sapWorld.step(1.0 / 60.0);
        }
        assertEquals(bvhWorld.bodies().get(1).position().y(), sapWorld.bodies().get(1).position().y(), 1e-12);
    }

    private static void populateFallingScene(PhysicsWorld world) {
        world.createBody(new BoxShape(new Vec3(10, 0.5, 10)), 0.0, new Vec3(0, -0.5, 0), Quat.IDENTITY);
        world.createBody(new BoxShape(new Vec3(0.5, 0.5, 0.5)), 1.0, new Vec3(0, 2.0, 0), Quat.IDENTITY);
    }

    private static Set<Long> collectUserPairs(SweepAndPruneBroadphase sap) {
        Set<Long> out = new HashSet<>(sap.pairCount() * 2 + 16);
        for (int i = 0; i < sap.pairCount(); i++) {
            long key = sap.pairAt(i);
            int u = sap.userData(BroadphasePairCache.proxyA(key));
            int v = sap.userData(BroadphasePairCache.proxyB(key));
            out.add(pair(u, v));
        }
        return out;
    }

    private static Set<Long> collectBvhUserPairs(BroadphasePairCache bvh) {
        Set<Long> out = new HashSet<>(bvh.pairCount() * 2 + 16);
        DynamicAabbTree tree = bvh.tree();
        for (int i = 0; i < bvh.pairCount(); i++) {
            long key = bvh.pairAt(i);
            int u = tree.userData(BroadphasePairCache.proxyA(key));
            int v = tree.userData(BroadphasePairCache.proxyB(key));
            out.add(pair(u, v));
        }
        return out;
    }

    private static long pair(int a, int b) {
        int lo = Math.min(a, b);
        int hi = Math.max(a, b);
        return ((long) lo << 32) | (hi & 0xFFFF_FFFFL);
    }

    private static Aabb toAabb(double[] b) {
        return new Aabb(b[0], b[1], b[2], b[3], b[4], b[5]);
    }
}

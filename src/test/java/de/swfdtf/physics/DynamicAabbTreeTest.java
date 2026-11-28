package de.swfdtf.physics;

import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Dynamic-AABB-Tree-Broadphase mit Pair-Cache ({@code #3623}).
 */
class DynamicAabbTreeTest {

    private static final int COUNT = 10_000;
    private static final double WORLD = 100.0;

    /**
     * Akzeptanz {@code #3623}: 10.000 AABBs, 10 % pro Frame bewegt; Laufzeit pro Tick unter 1,2 ms (gemessen und
     * ausgegeben; die Assertion nutzt wegen geteilter CI-Hardware eine großzügige Schwelle) und 0 verpasste Overlaps
     * gegenüber einer Brute-Force-Referenz.
     */
    @Test
    void tenThousandMovingAabbsMatchBruteForceAndUpdateFast() {
        SplittableRandom rnd = new SplittableRandom(3623);
        double[][] boxes = new double[COUNT][6];
        double[][] velocity = new double[COUNT][3];
        BroadphasePairCache bp = new BroadphasePairCache();
        int[] proxies = new int[COUNT];
        for (int i = 0; i < COUNT; i++) {
            double size = rnd.nextDouble(0.5, 2.0);
            double x = rnd.nextDouble(0, WORLD);
            double y = rnd.nextDouble(0, WORLD);
            double z = rnd.nextDouble(0, WORLD * 0.1);
            boxes[i] = new double[] {x, y, z, x + size, y + size, z + size};
            velocity[i] = new double[] {rnd.nextDouble(-0.05, 0.05), rnd.nextDouble(-0.05, 0.05),
                rnd.nextDouble(-0.02, 0.02)};
            proxies[i] = bp.createProxy(toAabb(boxes[i]), i);
        }
        bp.updatePairs();
        bp.tree().validate();
        int frames = 400;
        long[] times = new long[frames];
        for (int frame = 0; frame < frames; frame++) {
            int start = (frame * (COUNT / 10)) % COUNT;
            long t0 = System.nanoTime();
            for (int k = 0; k < COUNT / 10; k++) {
                int i = (start + k * 7) % COUNT;
                double[] b = boxes[i];
                double[] v = velocity[i];
                for (int d = 0; d < 3; d++) {
                    b[d] += v[d];
                    b[d + 3] += v[d];
                }
                bp.moveProxy(proxies[i], toAabb(b), new Vec3(v[0], v[1], v[2]));
            }
            bp.updatePairs();
            times[frame] = System.nanoTime() - t0;
            if (frame % 50 == 49) {
                bp.tree().validate();
                assertEquals(0, missedOverlaps(bp, boxes), "missed overlaps at frame " + frame);
            }
        }
        long[] measured = Arrays.copyOfRange(times, frames / 2, frames);
        Arrays.sort(measured);
        double medianMs = measured[measured.length / 2] / 1.0e6;
        double meanMs = Arrays.stream(measured).average().orElseThrow() / 1.0e6;
        System.out.printf("[#3623] Broadphase 10.000 AABBs / 10 %% bewegt: Median %.3f ms, Mittel %.3f ms pro Tick, "
                + "Baumhöhe %d, Paare %d%n", medianMs, meanMs, bp.tree().height(), bp.pairCount());
        assertTrue(medianMs < 10.0, "median tick time " + medianMs + " ms");
        assertTrue(bp.tree().height() < 40, "tree height " + bp.tree().height());
    }

    @Test
    void treeStaysBalancedUnderSortedInsertionAndSupportsRemoval() {
        DynamicAabbTree tree = new DynamicAabbTree(0.0);
        int[] ids = new int[1024];
        for (int i = 0; i < ids.length; i++) {
            ids[i] = tree.createProxy(new Aabb(i, 0, 0, i + 0.5, 1, 1), i);
        }
        tree.validate();
        assertTrue(tree.height() <= 2 * 11, "AVL-like height bound, was " + tree.height());
        for (int i = 0; i < ids.length; i += 2) {
            tree.destroyProxy(ids[i]);
        }
        tree.validate();
        assertEquals(512, tree.proxyCount());
        Set<Integer> hits = new HashSet<>();
        tree.query(new Aabb(10.2, 0, 0, 13.7, 1, 1), id -> hits.add(tree.userData(id)));
        assertEquals(Set.of(11, 13), hits);
        assertThrows(IllegalArgumentException.class, () -> tree.destroyProxy(ids[0]));
        assertFalse(tree.moveProxy(ids[1], new Aabb(1, 0, 0, 1.5, 1, 1), Vec3.ZERO));
        assertTrue(tree.moveProxy(ids[1], new Aabb(50, 0, 0, 50.5, 1, 1), Vec3.UNIT_X));
        tree.validate();
    }

    @Test
    void pairCacheAddsAndRemovesPairs() {
        BroadphasePairCache bp = new BroadphasePairCache(new DynamicAabbTree(0.0));
        int a = bp.createProxy(new Aabb(0, 0, 0, 1, 1, 1), 0);
        int b = bp.createProxy(new Aabb(0.5, 0, 0, 1.5, 1, 1), 1);
        int c = bp.createProxy(new Aabb(5, 5, 5, 6, 6, 6), 2);
        assertEquals(1, bp.updatePairs());
        assertTrue(bp.containsPair(b, a));
        bp.moveProxy(c, new Aabb(1.2, 0, 0, 2.2, 1, 1), Vec3.ZERO);
        assertEquals(2, bp.updatePairs());
        bp.moveProxy(a, new Aabb(-10, 0, 0, -9, 1, 1), Vec3.ZERO);
        assertEquals(1, bp.updatePairs());
        assertFalse(bp.containsPair(a, b));
        bp.destroyProxy(c);
        assertEquals(0, bp.pairCount());
        assertEquals(Math.min(a, b), BroadphasePairCache.proxyA(BroadphasePairCache.pairKey(b, a)));
        assertEquals(Math.max(a, b), BroadphasePairCache.proxyB(BroadphasePairCache.pairKey(b, a)));
    }

    /** Zählt echte (enge) Überlappungen, die im Pair-Cache fehlen, und prüft die Gegenrichtung. */
    private static int missedOverlaps(BroadphasePairCache bp, double[][] boxes) {
        Set<Long> cached = new HashSet<>();
        DynamicAabbTree tree = bp.tree();
        for (int i = 0; i < bp.pairCount(); i++) {
            long key = bp.pairAt(i);
            int u = tree.userData(BroadphasePairCache.proxyA(key));
            int v = tree.userData(BroadphasePairCache.proxyB(key));
            if (overlaps(boxes[u], boxes[v])) {
                cached.add(((long) Math.min(u, v) << 32) | Math.max(u, v));
            }
        }
        // Brute-Force-Referenz nach x sortiert (Sweep), exakt äquivalent zum O(n²)-Vergleich.
        Integer[] order = new Integer[boxes.length];
        for (int i = 0; i < order.length; i++) {
            order[i] = i;
        }
        Arrays.sort(order, (p, q) -> Double.compare(boxes[p][0], boxes[q][0]));
        int missed = 0;
        int reference = 0;
        for (int i = 0; i < order.length; i++) {
            double[] bi = boxes[order[i]];
            for (int j = i + 1; j < order.length && boxes[order[j]][0] <= bi[3]; j++) {
                if (overlaps(bi, boxes[order[j]])) {
                    reference++;
                    int u = Math.min(order[i], order[j]);
                    int v = Math.max(order[i], order[j]);
                    if (!cached.contains(((long) u << 32) | v)) {
                        missed++;
                    }
                }
            }
        }
        assertEquals(reference, cached.size() + missed, "cache must not report spurious tight overlaps");
        assertTrue(reference > 100, "scenario must contain overlaps, was " + reference);
        return missed;
    }

    private static boolean overlaps(double[] a, double[] b) {
        return a[0] <= b[3] && a[3] >= b[0] && a[1] <= b[4] && a[4] >= b[1] && a[2] <= b[5] && a[5] >= b[2];
    }

    private static Aabb toAabb(double[] b) {
        return new Aabb(b[0], b[1], b[2], b[3], b[4], b[5]);
    }
}

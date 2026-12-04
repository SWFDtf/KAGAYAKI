package de.swfdtf.world;

import de.swfdtf.math.SplitMix64;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * HPA*-Cluster-Graph-Pathfinder ({@code #4435}).
 */
class HpaStarPathfinderTest {

    private static final int SIZE = 4000;

    /** Serpentinen-Welt (4×4 km, 1-m-Zellen) mit Zufallshindernissen: Wände erzwingen lange Umwege. */
    private static boolean[] world() {
        boolean[] walk = new boolean[SIZE * SIZE];
        Arrays.fill(walk, true);
        SplitMix64 rng = new SplitMix64(4435L);
        for (int i = 0; i < 40_000; i++) {
            int x = (int) ((rng.nextLong() >>> 1) % (SIZE - 12));
            int y = (int) ((rng.nextLong() >>> 1) % (SIZE - 12));
            int w = 2 + (int) ((rng.nextLong() >>> 1) % 8);
            int h = 2 + (int) ((rng.nextLong() >>> 1) % 8);
            for (int yy = y; yy < y + h; yy++) {
                Arrays.fill(walk, yy * SIZE + x, yy * SIZE + x + w, false);
            }
        }
        for (int k = 1; k <= 9; k++) {
            int y = k * 400;
            for (int yy = y; yy < y + 3; yy++) {
                Arrays.fill(walk, yy * SIZE, yy * SIZE + SIZE, false);
                int gapStart = k % 2 == 1 ? SIZE - 100 : 0;
                Arrays.fill(walk, yy * SIZE + gapStart, yy * SIZE + gapStart + 100, true);
            }
        }
        for (int[] spot : new int[][] {{5, 5}, {3990, 3990}, {3990, 10}, {10, 3980}, {2000, 200}, {1500, 3700}}) {
            for (int dy = -3; dy <= 3; dy++) {
                Arrays.fill(walk, (spot[1] + dy) * SIZE + spot[0] - 3, (spot[1] + dy) * SIZE + spot[0] + 4, true);
            }
        }
        return walk;
    }

    private static void assertValidPath(boolean[] walk, HpaStarPathfinder.PathResult r, int sx, int sy, int gx,
                                        int gy) {
        int[] p = r.cells();
        assertEquals(sy * SIZE + sx, p[0]);
        assertEquals(gy * SIZE + gx, p[p.length - 1]);
        for (int i = 0; i < p.length; i++) {
            assertTrue(walk[p[i]], "Pfadzelle blockiert");
            if (i > 0) {
                int dx = Math.abs(p[i] % SIZE - p[i - 1] % SIZE);
                int dy = Math.abs(p[i] / SIZE - p[i - 1] / SIZE);
                assertTrue(dx <= 1 && dy <= 1 && dx + dy > 0, "Schritt nicht benachbart");
                if (dx + dy == 2) {
                    int a = p[i - 1] % SIZE + (p[i] % SIZE - p[i - 1] % SIZE);
                    int b = p[i - 1] / SIZE + (p[i] / SIZE - p[i - 1] / SIZE);
                    assertTrue(walk[p[i - 1] / SIZE * SIZE + a] && walk[b * SIZE + p[i - 1] % SIZE],
                            "Ecken-Schneiden");
                }
            }
        }
    }

    @Test
    void hpaExpandsAtLeast90PercentFewerNodesThanFlatAStarOnA4kmWorld() {
        boolean[] walk = world();
        long t0 = System.nanoTime();
        HpaStarPathfinder hpa = new HpaStarPathfinder(SIZE, SIZE, walk, HpaStarPathfinder.DEFAULT_CLUSTER_SIZE);
        System.out.println("HPA* Vorberechnung: " + (System.nanoTime() - t0) / 1_000_000 + " ms, Portale="
                + hpa.portalCount());
        int[][] queries = {{5, 5, 3990, 3990}, {3990, 10, 10, 3980}, {2000, 200, 1500, 3700}};
        long flatTotal = 0;
        long hpaTotal = 0;
        for (int[] q : queries) {
            HpaStarPathfinder.PathResult flat = hpa.findPathFlat(q[0], q[1], q[2], q[3]);
            HpaStarPathfinder.PathResult fast = hpa.findPath(q[0], q[1], q[2], q[3]);
            assertTrue(flat.found() && fast.found(), "beide Verfahren finden einen Pfad");
            assertValidPath(walk, fast, q[0], q[1], q[2], q[3]);
            assertTrue(fast.cost() <= flat.cost() * 1.3, "HPA*-Kosten " + fast.cost() + " vs " + flat.cost());
            double reduction = 1.0 - (double) fast.expanded() / flat.expanded();
            System.out.println("Query " + Arrays.toString(q) + ": flach=" + flat.expanded() + " hpa="
                    + fast.expanded() + " Reduktion=" + String.format("%.2f%%", reduction * 100)
                    + " Kosten flach/hpa=" + flat.cost() + "/" + fast.cost());
            assertTrue(reduction >= 0.90, "Reduktion nur " + reduction);
            flatTotal += flat.expanded();
            hpaTotal += fast.expanded();
        }
        assertTrue(1.0 - (double) hpaTotal / flatTotal >= 0.90);
    }

    @Test
    void blockedOrDisconnectedTargetsYieldNoPath() {
        boolean[] walk = new boolean[128 * 128];
        Arrays.fill(walk, true);
        for (int y = 0; y < 128; y++) {
            walk[y * 128 + 64] = false;
        }
        HpaStarPathfinder hpa = new HpaStarPathfinder(128, 128, walk, 32);
        assertFalse(hpa.findPath(10, 10, 100, 100).found(), "Wand trennt die Karte");
        assertFalse(hpa.findPath(64, 5, 100, 100).found(), "Start blockiert");
        assertTrue(hpa.findPath(10, 10, 60, 100).found());
    }
}

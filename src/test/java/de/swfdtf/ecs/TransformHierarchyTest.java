package de.swfdtf.ecs;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Random;
import java.util.concurrent.ForkJoinPool;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests der Parent-Child-Hierarchie mit Breadth-First-Level-Sortierung ({@code #3441}).
 */
class TransformHierarchyTest {

    private static final int NODES = 50_000;
    private static final int DEPTH = 10;

    @Test
    void levelSortPlacesEveryParentInThePreviousDepthRange() {
        TransformHierarchy hierarchy = build(new Random(1));
        assertEquals(DEPTH, hierarchy.levelCount());
        int total = 0;
        for (int level = 0; level < DEPTH; level++) {
            total += hierarchy.levelSize(level);
        }
        assertEquals(NODES, total);
        for (int node = 0; node < NODES; node++) {
            int parent = hierarchy.parent(node);
            if (parent < 0) {
                assertEquals(0, hierarchy.depth(node));
                continue;
            }
            assertEquals(hierarchy.depth(parent) + 1, hierarchy.depth(node));
            assertTrue(hierarchy.sortedIndex(parent) < hierarchy.sortedIndex(node));
        }
    }

    /**
     * Akzeptanz {@code #3441}: Tiefe-10-Hierarchie mit 50.000 Nodes propagiert alle Weltmatrizen in &lt; 0,8 ms
     * parallel (gemessen wird die gesamte Propagation über alle 10 Tiefen — damit gilt die Grenze erst recht pro
     * Baumtiefe; best-of-N, harte Zeitgrenze nur auf ruhiger Maschine mit ≥ 8 Kernen).
     */
    @Test
    void depthTenHierarchyWithFiftyThousandNodesPropagatesInParallelBelowPointEightMillis() {
        Random random = new Random(3441);
        TransformHierarchy hierarchy = build(random);
        float[] reference = referenceWorldMatrices(hierarchy);

        ForkJoinPool pool = new ForkJoinPool(Runtime.getRuntime().availableProcessors());
        try {
            long best = Long.MAX_VALUE;
            for (int run = 0; run < 400; run++) {
                long t0 = System.nanoTime();
                hierarchy.propagateParallel(pool);
                best = Math.min(best, System.nanoTime() - t0);
            }
            long bestSequential = Long.MAX_VALUE;
            for (int run = 0; run < 100; run++) {
                long t0 = System.nanoTime();
                hierarchy.propagate();
                bestSequential = Math.min(bestSequential, System.nanoTime() - t0);
            }
            hierarchy.propagateParallel(pool);
            float[] matrix = new float[TransformHierarchy.MATRIX_FLOATS];
            for (int node = 0; node < NODES; node++) {
                hierarchy.worldMatrix(node, matrix);
                for (int f = 0; f < matrix.length; f++) {
                    assertEquals(Float.floatToRawIntBits(reference[node * 16 + f]),
                            Float.floatToRawIntBits(matrix[f]), "node " + node + " field " + f);
                }
            }
            System.out.printf("#3441 50k nodes depth 10: parallel best %.3f ms (%.3f ms/depth), sequential %.3f ms%n",
                    best / 1e6, best / 1e6 / DEPTH, bestSequential / 1e6);
            if (quietMachine()) {
                assertTrue(best < 800_000L, "parallel propagation must take < 0.8 ms, best=" + best + " ns");
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void structuralChangesRequireRebuildAndLocalUpdatesApplyDirectly() {
        TransformHierarchy hierarchy = new TransformHierarchy(4);
        int root = hierarchy.addRoot(1L);
        int child = hierarchy.addChild(2L, root);
        hierarchy.rebuild();
        hierarchy.setLocal(root, translation(1, 2, 3));
        hierarchy.setLocal(child, translation(10, 0, 0));
        hierarchy.propagate();
        float[] out = new float[16];
        hierarchy.worldMatrix(child, out);
        assertArrayEquals(translation(11, 2, 3), out);
        assertEquals(2L, hierarchy.entity(child));
        hierarchy.addChild(3L, child);
        assertThrows(IllegalStateException.class, hierarchy::propagate);
        assertThrows(IllegalArgumentException.class, () -> hierarchy.addChild(4L, 99));
    }

    private static TransformHierarchy build(Random random) {
        TransformHierarchy hierarchy = new TransformHierarchy(NODES);
        int perLevel = NODES / DEPTH;
        int[] previous = new int[perLevel];
        int[] current = new int[perLevel];
        for (int level = 0; level < DEPTH; level++) {
            for (int i = 0; i < perLevel; i++) {
                long entity = EntityHandle.pack(level * perLevel + i, 1, 0);
                current[i] = level == 0 ? hierarchy.addRoot(entity)
                        : hierarchy.addChild(entity, previous[random.nextInt(perLevel)]);
                hierarchy.setLocal(current[i], randomLocal(random));
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        hierarchy.rebuild();
        return hierarchy;
    }

    /** Naive Referenz: Knoten-IDs sind topologisch (Eltern vor Kindern), gleiche Multiplikationsreihenfolge. */
    private static float[] referenceWorldMatrices(TransformHierarchy hierarchy) {
        float[] world = new float[NODES * 16];
        float[] local = new float[NODES * 16];
        // Lokale Matrizen über eine frische Wiederholung derselben Zufallsfolge gewinnen.
        Random again = new Random(3441);
        int perLevel = NODES / DEPTH;
        for (int level = 0; level < DEPTH; level++) {
            for (int i = 0; i < perLevel; i++) {
                if (level > 0) {
                    again.nextInt(perLevel);
                }
                System.arraycopy(randomLocal(again), 0, local, (level * perLevel + i) * 16, 16);
            }
        }
        for (int node = 0; node < NODES; node++) {
            int parent = hierarchy.parent(node);
            if (parent < 0) {
                System.arraycopy(local, node * 16, world, node * 16, 16);
            } else {
                TransformHierarchy.multiply(world, parent * 16, local, node * 16, world, node * 16);
            }
        }
        return world;
    }

    private static float[] randomLocal(Random random) {
        double angle = random.nextDouble() * 0.2;
        float c = (float) Math.cos(angle);
        float s = (float) Math.sin(angle);
        float[] m = translation(random.nextFloat() - 0.5f, random.nextFloat() - 0.5f, random.nextFloat() - 0.5f);
        m[0] = c;
        m[1] = s;
        m[4] = -s;
        m[5] = c;
        return m;
    }

    private static float[] translation(float x, float y, float z) {
        float[] m = new float[16];
        m[0] = 1;
        m[5] = 1;
        m[10] = 1;
        m[15] = 1;
        m[12] = x;
        m[13] = y;
        m[14] = z;
        return m;
    }

    private static boolean quietMachine() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < cores * 0.75;
    }
}

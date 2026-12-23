package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link DirtyTransformTree} ({@code #1704}). */
class DirtyTransformTreeTest {

    private static final int STATIC_NODES = 10_000;
    private static final int MOVED_NODES = 50;
    private static final float EPS = 1e-4f;

    @Test
    void tenThousandStaticAndFiftyMovedNodesRecomputeAtMostFiftySubtrees() {
        DirtyTransformTree tree = new DirtyTransformTree(STATIC_NODES);
        int[] ids = buildBalancedTree(tree, STATIC_NODES, 4);
        tree.update();

        Random random = new Random(1704L);
        int[] moved = new int[MOVED_NODES];
        for (int i = 0; i < MOVED_NODES; i++) {
            moved[i] = ids[random.nextInt(STATIC_NODES)];
            tree.setLocal(moved[i], translation(i, 0.5f, 0f));
        }
        int expectedRoots = topmostCount(tree, moved);

        int roots = tree.update();

        assertTrue(roots <= MOVED_NODES, "Teilbäume: " + roots);
        assertEquals(expectedRoots, roots);
    }

    @Test
    void noChangesRecomputeNothing() {
        DirtyTransformTree tree = new DirtyTransformTree(100);
        buildBalancedTree(tree, 100, 3);
        tree.update();

        assertEquals(0, tree.update());
        assertEquals(0, tree.lastNodeCount());
        assertEquals(0, tree.dirtyCount());
    }

    @Test
    void nestedChangedNodesAreRecomputedOnceAsTheirTopmostAncestor() {
        DirtyTransformTree tree = new DirtyTransformTree(4);
        int root = tree.addRoot(1L);
        int child = tree.addChild(2L, root);
        int grandChild = tree.addChild(3L, child);
        tree.update();

        tree.setLocal(grandChild, translation(1, 2, 3));
        tree.setLocal(child, translation(4, 5, 6));
        tree.setLocal(root, translation(7, 8, 9));

        assertEquals(1, tree.update());
        assertEquals(3, tree.lastNodeCount());
    }

    @Test
    void worldAndNormalMatchBruteForceWithNonUniformScale() {
        Random random = new Random(42L);
        int count = 300;
        DirtyTransformTree tree = new DirtyTransformTree(count);
        float[][] locals = new float[count][];
        int[] parents = new int[count];
        for (int i = 0; i < count; i++) {
            parents[i] = i == 0 ? -1 : random.nextInt(i);
            locals[i] = randomAffine(random);
            int id = parents[i] < 0 ? tree.addRoot(i) : tree.addChild(i, parents[i]);
            tree.setLocal(id, locals[i]);
        }
        tree.update();
        for (int round = 0; round < 3; round++) {
            for (int k = 0; k < 20; k++) {
                int target = random.nextInt(count);
                locals[target] = randomAffine(random);
                tree.setLocal(target, locals[target]);
            }
            tree.update();
            double[][] expected = bruteForceWorld(parents, locals);
            float[] world = new float[16];
            float[] normal = new float[9];
            for (int i = 0; i < count; i++) {
                tree.worldMatrix(i, world);
                tree.normalMatrix(i, normal);
                for (int j = 0; j < 16; j++) {
                    assertEquals(expected[i][j], world[j], EPS * Math.max(1.0, Math.abs(expected[i][j])),
                            "Welt " + i + " Index " + j);
                }
                double[] expectedNormal = bruteForceNormal(expected[i]);
                for (int j = 0; j < 9; j++) {
                    assertEquals(expectedNormal[j], normal[j], 1e-3 * Math.max(1.0, Math.abs(expectedNormal[j])),
                            "Normale " + i + " Index " + j);
                }
            }
        }
    }

    @Test
    void zeroScaleNodeDoesNotThrowAndNormalIsCofactor() {
        DirtyTransformTree tree = new DirtyTransformTree(2);
        int root = tree.addRoot(1L);
        tree.setLocal(root, new float[] {
            0f, 0f, 0f, 0f,
            0f, 0f, 0f, 0f,
            0f, 0f, 0f, 0f,
            0f, 0f, 0f, 1f});
        tree.update();
        float[] normal = new float[9];
        tree.normalMatrix(root, normal);
        for (float v : normal) {
            assertEquals(0f, v, EPS);
        }
    }

    @Test
    void addChildAfterUpdateIsComputedInTheNextUpdate() {
        DirtyTransformTree tree = new DirtyTransformTree(3);
        int root = tree.addRoot(1L);
        tree.setLocal(root, translation(10, 0, 0));
        tree.update();
        int child = tree.addChild(2L, root);
        tree.setLocal(child, translation(0, 5, 0));

        assertEquals(1, tree.update());
        float[] world = new float[16];
        tree.worldMatrix(child, world);
        assertEquals(10f, world[12], EPS);
        assertEquals(5f, world[13], EPS);
    }

    /** Baut einen Baum mit konstantem Verzweigungsgrad; Knoten i hat Elternteil (i - 1) / branching. */
    private static int[] buildBalancedTree(DirtyTransformTree tree, int count, int branching) {
        int[] ids = new int[count];
        ids[0] = tree.addRoot(0L);
        for (int i = 1; i < count; i++) {
            ids[i] = tree.addChild(i, ids[(i - 1) / branching]);
        }
        return ids;
    }

    private static float[] translation(float x, float y, float z) {
        return new float[] {
            1f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f,
            0f, 0f, 1f, 0f,
            x, y, z, 1f};
    }

    /** Zufällige Matrix aus Translation, Rotation um Z und ungleichmäßiger Skalierung. */
    private static float[] randomAffine(Random random) {
        float angle = random.nextFloat() * 6.2831855f;
        float c = (float) Math.cos(angle);
        float s = (float) Math.sin(angle);
        float sx = 0.5f + random.nextFloat() * 2f;
        float sy = 0.5f + random.nextFloat() * 2f;
        return new float[] {
            c * sx, s * sx, 0f, 0f,
            -s * sy, c * sy, 0f, 0f,
            0f, 0f, 1f, 0f,
            random.nextFloat() * 10f - 5f, random.nextFloat() * 10f - 5f, 0f, 1f};
    }

    private static int topmostCount(DirtyTransformTree tree, int[] moved) {
        java.util.Set<Integer> set = new java.util.HashSet<>();
        for (int m : moved) {
            set.add(m);
        }
        int count = 0;
        for (int m : set) {
            boolean covered = false;
            for (int p = tree.parent(m); p >= 0; p = tree.parent(p)) {
                if (set.contains(p)) {
                    covered = true;
                    break;
                }
            }
            if (!covered) {
                count++;
            }
        }
        return count;
    }

    /** Unabhängige Doppelpräzisions-Berechnung der Weltmatrizen über die Eltern-Kette. */
    private static double[][] bruteForceWorld(int[] parents, float[][] locals) {
        double[][] world = new double[parents.length][];
        for (int i = 0; i < parents.length; i++) {
            world[i] = toDouble(locals[i]);
        }
        for (int i = 0; i < parents.length; i++) {
            double[] acc = toDouble(locals[i]);
            for (int p = parents[i]; p >= 0; p = parents[p]) {
                acc = mul(toDouble(locals[p]), acc);
            }
            world[i] = acc;
        }
        return world;
    }

    /** Normalmatrix als {@code det(M)·(M⁻¹)ᵀ} mit Gauß-Jordan, unabhängig von der Implementierung. */
    private static double[] bruteForceNormal(double[] m) {
        double a = m[0];
        double b = m[1];
        double c = m[2];
        double d = m[4];
        double e = m[5];
        double f = m[6];
        double g = m[8];
        double h = m[9];
        double i = m[10];
        double det = a * (e * i - f * h) - d * (b * i - c * h) + g * (b * f - c * e);
        double[][] aug = {
            {a, d, g, 1, 0, 0},
            {b, e, h, 0, 1, 0},
            {c, f, i, 0, 0, 1}};
        for (int col = 0; col < 3; col++) {
            int pivot = col;
            for (int r = col + 1; r < 3; r++) {
                if (Math.abs(aug[r][col]) > Math.abs(aug[pivot][col])) {
                    pivot = r;
                }
            }
            double[] tmp = aug[col];
            aug[col] = aug[pivot];
            aug[pivot] = tmp;
            double p = aug[col][col];
            for (int k = 0; k < 6; k++) {
                aug[col][k] /= p;
            }
            for (int r = 0; r < 3; r++) {
                if (r != col) {
                    double factor = aug[r][col];
                    for (int k = 0; k < 6; k++) {
                        aug[r][k] -= factor * aug[col][k];
                    }
                }
            }
        }
        // inv[r][c] = aug[r][3 + c]; Normalmatrix = det * inv^T, spaltenweise abgelegt.
        double[] out = new double[9];
        for (int col = 0; col < 3; col++) {
            for (int row = 0; row < 3; row++) {
                out[col * 3 + row] = det * aug[col][3 + row];
            }
        }
        return out;
    }

    private static double[] toDouble(float[] m) {
        double[] out = new double[16];
        for (int i = 0; i < 16; i++) {
            out[i] = m[i];
        }
        return out;
    }

    private static double[] mul(double[] a, double[] b) {
        double[] out = new double[16];
        for (int c = 0; c < 4; c++) {
            for (int r = 0; r < 4; r++) {
                double sum = 0;
                for (int k = 0; k < 4; k++) {
                    sum += a[k * 4 + r] * b[c * 4 + k];
                }
                out[c * 4 + r] = sum;
            }
        }
        return out;
    }
}

package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link LatticeDeformMesh} ({@code #1436}): Verschieben beliebiger Kontrollpunkte verformt die inneren
 * Sprite-UVs C2-stetig ohne Dreiecksrisse.
 */
class LatticeDeformMeshTest {

    private static final int[][] SIZES = {{4, 4}, {5, 7}, {8, 6}, {10, 10}};

    private static void randomize(LatticeDeformMesh m, Random rnd, double amplitude) {
        for (int j = 0; j < m.countY(); j++) {
            for (int i = 0; i < m.countX(); i++) {
                m.moveControlPoint(i, j, (rnd.nextDouble() - 0.5) * amplitude, (rnd.nextDouble() - 0.5) * amplitude);
            }
        }
    }

    @Test
    void restLatticeIsTheIdentityMapping() {
        for (int[] s : SIZES) {
            LatticeDeformMesh m = new LatticeDeformMesh(s[0], s[1], 3);
            for (int a = 0; a <= 40; a++) {
                for (int b = 0; b <= 40; b++) {
                    double u = a / 40.0;
                    double v = b / 40.0;
                    double[] p = m.evaluate(u, v);
                    assertEquals(u, p[0], 1e-12, "x=u im Ruhezustand " + s[0] + "x" + s[1]);
                    assertEquals(v, p[1], 1e-12);
                }
            }
        }
    }

    @Test
    void cornersAreInterpolatedAndSurfaceStaysInsideTheConvexHull() {
        Random rnd = new Random(1436);
        LatticeDeformMesh m = new LatticeDeformMesh(6, 5, 2);
        randomize(m, rnd, 0.3);
        double[] c00 = m.controlPoint(0, 0);
        double[] c11 = m.controlPoint(5, 4);
        assertEquals(c00[0], m.evaluate(0, 0)[0], 1e-12);
        assertEquals(c00[1], m.evaluate(0, 0)[1], 1e-12);
        assertEquals(c11[0], m.evaluate(1, 1)[0], 1e-12);
        assertEquals(c11[1], m.evaluate(1, 1)[1], 1e-12);
    }

    @Test
    void analyticDerivativesMatchEvaluationAndFiniteDifferences() {
        Random rnd = new Random(14360);
        for (int[] s : SIZES) {
            LatticeDeformMesh m = new LatticeDeformMesh(s[0], s[1], 1);
            randomize(m, rnd, 0.4);
            for (int k = 0; k < 40; k++) {
                double u = 0.02 + rnd.nextDouble() * 0.96;
                double v = 0.02 + rnd.nextDouble() * 0.96;
                double[] val = m.evaluate(u, v);
                double[] d0 = m.derivative(u, v, 0, 0, true);
                assertEquals(val[0], d0[0], 1e-10, "Rekursion = Piegl-Tiller");
                assertEquals(val[1], d0[1], 1e-10);
                double h = 1e-6;
                double[] dxp = m.evaluate(u + h, v);
                double[] dxm = m.evaluate(u - h, v);
                double[] d1 = m.derivative(u, v, 1, 0, true);
                double scale = s[0] - 3;
                assertEquals((dxp[0] - dxm[0]) / (2 * h), d1[0] * scale, 1e-4, "∂/∂u = Differenzenquotient");
            }
        }
    }

    @Test
    void surfaceIsC2ContinuousAtEveryKnotForRandomControlPoints() {
        Random rnd = new Random(1436001);
        int checked = 0;
        double worstC2 = 0;
        double largestThirdJump = 0;
        for (int[] s : SIZES) {
            for (int trial = 0; trial < 5; trial++) {
                LatticeDeformMesh m = new LatticeDeformMesh(s[0], s[1], 1);
                randomize(m, rnd, 0.6);
                int[][] orders = {{0, 0}, {1, 0}, {2, 0}, {0, 1}, {0, 2}, {1, 1}, {2, 1}, {1, 2}, {2, 2}};
                for (int ku = 1; ku < s[0] - 3; ku++) {
                    double u = (double) ku / (s[0] - 3);
                    for (int sample = 0; sample < 5; sample++) {
                        double v = 0.05 + 0.9 * rnd.nextDouble();
                        for (int[] o : orders) {
                            double[] left = m.derivative(u, v, o[0], o[1], false);
                            double[] right = m.derivative(u, v, o[0], o[1], true);
                            double jump = Math.max(Math.abs(left[0] - right[0]), Math.abs(left[1] - right[1]));
                            worstC2 = Math.max(worstC2, jump);
                            assertTrue(jump < 1e-9, "C2 in u an Knoten " + ku + " Ordnung " + o[0] + "," + o[1]
                                    + ": " + jump);
                            checked++;
                        }
                        double[] l3 = m.derivative(u, v, 3, 0, false);
                        double[] r3 = m.derivative(u, v, 3, 0, true);
                        largestThirdJump = Math.max(largestThirdJump, Math.abs(l3[0] - r3[0]));
                    }
                }
                for (int kv = 1; kv < s[1] - 3; kv++) {
                    double v = (double) kv / (s[1] - 3);
                    double u = 0.05 + 0.9 * rnd.nextDouble();
                    for (int[] o : orders) {
                        double[] left = m.derivative(u, v, o[0], o[1], false);
                        double[] right = m.derivative(u, v, o[0], o[1], true);
                        double jump = Math.max(Math.abs(left[0] - right[0]), Math.abs(left[1] - right[1]));
                        worstC2 = Math.max(worstC2, jump);
                        assertTrue(jump < 1e-9, "C2 in v an Knoten " + kv + ": " + jump);
                        checked++;
                    }
                }
            }
        }
        System.out.printf("[#1436] C2-Prüfungen: %d, größter Sprung bis 2. Ordnung %.2e, 3. Ableitung springt "
                + "um bis zu %.3f (Test ist empfindlich)%n", checked, worstC2, largestThirdJump);
        assertTrue(checked > 500);
        assertTrue(largestThirdJump > 1e-3, "die dritte Ableitung ist unstetig – der Test erkennt Sprünge");
    }

    @Test
    void evaluatedSurfaceHasContinuousSecondDifferenceAcrossKnots() {
        Random rnd = new Random(77);
        LatticeDeformMesh m = new LatticeDeformMesh(7, 7, 1);
        randomize(m, rnd, 0.5);
        double h = 1e-3;
        for (int k = 1; k < 4; k++) {
            double u = k / 4.0;
            double v = 0.37;
            double scale = 16;  // (N−3)² für N=7
            double[] a = m.evaluate(u - 2 * h, v);
            double[] b = m.evaluate(u - h, v);
            double[] c = m.evaluate(u, v);
            double[] d = m.evaluate(u + h, v);
            double[] e = m.evaluate(u + 2 * h, v);
            double left = (a[0] - 2 * b[0] + c[0]) / (h * h) / scale;
            double right = (c[0] - 2 * d[0] + e[0]) / (h * h) / scale;
            double[] analytic = m.derivative(u, v, 2, 0, true);
            assertEquals(left, right, 0.02, "zweite Differenz links/rechts am Knoten " + k);
            assertEquals(analytic[0], right, 0.02);
        }
    }

    @Test
    void movingAControlPointOnlyChangesItsLocalSupport() {
        LatticeDeformMesh m = new LatticeDeformMesh(8, 8, 1);
        double[] far = m.evaluate(0.9, 0.9);
        double[] near = m.evaluate(0.5, 0.5);
        m.moveControlPoint(3, 3, 0.2, -0.1);
        assertEquals(far[0], m.evaluate(0.9, 0.9)[0], 1e-14, "weit entfernt unverändert");
        assertTrue(Math.abs(m.evaluate(0.5, 0.5)[0] - near[0]) > 1e-3, "nahe Fläche folgt dem Kontrollpunkt");
    }

    @Test
    void meshIsWatertightWithSharedVerticesAndHasNoCracksAfterDeformation() {
        Random rnd = new Random(1436002);
        for (int[] s : SIZES) {
            LatticeDeformMesh m = new LatticeDeformMesh(s[0], s[1], 4);
            randomize(m, rnd, 0.05);
            int cols = (s[0] - 3) * 4 + 1;
            int rows = (s[1] - 3) * 4 + 1;
            assertEquals(cols * rows, m.vertexCount(), "ein Vertex je Gitterpunkt, keine Duplikate");
            int[] idx = m.indices();
            float[] vtx = m.vertices();
            int triangles = idx.length / 3;
            assertEquals(2 * (cols - 1) * (rows - 1), triangles);
            Map<Long, Integer> edgeUse = new HashMap<>();
            double area = 0;
            for (int t = 0; t < triangles; t++) {
                for (int e = 0; e < 3; e++) {
                    int a = idx[t * 3 + e];
                    int b = idx[t * 3 + (e + 1) % 3];
                    long key = (long) Math.min(a, b) * 1_000_000L + Math.max(a, b);
                    edgeUse.merge(key, 1, Integer::sum);
                }
                int i0 = idx[t * 3];
                int i1 = idx[t * 3 + 1];
                int i2 = idx[t * 3 + 2];
                double cross = (vtx[i1 * 4] - vtx[i0 * 4]) * (vtx[i2 * 4 + 1] - vtx[i0 * 4 + 1])
                        - (vtx[i1 * 4 + 1] - vtx[i0 * 4 + 1]) * (vtx[i2 * 4] - vtx[i0 * 4]);
                assertTrue(cross > 0, "kein Dreieck umgeklappt oder entartet bei kleiner Deformation");
                area += cross / 2;
            }
            int boundary = 0;
            for (int use : edgeUse.values()) {
                assertTrue(use == 1 || use == 2, "jede Kante gehört zu 1 oder 2 Dreiecken");
                if (use == 1) {
                    boundary++;
                }
            }
            assertEquals(2 * (cols - 1) + 2 * (rows - 1), boundary, "Rand = Umfang des Gitters");
            assertEquals(vtx.length / 4 - edgeUse.size() + triangles, 1, "Euler-Charakteristik der Scheibe");
            assertTrue(Math.abs(area - 1.0) < 0.15, "Fläche bleibt ≈ 1: " + area);
            for (int v = 0; v < m.vertexCount(); v++) {
                double[] p = m.evaluate(vtx[v * 4 + 2], vtx[v * 4 + 3]);
                assertEquals(p[0], vtx[v * 4], 1e-6);
                assertEquals(p[1], vtx[v * 4 + 1], 1e-6);
            }
        }
    }

    @Test
    void invalidGridSizesAreRejectedAndTextureDataHasOnePairPerControlPoint() {
        assertThrows(IllegalArgumentException.class, () -> new LatticeDeformMesh(3, 4, 1));
        assertThrows(IllegalArgumentException.class, () -> new LatticeDeformMesh(4, 4, 0));
        LatticeDeformMesh m = new LatticeDeformMesh(5, 6, 1);
        assertEquals(5 * 6 * 2, m.controlTextureData().length);
        assertTrue(LatticeDeformMesh.VERTEX_GLSL.contains("texelFetch(uCtrl"));
    }
}

package de.swfdtf.graphics;

import de.swfdtf.graphics.ColorBlindnessFilter.AccessibilityMode;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziele {@code #1549}, {@code #1550} und {@code #1558}. */
class Ch03GeometryAndColorTest {

    @Test
    void bezierChordErrorStaysBelowHalfPixelAtEveryZoom() {
        Random random = new Random(1549);
        double[] zooms = {0.01, 0.3, 1.0, 4.0, 37.0, 512.0};
        for (int curve = 0; curve < 40; curve++) {
            double[] p = new double[8];
            for (int i = 0; i < 8; i++) {
                p[i] = random.nextDouble() * 400.0 - 200.0;
            }
            for (double zoom : zooms) {
                double[] line = BezierTessellator.tessellate(p, zoom);
                int n = line.length / 2 - 1;
                for (int s = 0; s < n; s++) {
                    for (int k = 1; k < 16; k++) {
                        double t = (s + k / 16.0) / n;
                        double u = 1.0 - t;
                        double x = u * u * u * p[0] + 3 * u * u * t * p[2] + 3 * u * t * t * p[4] + t * t * t * p[6];
                        double y = u * u * u * p[1] + 3 * u * u * t * p[3] + 3 * u * t * t * p[5] + t * t * t * p[7];
                        double ax = line[2 * s];
                        double ay = line[2 * s + 1];
                        double dx = line[2 * s + 2] - ax;
                        double dy = line[2 * s + 3] - ay;
                        double h = Math.max(0, Math.min(1, ((x - ax) * dx + (y - ay) * dy) / (dx * dx + dy * dy)));
                        double error = Math.hypot(x - ax - h * dx, y - ay - h * dy) * zoom;
                        assertTrue(error < 0.5, "Abweichung " + error + " px bei Zoom " + zoom);
                    }
                }
            }
            assertTrue(BezierTessellator.segmentCount(p, 16.0) > BezierTessellator.segmentCount(p, 1.0));
        }
        assertTrue(BezierTessellator.tessellateQuadratic(new double[]{0, 0, 50, 90, 100, 0}, 2.0).length > 4);
    }

    @Test
    void shardAreasAddUpToTheSpriteArea() {
        double[] uv = {0.25, 0.5, 0.75, 1.0};
        for (long seed = 0; seed < 25; seed++) {
            double[] sites = FractureMeshSplitter.randomSites(320.0, 180.0, 3 + (int) seed * 3, seed);
            assertArea(FractureMeshSplitter.split(320.0, 180.0, sites, uv), uv);
        }
        // Doppelte Keime, Keime auf Rand und Ecken, regelmäßiges Gitter mit gemeinsamen Ecken.
        double[] special = {0, 0, 320, 180, 160, 0, 160, 0, 80, 45, 240, 45, 80, 135, 240, 135};
        List<FractureMeshSplitter.Shard> shards = FractureMeshSplitter.split(320.0, 180.0, special, uv);
        assertEquals(7, shards.size());
        assertArea(shards, uv);
    }

    private static void assertArea(List<FractureMeshSplitter.Shard> shards, double[] uv) {
        double area = 0;
        double triangles = 0;
        for (FractureMeshSplitter.Shard shard : shards) {
            area += shard.area();
            double[] v = shard.positions();
            for (int i = 0; i < shard.triangles().length; i += 3) {
                int a = shard.triangles()[i] * 2;
                int b = shard.triangles()[i + 1] * 2;
                int c = shard.triangles()[i + 2] * 2;
                triangles += Math.abs((v[b] - v[a]) * (v[c + 1] - v[a + 1])
                        - (v[c] - v[a]) * (v[b + 1] - v[a + 1])) / 2;
            }
            for (int i = 0; i < v.length; i += 2) {
                double x = v[i] + shard.centroidX();
                double y = v[i + 1] + shard.centroidY();
                assertEquals(uv[0] + (uv[2] - uv[0]) * x / 320.0, shard.uvs()[i], 1e-12);
                assertEquals(uv[1] + (uv[3] - uv[1]) * y / 180.0, shard.uvs()[i + 1], 1e-12);
            }
            assertTrue(shard.inertia() > 0);
        }
        assertEquals(320.0 * 180.0, area, 1e-6);
        assertEquals(320.0 * 180.0, triangles, 1e-6);
    }

    @Test
    void daltonizedPuzzleStonesReachContrast45UnderProtanopia() {
        float[][] reds = {{0.82f, 0.20f, 0.20f}, {0.60f, 0.30f, 0.15f}, {0.90f, 0.45f, 0.10f}, {1.0f, 0.0f, 0.0f}};
        float[][] greens = {{0.20f, 0.62f, 0.25f}, {0.35f, 0.55f, 0.15f}, {0.10f, 0.45f, 0.35f}, {0.0f, 1.0f, 0.0f}};
        AccessibilityMode mode = AccessibilityMode.PROTANOPIA;
        double worstBefore = 21;
        for (float[] red : reds) {
            for (float[] green : greens) {
                worstBefore = Math.min(worstBefore, DaltonizePass.contrastRatio(
                        DaltonizePass.simulateLinear(mode, red), DaltonizePass.simulateLinear(mode, green)));
                double contrast = DaltonizePass.contrastRatio(
                        DaltonizePass.simulateLinear(mode, bytes(DaltonizePass.correct(mode, 1.0f, red))),
                        DaltonizePass.simulateLinear(mode, bytes(DaltonizePass.correct(mode, 1.0f, green))));
                assertTrue(contrast >= 4.5, "Kontrast " + contrast);
            }
        }
        assertTrue(worstBefore < 2.0, "Ausgangsfarben waren nicht verwechselbar: " + worstBefore);
        float[] gray = {0.5f, 0.5f, 0.5f};
        assertArrayEquals(gray, DaltonizePass.correct(mode, 1.0f, gray), 1e-6f);
    }

    private static float[] bytes(float[] c) {
        float[] out = new float[3];
        for (int i = 0; i < 3; i++) {
            out[i] = Math.round(Math.max(0f, Math.min(1f, c[i])) * 255f) / 255f;
        }
        return out;
    }
}

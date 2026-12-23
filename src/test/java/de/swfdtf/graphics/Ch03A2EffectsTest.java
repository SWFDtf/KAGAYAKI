package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** CPU-Referenzen zu {@code #1461}, {@code #1462}, {@code #1464}, {@code #1465}, {@code #1468}, {@code #1469}. */
class Ch03A2EffectsTest {

    @Test
    void goboSpotIsClippedToItsCone() {
        GoboProjector2D.Light spot = new GoboProjector2D.Light(0, 0, 0, 1, Math.toRadians(30), 100);
        assertNull(GoboProjector2D.project(spot, 0, -5));
        assertNull(GoboProjector2D.project(spot, 40, 50));
        assertNull(GoboProjector2D.project(spot, 0, 100));
        assertEquals(0.5, GoboProjector2D.project(spot, 0, 50)[0], 1e-12);
    }

    @Test
    void ssaoDarkensContactSoftlyWithoutHalo() {
        int w = 64;
        float[] depth = new float[w * w];
        float[] height = new float[w * w];
        for (int i = 0; i < depth.length; i++) {
            int x = i % w;
            depth[i] = x >= 40 ? 2f : 10f;
            height[i] = x < 16 ? 20f : x >= 40 ? 30f : 0f;
        }
        float[] ao = new Ssao2DPass(8, 0.5, 8, 2).render(depth, height, w, w);
        int row = 32 * w;
        assertTrue(ao[row + 16] < 0.9f, "Kontakt dunkler: " + ao[row + 16]);
        assertTrue(ao[row + 16] < ao[row + 19] && ao[row + 19] <= ao[row + 23], "weicher Verlauf");
        for (int x = 25; x < 40; x++) {
            assertEquals(1f, ao[row + x], 0f, "kein Halo vor dem fernen Vordergrund, x=" + x);
        }
    }

    @Test
    void vectorPathDistanceMatchesDenseSampling() {
        VectorSdfLayer layer = new VectorSdfLayer();
        layer.cubic(0, 0, 10, 30, 20, -20, 30, 5);
        for (double px = -5; px <= 35; px += 1.7) {
            for (double py = -10; py <= 15; py += 1.3) {
                double best = Double.MAX_VALUE;
                for (int i = 0; i <= 20_000; i++) {
                    double t = i / 20_000.0;
                    double u = 1 - t;
                    double x = 3 * u * u * t * 10 + 3 * u * t * t * 20 + t * t * t * 30;
                    double y = 3 * u * u * t * 30 - 3 * u * t * t * 20 + t * t * t * 5;
                    best = Math.min(best, Math.hypot(x - px, y - py));
                }
                assertEquals(best, layer.distance(px, py), 2e-3, px + "/" + py);
            }
        }
    }

    @Test
    void bandCoverageIntegratesToItsPixelWidth() {
        double sum = 0;
        for (int i = -20; i < 40; i++) {
            sum += SdfStylePass.bandCoverage(i + 0.3, 2, 5);
        }
        assertEquals(5.0, sum, 1e-9);
    }

    @Test
    void burnZonesHaveNoResidualGlowAtTheEnds() {
        for (int i = 0; i <= 100; i++) {
            float m = i / 100f;
            assertEquals(BurnEdgeDissolve.Zone.INTACT, BurnEdgeDissolve.zone(m, 0f, 0.1f, 0.05f));
            assertEquals(BurnEdgeDissolve.Zone.BURNED, BurnEdgeDissolve.zone(m, 1f, 0.1f, 0.05f));
        }
    }

    @Test
    void voronoiCellsAreReproducibleAndWrapAround() {
        boolean differs = false;
        for (int i = 0; i < 200; i++) {
            float t = i / 200f;
            assertEquals(VoronoiShatterPass.cellAt(t, 0.3f, 8, 5), VoronoiShatterPass.cellAt(t, 0.3f, 8, 5));
            assertEquals(VoronoiShatterPass.cellAt(0f, t, 8, 5), VoronoiShatterPass.cellAt(1f, t, 8, 5));
            assertEquals(VoronoiShatterPass.cellAt(t, 0f, 8, 5), VoronoiShatterPass.cellAt(t, 1f, 8, 5));
            differs |= VoronoiShatterPass.cellAt(t, 0.3f, 8, 5) != VoronoiShatterPass.cellAt(t, 0.3f, 8, 6);
        }
        assertTrue(differs);
    }
}

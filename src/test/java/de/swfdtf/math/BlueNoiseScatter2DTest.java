package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link BlueNoiseScatter2D} (Ziel {@code #1536}). */
class BlueNoiseScatter2DTest {

    @Test
    void pairwiseMinimumDistanceNeverUndercutsRadiusFor10kPoints() {
        float radius = 4f;
        float[] xy = BlueNoiseScatter2D.scatter(1000f, 1000f, radius, 1536L, 10_000);
        int n = xy.length / 2;
        assertTrue(n >= 9_000, "zu wenige Punkte: " + n);
        double minDist = Double.POSITIVE_INFINITY;
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                double dx = xy[2 * i] - xy[2 * j];
                double dy = xy[2 * i + 1] - xy[2 * j + 1];
                minDist = Math.min(minDist, Math.hypot(dx, dy));
            }
        }
        assertTrue(minDist >= radius - 1e-4, "Mindestabstand unterschritten: " + minDist);
    }

    @Test
    void pointsStayInsideAreaAndAreReproducibleForSameSeed() {
        float[] a = BlueNoiseScatter2D.scatter(50f, 30f, 3f, 7L, 200);
        float[] b = BlueNoiseScatter2D.scatter(50f, 30f, 3f, 7L, 200);
        assertEquals(a.length, b.length);
        for (int i = 0; i < a.length; i += 2) {
            assertTrue(a[i] >= 0 && a[i] < 50f && a[i + 1] >= 0 && a[i + 1] < 30f);
            assertEquals(a[i], b[i], 0f);
            assertEquals(a[i + 1], b[i + 1], 0f);
        }
    }
}

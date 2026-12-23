package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1784}: Kein erzeugtes Punktepaar unterschreitet den konfigurierten Mindestabstand.
 *
 * <p>Geprüft werden alle Paare der gespeicherten Ergebnisse (nicht nur Stichproben), einmal mit konstantem
 * {@code minRadius} und einmal mit einer Dichtemaske als variabler Radiusfunktion.</p>
 */
class PropScatterPoissonTest {

    private static final int POINTS = 10_000;
    private static final float SIZE = 400f;

    @Test
    void constantMinRadiusIsNeverUndercutByAnyStoredPair() {
        float minRadius = 2.0f;
        float[] xy = new float[2 * POINTS];
        int n = new PoissonDiscSampler(1784L, PoissonDiscSampler.DEFAULT_CANDIDATES)
                .sample2D(SIZE, SIZE, minRadius, minRadius, (x, y) -> minRadius, POINTS, xy, null);
        assertTrue(n > 2000, "zu wenige Punkte: " + n);
        assertEquals(0, undercuts(xy, n, null, minRadius), "Paare unter minRadius");
    }

    @Test
    void densityMaskedRadiusIsNeverUndercutByAnyStoredPair() {
        float rMin = 1.5f;
        float rMax = 4.0f;
        // Dichtemaske: links dicht (kleiner Radius), rechts licht (großer Radius).
        PoissonDiscSampler.RadiusField2D mask = (x, y) -> rMin + (rMax - rMin) * (x / SIZE);
        float[] xy = new float[2 * POINTS];
        float[] radius = new float[POINTS];
        int n = new PoissonDiscSampler(1784L, PoissonDiscSampler.DEFAULT_CANDIDATES)
                .sample2D(SIZE, SIZE, rMin, rMax, mask, POINTS, xy, radius);
        assertTrue(n > 500, "zu wenige Punkte: " + n);
        assertEquals(0, undercuts(xy, n, radius, rMin), "Paare unter lokalem Mindestabstand");
    }

    /**
     * Zählt Paare, die den Mindestabstand unterschreiten. Mit {@code radius == null} gilt {@code constant}, sonst
     * {@code max(r_i, r_j)} (symmetrische Regel des Samplers).
     */
    private static int undercuts(float[] xy, int n, float[] radius, float constant) {
        int bad = 0;
        for (int i = 0; i < n; i++) {
            for (int j = i + 1; j < n; j++) {
                double dx = xy[2 * i] - xy[2 * j];
                double dy = xy[2 * i + 1] - xy[2 * j + 1];
                double required = radius == null ? constant : Math.max(radius[i], radius[j]);
                if (Math.sqrt(dx * dx + dy * dy) < required - 1e-4) {
                    bad++;
                }
            }
        }
        return bad;
    }
}

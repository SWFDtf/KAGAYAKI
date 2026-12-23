package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1529}. */
class ThinFilmIridescenceTest {

    @Test
    void zeroThicknessIsBlackAndReflectanceStaysInUnitRange() {
        for (double l = 380; l <= 780; l += 10) {
            assertEquals(0.0, ThinFilmIridescence.reflectance(0.0, l, 0.0), 1e-12, "dünnster Film ist schwarz");
        }
        for (double d = 200; d <= 700; d += 25) {
            for (double l = 380; l <= 780; l += 5) {
                double r = ThinFilmIridescence.reflectance(d, l, 0.3);
                assertTrue(r >= 0.0 && r <= 1.0, "Reflektivität im Bereich [0, 1]: " + r);
            }
        }
    }

    @Test
    void reflectionMaximaFollowTheNewtonInterferenceFormula() {
        // Maxima liegen bei lambda = 2 n d / (m + 1/2); wir prüfen mehrere Filmdicken zwischen 200 und 700 nm.
        for (double d = 200; d <= 700; d += 100) {
            double expected = 2.0 * ThinFilmIridescence.N_FILM * d / (1 + 0.5);
            if (expected < ThinFilmIridescence.LAMBDA_MIN || expected > ThinFilmIridescence.LAMBDA_MAX) {
                continue;
            }
            double atPeak = ThinFilmIridescence.reflectance(d, expected, 0.0);
            double before = ThinFilmIridescence.reflectance(d, expected - 15, 0.0);
            double after = ThinFilmIridescence.reflectance(d, expected + 15, 0.0);
            assertTrue(atPeak > before && atPeak > after,
                    "Maximum bei " + expected + " nm für d=" + d);
        }
    }

    @Test
    void colourChangesWithThicknessAndAngle() {
        double[] rgb200 = new double[3];
        double[] rgb450 = new double[3];
        double[] rgb450Oblique = new double[3];
        ThinFilmIridescence.color(200.0, 0.0, rgb200);
        ThinFilmIridescence.color(450.0, 0.0, rgb450);
        ThinFilmIridescence.color(450.0, Math.toRadians(60), rgb450Oblique);
        double diff = Math.abs(rgb200[0] - rgb450[0]) + Math.abs(rgb200[1] - rgb450[1])
                + Math.abs(rgb200[2] - rgb450[2]);
        assertTrue(diff > 0.05, "unterschiedliche Filmdicken ergeben unterschiedliche Farben");
        double angleDiff = Math.abs(rgb450[0] - rgb450Oblique[0]) + Math.abs(rgb450[1] - rgb450Oblique[1])
                + Math.abs(rgb450[2] - rgb450Oblique[2]);
        assertTrue(angleDiff > 0.01, "der Blickwinkel verschiebt die Farbe");
    }
}

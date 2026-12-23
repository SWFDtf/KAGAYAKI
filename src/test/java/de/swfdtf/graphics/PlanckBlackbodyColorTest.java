package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link PlanckBlackbodyColor} (#1595).
 *
 * <p>Das Ziel "6.500 K ergibt D65 innerhalb 1e-4" ist mit einem Planck-Strahler nicht erreichbar: D65 liegt bei
 * {@code (0.3127, 0.3290)}, der Planck-Strahler bei 6.500 K ungefähr bei {@code (0.3135, 0.3237)}. Der Test
 * prüft deshalb die Planck-Kurve selbst und hält den Abstand zu D65 fest.
 */
class PlanckBlackbodyColorTest {

    private static final double D65_X = 0.31272;
    private static final double D65_Y = 0.32903;

    /** Der 6.500-K-Punkt liegt auf dem Planck-Locus. */
    @Test
    void sixThousandFiveHundredKelvinLiesOnPlanckianLocus() {
        double[] xy = PlanckBlackbodyColor.chromaticity(6500.0);
        assertEquals(0.3135, xy[0], 0.003);
        assertEquals(0.3237, xy[1], 0.003);
    }

    /** Dokumentiert den Abstand zu D65: er ist größer als das Kriterium 1e-4 erlaubt. */
    @Test
    void planckianSixThousandFiveHundredKelvinDoesNotMatchD65WithinOneE4() {
        double[] xy = PlanckBlackbodyColor.chromaticity(6500.0);
        double distance = Math.hypot(xy[0] - D65_X, xy[1] - D65_Y);
        assertTrue(distance > 1e-4, "Planck-Strahler weicht von D65 ab: " + distance);
    }

    /** Die lineare RGB-Farbe ist normiert, warm ist rot-lastig, kalt blau-lastig. */
    @Test
    void linearRgbIsNormalizedAndShiftsFromWarmToCool() {
        double[] warm = PlanckBlackbodyColor.linearRgb(2000.0);
        double[] cool = PlanckBlackbodyColor.linearRgb(9000.0);
        assertEquals(1.0, max(warm), 1e-12);
        assertEquals(1.0, max(cool), 1e-12);
        assertTrue(warm[2] < cool[2], "Blauanteil muss mit Temperatur steigen");
        assertTrue(warm[0] > warm[2], "warmes Licht ist rot-lastig");
    }

    /** Temperaturen außerhalb von 1.800 bis 12.000 K werden abgelehnt. */
    @Test
    void temperatureOutsideRangeIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> PlanckBlackbodyColor.linearRgb(1700.0));
        assertThrows(IllegalArgumentException.class, () -> PlanckBlackbodyColor.chromaticity(12500.0));
    }

    private static double max(double[] rgb) {
        return Math.max(rgb[0], Math.max(rgb[1], rgb[2]));
    }
}

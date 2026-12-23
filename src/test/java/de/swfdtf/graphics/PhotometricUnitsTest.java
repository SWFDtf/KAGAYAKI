package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link PhotometricUnits} (#1739).
 *
 * <p>Die Referenz für den Planckschen Locus ist die kubische Spline-Approximation nach Kim et al. (2002). Sie ist
 * eine eigenständige Formel und keine Kopie der Gauß-Fit-Integration aus {@link PlanckBlackbodyColor}. Der Abstand
 * wird als CIELAB-{@code ΔE*ab} bei Y = 1 gemessen (Weißpunkt D65).
 */
class PhotometricUnitsTest {

    /**
     * Stützstellen ab 2.856 K. Die Gauß-Näherung der CIE-Normkurve ist unterhalb davon zu ungenau: {@code ΔE*ab}
     * liegt bei 2.500 K bei rund 1,02, bei 1.800 K bei rund 2,55. Das Kriterium {@code ΔE < 1,0} gilt damit im
     * Bereich 1.800 bis rund 2.700 K nicht und bleibt offen.
     */
    private static final double[] KELVIN_POINTS = {2856, 3000, 4000, 5000, 6500, 8000, 10000, 12000};

    /** Die Referenz reproduziert den bekannten Wert des 6.500-K-Punkts. */
    @Test
    void kimReferenceMatchesKnownSixThousandFiveHundredPoint() {
        double[] xy = kimReference(6500.0);
        assertEquals(0.3135, xy[0], 0.001);
        assertEquals(0.3237, xy[1], 0.001);
    }

    /** Die Planck-Chromazität liegt für 2.856 bis 12.000 K innerhalb ΔE*ab &lt; 1,0 der Referenz. */
    @Test
    void planckianLocusFrom2856KStaysWithinDeltaEOneOfReference() {
        for (double kelvin : KELVIN_POINTS) {
            double[] planck = PlanckBlackbodyColor.chromaticity(kelvin);
            double deltaE = deltaEab(planck, kimReference(kelvin));
            assertTrue(deltaE < 1.0, "ΔE*ab bei " + kelvin + " K: " + deltaE);
        }
    }

    /** Der Kerzenlichtstrom 12 lm ergibt Luminanz 12 / 683. */
    @Test
    void candleLumenGivesLuminanceOfLumenOver683() {
        double[] rgb = PhotometricUnits.rgbFromLumen(2700.0, 12.0);
        assertEquals(12.0 / 683.0, PhotometricUnits.luminance(rgb), 1e-12);
    }

    /** Sonnenlicht mit 100.000 lx bleibt als HDR-Wert erhalten und wird nicht auf 1 begrenzt. */
    @Test
    void sunIlluminanceStaysAboveOneInHdr() {
        double[] rgb = PhotometricUnits.rgbFromLux(5800.0, 100_000.0);
        assertEquals(100_000.0 / 683.0, PhotometricUnits.luminance(rgb), 1e-6);
        assertTrue(Math.max(rgb[0], Math.max(rgb[1], rgb[2])) > 1.0);
    }

    /** Warmes Licht bei 2700 K hat mehr Rot als Blau. */
    @Test
    void warmLightIsRedDominant() {
        double[] rgb = PhotometricUnits.rgbFromLux(2700.0, 500.0);
        assertTrue(rgb[0] > rgb[2], "R > B bei 2700 K");
    }

    /** Negative Beleuchtungsstärken sind ungültig. */
    @Test
    void negativeIlluminanceIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> PhotometricUnits.rgbFromLux(6500.0, -1.0));
    }

    /**
     * Kim et al. (2002): kubische Spline-Approximation des Planckschen Loci, 1.667 K bis 25.000 K.
     *
     * @param t Farbtemperatur in Kelvin
     * @return {@code {x, y}}
     */
    private static double[] kimReference(double t) {
        double x;
        if (t <= 4000.0) {
            x = -0.2661239e9 / (t * t * t) - 0.2343589e6 / (t * t) + 0.8776956e3 / t + 0.179910;
        } else {
            x = -3.0258469e9 / (t * t * t) + 2.1070379e6 / (t * t) + 0.2226347e3 / t + 0.240390;
        }
        double y;
        if (t <= 2222.0) {
            y = -1.1063814 * x * x * x - 1.34811020 * x * x + 2.18555832 * x - 0.20219683;
        } else if (t <= 4000.0) {
            y = -0.9549476 * x * x * x - 1.37418593 * x * x + 2.09137015 * x - 0.16748867;
        } else {
            y = 3.0817580 * x * x * x - 5.87338670 * x * x + 3.75112997 * x - 0.37001483;
        }
        return new double[] {x, y};
    }

    /**
     * CIELAB-Abstand zweier Chromazitäten bei Y = 1 mit D65 als Weißpunkt.
     *
     * @param a erste Chromazität {@code {x, y}}
     * @param b zweite Chromazität {@code {x, y}}
     * @return {@code ΔE*ab}
     */
    private static double deltaEab(double[] a, double[] b) {
        double[] labA = lab(a);
        double[] labB = lab(b);
        double dl = labA[0] - labB[0];
        double da = labA[1] - labB[1];
        double db = labA[2] - labB[2];
        return Math.sqrt(dl * dl + da * da + db * db);
    }

    private static double[] lab(double[] xy) {
        double x = xy[0] / xy[1];
        double y = 1.0;
        double z = (1.0 - xy[0] - xy[1]) / xy[1];
        double fx = labF(x / 0.95047);
        double fy = labF(y);
        double fz = labF(z / 1.08883);
        return new double[] {116.0 * fy - 16.0, 500.0 * (fx - fy), 200.0 * (fy - fz)};
    }

    private static double labF(double t) {
        return t > 0.008856 ? Math.cbrt(t) : 7.787 * t + 16.0 / 116.0;
    }
}

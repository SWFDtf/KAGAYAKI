package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link SphericalHarmonicsL2} gegen analytische Irradianzwerte (#1809). */
class SphericalHarmonicsL2Test {

    private static final int SAMPLES = 4096;

    @Test
    void constantSkyGivesIrradianceOfPiTimesRadianceForEveryNormal() {
        SphericalHarmonicsL2 sh = SphericalHarmonicsL2.project((x, y, z, rgb) -> {
            rgb[0] = 0.5;
            rgb[1] = 0.25;
            rgb[2] = 0.1;
        }, SAMPLES);

        double[][] normals = {{0, 1, 0}, {1, 0, 0}, {0, 0, -1}, {0.3, -0.7, 0.2}};
        for (double[] n : normals) {
            double[] e = sh.irradiance(n[0], n[1], n[2]);
            assertEquals(Math.PI * 0.5, e[0], 1e-2 * Math.PI * 0.5, "Rot für Normale " + n[1]);
            assertEquals(Math.PI * 0.25, e[1], 1e-2 * Math.PI * 0.25, "Grün für Normale " + n[1]);
            assertEquals(Math.PI * 0.1, e[2], 1e-2 * Math.PI * 0.1, "Blau für Normale " + n[1]);
        }
    }

    @Test
    void upperHemisphereSkyMatchesAnalyticIrradianceAtUpAndVanishesBelow() {
        SphericalHarmonicsL2 sh = SphericalHarmonicsL2.project((x, y, z, rgb) -> {
            double v = Math.max(0, y);
            rgb[0] = v;
            rgb[1] = v;
            rgb[2] = v;
        }, SAMPLES);

        double up = sh.irradiance(0, 1, 0)[0];
        double down = sh.irradiance(0, -1, 0)[0];

        // Analytisch: Integral von max(0, y) * max(0, n·ω) über die Kugel, für n = (0, 1, 0) gleich 2π/3.
        assertEquals(2 * Math.PI / 3, up, 0.05 * 2 * Math.PI / 3, "Oben-Irradianz");
        assertTrue(down < 0.05, "Unten-Irradianz muss nahe 0 liegen: " + down);
    }

    @Test
    void skyColourChangeUpdatesIrradianceLinearly() {
        SphericalHarmonicsL2 dim = SphericalHarmonicsL2.project((x, y, z, rgb) -> {
            rgb[0] = 0.2;
            rgb[1] = 0.2;
            rgb[2] = 0.2;
        }, SAMPLES);
        SphericalHarmonicsL2 bright = SphericalHarmonicsL2.project((x, y, z, rgb) -> {
            rgb[0] = 0.4;
            rgb[1] = 0.4;
            rgb[2] = 0.4;
        }, SAMPLES);

        double a = dim.irradiance(0, 1, 0)[1];
        double b = bright.irradiance(0, 1, 0)[1];

        assertEquals(2 * a, b, 1e-9 * Math.max(1, b));
    }

    @Test
    void rejectsZeroNormalAndNonPositiveSampleCount() {
        SphericalHarmonicsL2 sh = SphericalHarmonicsL2.project((x, y, z, rgb) -> rgb[0] = 1, 16);

        assertThrows(IllegalArgumentException.class, () -> sh.irradiance(0, 0, 0));
        assertThrows(IllegalArgumentException.class,
                () -> SphericalHarmonicsL2.project((x, y, z, rgb) -> rgb[0] = 1, 0));
    }
}

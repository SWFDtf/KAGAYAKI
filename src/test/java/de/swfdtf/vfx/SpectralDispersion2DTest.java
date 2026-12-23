package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1607}. */
class SpectralDispersion2DTest {

    @Test
    void whiteLightFansOutFromRedToVioletWithStrictlyIncreasingDeviation() {
        double[] deviation = SpectralDispersion2D.deviations(Math.toRadians(30), Math.toRadians(50));
        assertEquals(SpectralDispersion2D.BANDS, deviation.length, "sieben diskrete Bänder");
        for (int band = 1; band < deviation.length; band++) {
            assertTrue(deviation[band] > deviation[band - 1],
                    "Ablenkung muss von Rot nach Violett streng wachsen, Band " + band);
        }
        double[] wavelengths = SpectralDispersion2D.wavelengthsNm();
        assertEquals(700.0, wavelengths[0], 0.0, "erstes Band ist Rot");
        assertEquals(400.0, wavelengths[wavelengths.length - 1], 0.0, "letztes Band ist Violett");
    }

    @Test
    void refractiveIndexFollowsCauchyAndIncreasesTowardShortWavelengths() {
        double red = SpectralDispersion2D.refractiveIndex(700.0);
        double violet = SpectralDispersion2D.refractiveIndex(400.0);
        assertEquals(1.5046 + 4200.0 / (700.0 * 700.0), red, 1e-12);
        assertTrue(violet > red, "kürzere Wellen werden stärker gebrochen");
    }

    @Test
    void totalInternalReflectionAndInvalidAnglesAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> SpectralDispersion2D.deviations(0, Math.toRadians(80)));
        assertThrows(IllegalArgumentException.class,
                () -> SpectralDispersion2D.deviations(Math.toRadians(30), 0));
        assertThrows(IllegalArgumentException.class, () -> SpectralDispersion2D.refractiveIndex(0));
    }
}

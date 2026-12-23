package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1679}: isotroper Grenzfall und Streckrichtung. */
class AnisotropicSpecularTest {

    @Test
    void zeroMatchesIsotropicGgxAndPositiveStretchesAcrossTheTangent() {
        double r = 0.4;
        double a2 = Math.pow(r, 4);
        double nh = Math.sqrt(1 - 0.09 - 0.04);
        double dd = nh * nh * (a2 - 1) + 1;
        assertEquals(a2 / (Math.PI * dd * dd), AnisotropicSpecular.distribution(0.3, 0.2, nh, r, 0), 1e-9);
        double s = Math.sqrt(1 - 0.09);
        assertTrue(AnisotropicSpecular.distribution(0, 0.3, s, r, 0.7)
                > AnisotropicSpecular.distribution(0.3, 0, s, r, 0.7));
    }
}

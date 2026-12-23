package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1698}: die rotierte SH-Probe stimmt auf {@code 1e-5} mit der direkt aus der rotierten Umgebung
 * projizierten SH überein. Die Umgebung ist eine analytische Funktion (nicht bandbegrenzt) an Stelle einer
 * Cubemap-Textur; die Projektion ist hochauflösend quadriert.
 */
class SphericalHarmonicsL2Test {

    private static double env(Vec3 d) {
        return StrictMath.exp(0.8 * d.x()) + 0.3 * d.y() * d.y() - 0.5 * d.z() + 0.2 * StrictMath.sin(3.0 * d.x());
    }

    @Test
    void rotationMatchesDirectProjectionOfRotatedEnvironment() {
        Quat q = Quat.fromAxisAngle(new Vec3(1.0, 1.0, 0.0).normalize(), 0.9);
        double[] rotated = SphericalHarmonicsL2.rotate(SphericalHarmonicsL2.project(SphericalHarmonicsL2Test::env), q);
        double[] direct = SphericalHarmonicsL2.project(d -> env(q.inverseRotate(d)));
        double worst = 0.0;
        for (int k = 0; k < SphericalHarmonicsL2.COEFFICIENTS; k++) {
            worst = Math.max(worst, Math.abs(rotated[k] - direct[k]));
        }
        assertTrue(worst < 1e-5, "max Abweichung " + worst);
    }

    @Test
    void constantEnvironmentIsInvariantUnderRotation() {
        Quat q = Quat.fromAxisAngle(new Vec3(0.2, -0.5, 0.8).normalize(), 2.1);
        double[] c = SphericalHarmonicsL2.project(d -> 1.0);
        double[] r = SphericalHarmonicsL2.rotate(c, q);
        assertEquals(0.28209479177387814 * 4.0 * Math.PI, c[0], 1e-9);
        for (int k = 0; k < SphericalHarmonicsL2.COEFFICIENTS; k++) {
            assertEquals(c[k], r[k], 1e-9, "Koeffizient " + k);
        }
    }
}

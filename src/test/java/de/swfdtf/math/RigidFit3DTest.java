package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1746}: bekannte Rotation und Translation werden mit verrauschten Punkten auf {@code < 1e-4}
 * gefunden.
 */
class RigidFit3DTest {

    private static final int POINTS = 5000;
    private static final double NOISE_SIGMA = 1e-3;

    @Test
    void recoversKnownRotationAndTranslationFromNoisyPoints() {
        Random rnd = new Random(7L);
        Quat truth = Quat.fromAxisAngle(new Vec3(1.0, 2.0, 3.0).normalize(), 1.1);
        Vec3 truthTranslation = new Vec3(0.3, -2.0, 5.0);
        Vec3[] source = new Vec3[POINTS];
        Vec3[] target = new Vec3[POINTS];
        for (int i = 0; i < POINTS; i++) {
            source[i] = new Vec3(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian());
            Vec3 noise = new Vec3(rnd.nextGaussian(), rnd.nextGaussian(), rnd.nextGaussian()).scale(NOISE_SIGMA);
            target[i] = truth.rotate(source[i]).add(truthTranslation).add(noise);
        }
        RigidFit3D.Result fit = RigidFit3D.fit(source, target);
        double angleError = angleBetween(fit.rotation(), truth);
        double translationError = fit.translation().sub(truthTranslation).length();
        assertTrue(angleError < 1e-4, "Rotationsfehler " + angleError);
        assertTrue(translationError < 1e-4, "Translationsfehler " + translationError);
    }

    @Test
    void exactCorrespondenceIsRecoveredToMachinePrecision() {
        Quat truth = Quat.fromAxisAngle(new Vec3(0.0, 1.0, 0.0), 0.7);
        Vec3 t = new Vec3(1.0, 2.0, -3.0);
        Vec3[] source = {
            new Vec3(1, 0, 0), new Vec3(0, 2, 0), new Vec3(0, 0, 3), new Vec3(1, 1, 1), new Vec3(-2, 0.5, 0.25),
        };
        Vec3[] target = new Vec3[source.length];
        for (int i = 0; i < source.length; i++) {
            target[i] = truth.rotate(source[i]).add(t);
        }
        RigidFit3D.Result fit = RigidFit3D.fit(source, target);
        assertTrue(angleBetween(fit.rotation(), truth) < 1e-10);
        assertEquals(0.0, fit.translation().sub(t).length(), 1e-10);
    }

    private static double angleBetween(Quat a, Quat b) {
        Quat d = a.mul(b.conjugate());
        double vec = Math.sqrt(d.x() * d.x() + d.y() * d.y() + d.z() * d.z());
        return 2.0 * Math.atan2(vec, Math.abs(d.w()));
    }
}

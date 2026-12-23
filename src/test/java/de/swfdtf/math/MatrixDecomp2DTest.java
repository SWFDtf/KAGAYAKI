package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #1153}: {@code U · Σ · Vᵀ} reproduziert die Eingabe mit Frobenius-Fehler unter 1e-6. */
class MatrixDecomp2DTest {

    @Test
    void svdReconstructsInputAndFactorsAreOrthogonal() {
        Random rnd = new Random(5);
        for (int k = 0; k < 500; k++) {
            double[] m = {rnd.nextGaussian() * 3, rnd.nextGaussian() * 3, rnd.nextGaussian() * 3,
                rnd.nextGaussian() * 3};
            MatrixDecomp2D.Svd svd = MatrixDecomp2D.svd(m[0], m[1], m[2], m[3]);
            double[] u = svd.u();
            double[] v = svd.v();
            double[] us = {u[0] * svd.s1(), u[1] * svd.s2(), u[2] * svd.s1(), u[3] * svd.s2()};
            double[] rec = {
                us[0] * v[0] + us[1] * v[1], us[0] * v[2] + us[1] * v[3],
                us[2] * v[0] + us[3] * v[1], us[2] * v[2] + us[3] * v[3]
            };
            double err = 0.0;
            for (int i = 0; i < 4; i++) {
                err += (rec[i] - m[i]) * (rec[i] - m[i]);
            }
            assertTrue(Math.sqrt(err) < 1e-6, "frobenius " + Math.sqrt(err));
            assertOrthogonal(u);
            assertOrthogonal(v);
            assertTrue(svd.s1() >= svd.s2() && svd.s2() >= 0.0);
        }
    }

    @Test
    void polarDecompositionGivesRotationAndSymmetricPositiveStretch() {
        Random rnd = new Random(6);
        for (int k = 0; k < 500; k++) {
            double a = rnd.nextGaussian();
            double b = rnd.nextGaussian();
            double c = rnd.nextGaussian();
            double d = rnd.nextGaussian();
            MatrixDecomp2D.Polar p = MatrixDecomp2D.polar(a, b, c, d);
            assertOrthogonal(p.r());
            double[] s = p.s();
            assertEquals(s[1], s[2], 1e-9);
            assertTrue(s[0] + s[3] >= -1e-12 && s[0] * s[3] - s[1] * s[1] >= -1e-9);
            double[] r = p.r();
            double m00 = r[0] * s[0] + r[1] * s[2];
            double m01 = r[0] * s[1] + r[1] * s[3];
            double m10 = r[2] * s[0] + r[3] * s[2];
            double m11 = r[2] * s[1] + r[3] * s[3];
            assertEquals(a, m00, 1e-9);
            assertEquals(b, m01, 1e-9);
            assertEquals(c, m10, 1e-9);
            assertEquals(d, m11, 1e-9);
        }
    }

    private static void assertOrthogonal(double[] q) {
        double c00 = q[0] * q[0] + q[2] * q[2];
        double c11 = q[1] * q[1] + q[3] * q[3];
        double c01 = q[0] * q[1] + q[2] * q[3];
        assertEquals(1.0, c00, 1e-9);
        assertEquals(1.0, c11, 1e-9);
        assertEquals(0.0, c01, 1e-9);
    }
}

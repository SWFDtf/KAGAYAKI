package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link CageDeformer2D} (Ziel {@code #1557}, Mittelwert-Gewichte statt harmonischer Gewichte). */
class CageDeformer2DTest {

    @Test
    void weightsSumToOneAndAreNonNegativeOnConvexCages() {
        Random rnd = new Random(1557L);
        for (int trial = 0; trial < 500; trial++) {
            double[] cage = randomConvexCage(rnd);
            int n = cage.length / 2;
            for (int k = 0; k < 20; k++) {
                // Punkt als zufällige Konvexkombination der Käfigecken: liegt im Inneren des Käfigs.
                double[] w = new double[n];
                double sum = 0;
                for (int i = 0; i < n; i++) {
                    w[i] = rnd.nextDouble() + 1e-3;
                    sum += w[i];
                }
                double px = 0;
                double py = 0;
                for (int i = 0; i < n; i++) {
                    px += w[i] / sum * cage[2 * i];
                    py += w[i] / sum * cage[2 * i + 1];
                }
                double[] weights = CageDeformer2D.weights(cage, px, py);
                double total = 0;
                for (double v : weights) {
                    total += v;
                    assertTrue(v >= -1e-9, "negatives Gewicht " + v);
                }
                assertEquals(1.0, total, 1e-5);
            }
        }
    }

    @Test
    void identityCageReturnsPointAndTranslatedCageTranslatesPoint() {
        double[] cage = {0, 0, 4, 0, 4, 3, 0, 3};
        double[] moved = {10, 5, 14, 5, 14, 8, 10, 8};
        double[] same = CageDeformer2D.deform(cage, cage, 1.25, 2.0);
        assertEquals(1.25, same[0], 1e-9);
        assertEquals(2.0, same[1], 1e-9);
        double[] shifted = CageDeformer2D.deform(cage, moved, 1.25, 2.0);
        assertEquals(11.25, shifted[0], 1e-9);
        assertEquals(7.0, shifted[1], 1e-9);
    }

    private static double[] randomConvexCage(Random rnd) {
        int n = 3 + rnd.nextInt(5);
        double[] flat = new double[2 * n];
        for (int i = 0; i < n; i++) {
            double a = rnd.nextDouble() * 2 * Math.PI;
            double r = 1 + rnd.nextDouble() * 3;
            flat[2 * i] = r * Math.cos(a);
            flat[2 * i + 1] = r * Math.sin(a);
        }
        int[] hull = ConvexHull2D.hull(flat);
        double[] out = new double[2 * hull.length];
        for (int i = 0; i < hull.length; i++) {
            out[2 * i] = flat[2 * hull[i]];
            out[2 * i + 1] = flat[2 * hull[i] + 1];
        }
        return out;
    }
}

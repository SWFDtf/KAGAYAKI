package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1154}: Partition der Eins und lineare Reproduktion für jeden Innenpunkt eines nicht-konvexen
 * Käfigs.
 */
class MeanValueCoordinates2DTest {

    /** Nicht-konvexer Käfig in Form eines Pfeils (L-Ausbuchtung). */
    private static final double[] CAGE = {0, 0, 4, 0, 4, 2, 6, 2, 4, 4, 0, 4, 1, 2};

    @Test
    void weightsSumToOneAndReproduceEveryInteriorPoint() {
        double[] w = new double[CAGE.length / 2];
        int interior = 0;
        for (double x = 0.05; x < 6.0; x += 0.1) {
            for (double y = 0.05; y < 4.0; y += 0.1) {
                if (!inside(x, y)) {
                    continue;
                }
                interior++;
                MeanValueCoordinates2D.weights(CAGE, x, y, w);
                double sum = 0.0;
                double rx = 0.0;
                double ry = 0.0;
                for (int i = 0; i < w.length; i++) {
                    sum += w[i];
                    rx += w[i] * CAGE[2 * i];
                    ry += w[i] * CAGE[2 * i + 1];
                }
                assertEquals(1.0, sum, 1e-12, "partition at " + x + "," + y);
                assertEquals(x, rx, 1e-9, "x reproduction at " + x + "," + y);
                assertEquals(y, ry, 1e-9, "y reproduction at " + x + "," + y);
            }
        }
        assertTrue(interior > 300, "interior samples " + interior);
    }

    private static boolean inside(double px, double py) {
        boolean in = false;
        int n = CAGE.length / 2;
        for (int i = 0, j = n - 1; i < n; j = i++) {
            double xi = CAGE[2 * i];
            double yi = CAGE[2 * i + 1];
            double xj = CAGE[2 * j];
            double yj = CAGE[2 * j + 1];
            if ((yi > py) != (yj > py) && px < (xj - xi) * (py - yi) / (yj - yi) + xi) {
                in = !in;
            }
        }
        return in;
    }
}

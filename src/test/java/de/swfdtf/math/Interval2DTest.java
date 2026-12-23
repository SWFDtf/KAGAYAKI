package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #1218}: disjunkte Intervallhüllen beweisen keinen Schnittpunkt für alle t im Intervall. */
class Interval2DTest {

    @Test
    void enclosureIsSoundAndDisjointBoxesProveNoIntersection() {
        Random rnd = new Random(44);
        int disjointProofs = 0;
        for (int trial = 0; trial < 300; trial++) {
            double[] c = new double[8];
            for (int i = 0; i < 8; i++) {
                c[i] = rnd.nextDouble() * 100.0;
            }
            double t0 = rnd.nextDouble() * 0.8;
            double t1 = t0 + rnd.nextDouble() * (1.0 - t0);
            Interval2D.Box hull = Interval2D.cubicHull(c, t0, t1);
            double tx = rnd.nextDouble() * 100.0;
            double ty = rnd.nextDouble() * 100.0;
            Interval2D.Box target = new Interval2D.Box(
                    new Interval2D.Interval(tx, tx + 5.0), new Interval2D.Interval(ty, ty + 5.0));
            boolean intersects = false;
            for (int s = 0; s <= 200; s++) {
                double t = t0 + (t1 - t0) * s / 200.0;
                double[] p = bezier(c, t);
                assertTrue(p[0] >= hull.x().lo() - 1e-9 && p[0] <= hull.x().hi() + 1e-9, "x soundness");
                assertTrue(p[1] >= hull.y().lo() - 1e-9 && p[1] <= hull.y().hi() + 1e-9, "y soundness");
                if (p[0] >= tx && p[0] <= tx + 5.0 && p[1] >= ty && p[1] <= ty + 5.0) {
                    intersects = true;
                }
            }
            if (!hull.overlaps(target)) {
                disjointProofs++;
                assertFalse(intersects, "disjoint hull but sampled intersection");
            }
        }
        assertTrue(disjointProofs > 0, "no disjoint case exercised");
    }

    private static double[] bezier(double[] c, double t) {
        double u = 1.0 - t;
        double b0 = u * u * u;
        double b1 = 3 * u * u * t;
        double b2 = 3 * u * t * t;
        double b3 = t * t * t;
        return new double[] {
            b0 * c[0] + b1 * c[2] + b2 * c[4] + b3 * c[6],
            b0 * c[1] + b1 * c[3] + b2 * c[5] + b3 * c[7]
        };
    }
}

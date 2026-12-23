package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #1101}: Projektion auf kreisapproximierende kubische Splines mit Abstandsfehler unter 1e-4. */
class SplineCurvature2DTest {

    private static final double K = 0.5522847498307936;

    private static SplineCurvature2D quarterCircle() {
        return new SplineCurvature2D(new double[] {1, 0, 1, K, K, 1, 0, 1});
    }

    @Test
    void projectionDistanceMatchesDenseSamplingWithinTolerance() {
        SplineCurvature2D spline = quarterCircle();
        Random rnd = new Random(7);
        for (int k = 0; k < 200; k++) {
            double px = rnd.nextDouble() * 3.0 - 1.5;
            double py = rnd.nextDouble() * 3.0 - 1.5;
            SplineCurvature2D.Projection newton = spline.project(px, py);
            double brute = Double.POSITIVE_INFINITY;
            for (int i = 0; i <= 20_000; i++) {
                double[] p = spline.point(i / 20_000.0);
                brute = Math.min(brute, Math.hypot(p[0] - px, p[1] - py));
            }
            assertTrue(newton.distance() <= brute + 1e-12, "newton worse than brute at " + px + "," + py);
            assertTrue(brute - newton.distance() < 1e-4, "distance error " + (brute - newton.distance()));
        }
    }

    @Test
    void signedCurvatureMatchesTangentAngleDerivativeAndVanishesOnLines() {
        SplineCurvature2D spline = quarterCircle();
        double t = 0.5;
        double h = 1e-5;
        double a1 = tangentAngle(spline, t - h);
        double a2 = tangentAngle(spline, t + h);
        double speed = Math.hypot(tangent(spline, t)[0], tangent(spline, t)[1]);
        double numeric = (a2 - a1) / (2 * h) / speed;
        assertEquals(numeric, spline.curvature(t), 1e-4);
        assertTrue(spline.curvature(0.0) > 0.0);
        SplineCurvature2D line = new SplineCurvature2D(new double[] {0, 0, 1, 0, 2, 0, 3, 0});
        assertEquals(0.0, line.curvature(0.4), 1e-12);
    }

    private static double[] tangent(SplineCurvature2D s, double t) {
        double h = 1e-5;
        double[] p = s.point(Math.min(1.0, t + h));
        double[] q = s.point(Math.max(0.0, t - h));
        double d = Math.min(1.0, t + h) - Math.max(0.0, t - h);
        return new double[] {(p[0] - q[0]) / d, (p[1] - q[1]) / d};
    }

    private static double tangentAngle(SplineCurvature2D s, double t) {
        double[] d = tangent(s, t);
        return Math.atan2(d[1], d[0]);
    }

    @Test
    void projectionOfPointOnCurveHasZeroDistance() {
        SplineCurvature2D spline = quarterCircle();
        double[] p = spline.point(0.3);
        SplineCurvature2D.Projection pr = spline.project(p[0], p[1]);
        assertEquals(0.0, pr.distance(), 1e-9);
        assertEquals(0.3, pr.t(), 1e-6);
    }
}

package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #1156}: Hülle in O(n log n) und umschließender Kreis mit höchstens drei Randpunkten. */
class ConvexHull2DTest {

    @Test
    void hullIsConvexCounterClockwiseAndContainsAllPoints() {
        Random rnd = new Random(21);
        int n = 300;
        double[] xy = new double[2 * n];
        for (int i = 0; i < xy.length; i++) {
            xy[i] = rnd.nextGaussian() * 50;
        }
        int[] hull = ConvexHull2D.hull(xy);
        assertTrue(hull.length >= 3);
        for (int i = 0; i < hull.length; i++) {
            int a = hull[i];
            int b = hull[(i + 1) % hull.length];
            int c = hull[(i + 2) % hull.length];
            assertTrue(cross(xy, a, b, c) > 0.0, "hull must turn left");
        }
        for (int p = 0; p < n; p++) {
            for (int i = 0; i < hull.length; i++) {
                int a = hull[i];
                int b = hull[(i + 1) % hull.length];
                assertTrue(cross(xy, a, b, p) >= -1e-9, "point " + p + " outside edge " + a + "-" + b);
            }
        }
    }

    @Test
    void enclosingCircleContainsAllPointsWithAtMostThreeBoundaryPoints() {
        Random rnd = new Random(33);
        for (int trial = 0; trial < 50; trial++) {
            int n = 200;
            double[] xy = new double[2 * n];
            for (int i = 0; i < xy.length; i++) {
                xy[i] = rnd.nextDouble() * 100.0;
            }
            MinEnclosingCircle2D.Circle c = MinEnclosingCircle2D.of(xy, trial);
            int boundary = 0;
            for (int i = 0; i < n; i++) {
                double d = Math.hypot(xy[2 * i] - c.cx(), xy[2 * i + 1] - c.cy());
                assertTrue(d <= c.r() + 1e-9, "point outside circle");
                if (Math.abs(d - c.r()) < 1e-7) {
                    boundary++;
                }
            }
            assertTrue(boundary >= 2 && boundary <= 3, "boundary points " + boundary);
        }
        double[] square = {0, 0, 2, 0, 2, 2, 0, 2};
        MinEnclosingCircle2D.Circle sq = MinEnclosingCircle2D.of(square, 1L);
        assertEquals(Math.sqrt(2.0), sq.r(), 1e-9);
        assertEquals(1.0, sq.cx(), 1e-9);
    }

    private static double cross(double[] xy, int o, int a, int b) {
        return (xy[2 * a] - xy[2 * o]) * (xy[2 * b + 1] - xy[2 * o + 1])
                - (xy[2 * a + 1] - xy[2 * o + 1]) * (xy[2 * b] - xy[2 * o]);
    }
}

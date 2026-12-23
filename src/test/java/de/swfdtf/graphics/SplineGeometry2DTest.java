package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests der Kurvengeometrie ({@code #1132}–{@code #1134}). */
class SplineGeometry2DTest {

    @Test
    void sevenPointNurbsCircleMatchesRadius() {
        NurbsCurve2D circle = NurbsCurve2D.circle(3.0, -2.0, 100.0);
        for (int i = 0; i <= 3600; i++) {
            double[] p = circle.point(i / 3600.0);
            assertEquals(100.0, Math.hypot(p[0] - 3.0, p[1] + 2.0), 1.0e-5);
        }
        double[] e = NurbsCurve2D.ellipse(0, 0, 4, 2).point(0.37);
        assertEquals(1.0, e[0] * e[0] / 16 + e[1] * e[1] / 4, 1.0e-12);
        double[] m = NurbsCurve2D.parabola(new double[] {-1, 1, 0, -1, 1, 1}).point(0.75);
        assertEquals(m[0] * m[0], m[1], 1.0e-12);
    }

    @Test
    void clothoidCurvatureHasNoJumpAtAnyJoint() {
        ClothoidTransition2D c = new ClothoidTransition2D(50, 40, 80, 60, 50);
        for (int joint = 0; joint < 4; joint++) {
            assertEquals(0.0, c.jumpAt(joint));
        }
        assertEquals(0.0, c.curvature(0.0));
        assertEquals(1.0 / 80, c.curvature(120.0));
        assertEquals(0.0, c.curvature(c.length()));
        assertEquals((40.0 + 60.0) / 80.0, c.heading(c.length()), 1.0e-12);
        double[] previous = c.point(0.0);
        for (int i = 1; i <= 480; i++) {
            double[] next = c.point(c.length() * i / 480);
            assertEquals(c.length() / 480, Math.hypot(next[0] - previous[0], next[1] - previous[1]), 1.0e-3);
            previous = next;
        }
    }

    @Test
    void innerAndOuterLaneKeepConstantNormalDistance() {
        double[] loop = new double[2 * 180];
        for (int i = 0; i < 180; i++) {
            double a = 2.0 * Math.PI * i / 180;
            loop[2 * i] = 100 * Math.cos(a);
            loop[2 * i + 1] = 60 * Math.sin(a);
        }
        // d = 50 liegt über dem kleinsten Krümmungsradius (36): innen entstehen ohne Bereinigung Schleifen.
        for (double d : new double[] {10, -10, 50, -50}) {
            assertLaneDistance(loop, d, true);
        }
    }

    @Test
    void sharpCornersAreCleanedOnBothSides() {
        double[] zigzag = {0, 0, 100, 0, 110, 5, 100, 10, 0, 60, 120, 90};
        assertLaneDistance(zigzag, 8, false);
        assertLaneDistance(zigzag, -8, false);
        double[] square = {0, 0, 0, 100, 100, 100, 100, 0, 0, 0};
        List<List<double[]>> inner = OffsetSpline2D.offset(square, 10, true);
        assertEquals(1, inner.size());
        for (double[] p : inner.get(0)) {
            assertTrue(p[0] > 9.999 && p[0] < 90.001 && p[1] > 9.999 && p[1] < 90.001);
        }
    }

    private static void assertLaneDistance(double[] center, double d, boolean closed) {
        List<double[]> line = new java.util.ArrayList<>();
        for (int i = 0; i < center.length; i += 2) {
            line.add(new double[] {center[i], center[i + 1]});
        }
        if (closed) {
            line.add(line.get(0));
        }
        List<List<double[]>> lanes = OffsetSpline2D.offset(center, d, closed);
        assertTrue(!lanes.isEmpty());
        for (List<double[]> lane : lanes) {
            if (closed) {
                double[] first = lane.get(0);
                double[] last = lane.get(lane.size() - 1);
                assertEquals(0.0, Math.hypot(first[0] - last[0], first[1] - last[1]), 1.0e-6, "offen bei d=" + d);
            }
            for (int i = 0; i + 1 < lane.size(); i++) {
                double[] a = lane.get(i);
                double[] b = lane.get(i + 1);
                double[] mid = {(a[0] + b[0]) / 2, (a[1] + b[1]) / 2};
                assertEquals(Math.abs(d), OffsetSpline2D.distance(a, line), Math.abs(d) * 2.0e-4, "d=" + d);
                assertEquals(Math.abs(d), OffsetSpline2D.distance(mid, line), Math.abs(d) * 2.0e-4, "d=" + d);
            }
        }
    }
}

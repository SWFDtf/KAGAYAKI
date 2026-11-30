package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link CentripetalSpline2D} ({@code #1041}).
 */
class CentripetalSpline2DTest {

    /** Zwei nahe beieinander liegende Stützpunkte (Abstand ≈ 0,054) zwischen weit entfernten Nachbarn. */
    private static final double[] CLOSE_POINTS = {0, 0, 4, 3, 4.05, 3.02, 8, 0};

    private static final int SAMPLES_PER_SEGMENT = 2000;

    @Test
    void twoClosePointsGiveZeroSelfIntersectionsAndC1Continuity() {
        CentripetalSpline2D spline = CentripetalSpline2D.catmullRom(CLOSE_POINTS);

        assertEquals(0, selfIntersections(spline), "zentripetaler Spline darf sich nicht selbst schneiden");
        assertTrue(minSpeed(spline) > 1e-3, "keine Spitze (Geschwindigkeit nie null)");

        double[] left = new double[2];
        double[] right = new double[2];
        for (int i = 1; i < spline.pointCount() - 1; i++) {
            double k = spline.knot(i);
            spline.point(Math.nextDown(k), left);
            spline.point(k, right);
            assertArrayEquals(left, right, 1e-12, "C0 am Knoten " + i);
            spline.derivative(Math.nextDown(k), left);
            spline.derivative(k, right);
            double scale = Math.max(1.0, Math.hypot(right[0], right[1]));
            assertEquals(left[0], right[0], 1e-9 * scale, "C1 (x) am Knoten " + i);
            assertEquals(left[1], right[1], 1e-9 * scale, "C1 (y) am Knoten " + i);
        }
    }

    @Test
    void uniformParametrisationOfTheSamePointsDoesSelfIntersect() {
        // Gegenprobe: dieselben Punkte uniform (alpha = 0) bilden eine Schleife — der Test ist trennscharf.
        assertTrue(selfIntersections(CentripetalSpline2D.catmullRom(CLOSE_POINTS, 0.0)) > 0);
    }

    @Test
    void interpolatesControlPointsAndDerivativeMatchesFiniteDifferences() {
        double[] pts = {0, 0, 1, 4, 1.1, 4, 2, 0, 6, 1};
        CentripetalSpline2D spline = CentripetalSpline2D.catmullRom(pts);
        double[] p = new double[2];
        for (int i = 0; i < spline.pointCount(); i++) {
            spline.point(spline.knot(i), p);
            assertEquals(pts[2 * i], p[0], 1e-12);
            assertEquals(pts[2 * i + 1], p[1], 1e-12);
        }
        double[] d = new double[2];
        double[] a = new double[2];
        double[] b = new double[2];
        double h = 1e-6;
        for (int k = 1; k < 200; k++) {
            double u = spline.domainEnd() * k / 200.0;
            spline.derivative(u, d);
            spline.point(u - h, a);
            spline.point(u + h, b);
            assertEquals((b[0] - a[0]) / (2 * h), d[0], 1e-5 * Math.max(1, Math.abs(d[0])));
            assertEquals((b[1] - a[1]) / (2 * h), d[1], 1e-5 * Math.max(1, Math.abs(d[1])));
            assertEquals(Math.hypot(d[0], d[1]), spline.speed(u), 1e-12);
        }
        assertEquals(0, selfIntersections(spline));
    }

    @Test
    void hermiteSplineUsesExplicitTangentsAndSegmentEvaluator() {
        double[] pts = {0, 0, 2, 1};
        double[] tans = {1, 0, 0, 3};
        CentripetalSpline2D spline = CentripetalSpline2D.hermite(pts, tans);
        double[] d = spline.derivative(0.0, new double[2]);
        assertArrayEquals(new double[] {1, 0}, d, 1e-12);
        spline.derivative(1.0, d);
        assertArrayEquals(new double[] {0, 3}, d, 1e-12);
        double[] seg = CentripetalSpline2D.hermite(0, 0, 1, 0, 2, 1, 0, 3, 0.3, new double[2]);
        assertArrayEquals(seg, spline.point(0.3, new double[2]), 1e-12);
    }

    @Test
    void rejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> CentripetalSpline2D.catmullRom(new double[] {0, 0}));
        assertThrows(IllegalArgumentException.class, () -> CentripetalSpline2D.catmullRom(new double[] {1, 1, 1, 1}));
        assertThrows(IllegalArgumentException.class, () -> CentripetalSpline2D.catmullRom(CLOSE_POINTS, 2.0));
        assertThrows(IllegalArgumentException.class,
                () -> CentripetalSpline2D.hermite(new double[] {0, 0, 1, 1}, new double[] {0, 0}));
        CentripetalSpline2D spline = CentripetalSpline2D.catmullRom(CLOSE_POINTS);
        assertEquals(Math.sqrt(Math.hypot(0.05, 0.02)), spline.knot(2) - spline.knot(1), 1e-12,
                "zentripetaler Knotenabstand = sqrt(Sehnenlänge)");
    }

    /** Zählt echte Schnitte nicht benachbarter Sehnen eines dicht abgetasteten Polygonzugs. */
    static int selfIntersections(CentripetalSpline2D spline) {
        int segments = spline.pointCount() - 1;
        int n = segments * SAMPLES_PER_SEGMENT;
        double[] xs = new double[n + 1];
        double[] ys = new double[n + 1];
        double[] p = new double[2];
        int idx = 0;
        for (int s = 0; s < segments; s++) {
            double k0 = spline.knot(s);
            double k1 = spline.knot(s + 1);
            for (int i = 0; i < SAMPLES_PER_SEGMENT; i++) {
                spline.point(k0 + (k1 - k0) * i / SAMPLES_PER_SEGMENT, p);
                xs[idx] = p[0];
                ys[idx++] = p[1];
            }
        }
        spline.point(spline.domainEnd(), p);
        xs[n] = p[0];
        ys[n] = p[1];
        int count = 0;
        for (int i = 0; i < n; i++) {
            for (int j = i + 2; j < n; j++) {
                double d1 = cross(xs[i], ys[i], xs[i + 1], ys[i + 1], xs[j], ys[j]);
                double d2 = cross(xs[i], ys[i], xs[i + 1], ys[i + 1], xs[j + 1], ys[j + 1]);
                if (d1 * d2 >= 0) {
                    continue;
                }
                double d3 = cross(xs[j], ys[j], xs[j + 1], ys[j + 1], xs[i], ys[i]);
                double d4 = cross(xs[j], ys[j], xs[j + 1], ys[j + 1], xs[i + 1], ys[i + 1]);
                if (d3 * d4 < 0) {
                    count++;
                }
            }
        }
        return count;
    }

    private static double minSpeed(CentripetalSpline2D spline) {
        double min = Double.POSITIVE_INFINITY;
        int n = 20_000;
        for (int i = 0; i <= n; i++) {
            min = Math.min(min, spline.speed(spline.domainEnd() * i / n));
        }
        return min;
    }

    private static double cross(double ax, double ay, double bx, double by, double cx, double cy) {
        return (bx - ax) * (cy - ay) - (by - ay) * (cx - ax);
    }
}

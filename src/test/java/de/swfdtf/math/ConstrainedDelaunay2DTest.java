package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link ConstrainedDelaunay2D} (Ziel {@code #1583}). */
class ConstrainedDelaunay2DTest {

    private static final double[] SQUARE = {0, 0, 1, 0, 1, 1, 0, 1};
    private static final double[] L_SHAPE = {0, 0, 2, 0, 2, 1, 1, 1, 1, 2, 0, 2};

    @Test
    void squareRefinesToAtLeastTwentyDegreesAndCoversArea() {
        assertRefined(SQUARE);
    }

    @Test
    void lShapedPolygonRefinesWithinConstraintsAndCoversArea() {
        assertRefined(L_SHAPE);
    }

    @Test
    void smoothWavyOutlineRefinesToAtLeastTwentyDegrees() {
        int n = 16;
        double[] wavy = new double[2 * n];
        for (int i = 0; i < n; i++) {
            double a = 2 * Math.PI * i / n;
            double r = 1 + 0.2 * Math.sin(3 * a);
            wavy[2 * i] = r * Math.cos(a);
            wavy[2 * i + 1] = r * Math.sin(a);
        }
        assertRefined(wavy);
    }

    @Test
    void rejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class,
                () -> ConstrainedDelaunay2D.triangulate(new double[] {0, 0, 1, 1}, 20, 100));
        assertThrows(IllegalArgumentException.class,
                () -> ConstrainedDelaunay2D.triangulate(SQUARE, 40, 100));
    }

    private static void assertRefined(double[] polygon) {
        ConstrainedDelaunay2D.Mesh mesh = ConstrainedDelaunay2D.triangulate(polygon, 20, 50_000);
        int[] tris = mesh.triangles();
        double[] p = mesh.points();
        assertTrue(tris.length > 0, "keine Dreiecke erzeugt");
        double minAngle = Double.POSITIVE_INFINITY;
        double area = 0;
        for (int t = 0; t < tris.length; t += 3) {
            minAngle = Math.min(minAngle, minAngleDeg(p, tris[t], tris[t + 1], tris[t + 2]));
            area += Math.abs(signedArea(p, tris[t], tris[t + 1], tris[t + 2]));
        }
        assertTrue(minAngle >= 20 - 1e-6, "Mindestwinkel " + minAngle + " Grad unterschreitet 20");
        assertTrue(Math.abs(area - polygonArea(polygon)) < 1e-6 * Math.max(1, polygonArea(polygon)),
                "Flächensumme " + area + " ≠ Polygonfläche " + polygonArea(polygon));
    }

    private static double polygonArea(double[] poly) {
        double s = 0;
        int n = poly.length / 2;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            s += poly[2 * i] * poly[2 * j + 1] - poly[2 * j] * poly[2 * i + 1];
        }
        return Math.abs(s) / 2;
    }

    private static double signedArea(double[] p, int a, int b, int c) {
        return 0.5 * ((p[2 * b] - p[2 * a]) * (p[2 * c + 1] - p[2 * a + 1])
                - (p[2 * c] - p[2 * a]) * (p[2 * b + 1] - p[2 * a + 1]));
    }

    private static double minAngleDeg(double[] p, int a, int b, int c) {
        return Math.min(angleAt(p, a, b, c), Math.min(angleAt(p, b, c, a), angleAt(p, c, a, b)));
    }

    private static double angleAt(double[] p, int v, int q, int r) {
        double ux = p[2 * q] - p[2 * v];
        double uy = p[2 * q + 1] - p[2 * v + 1];
        double vx = p[2 * r] - p[2 * v];
        double vy = p[2 * r + 1] - p[2 * v + 1];
        double cos = (ux * vx + uy * vy) / (Math.hypot(ux, uy) * Math.hypot(vx, vy));
        return Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, cos))));
    }
}

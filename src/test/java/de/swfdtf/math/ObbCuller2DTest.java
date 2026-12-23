package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link ObbCuller2D} (Ziel {@code #1555}). */
class ObbCuller2DTest {

    @Test
    void noFalseNegativesAgainstClippingReferenceOverRandomPolygons() {
        Random rnd = new Random(1555L);
        int falseNegatives = 0;
        int culled = 0;
        for (int iter = 0; iter < 10_000; iter++) {
            double[] poly = randomConvexPolygon(rnd);
            int n = poly.length / 2;
            double vx0 = rnd.nextDouble() * 2 - 1;
            double vy0 = rnd.nextDouble() * 2 - 1;
            double vx1 = vx0 + 0.2 + rnd.nextDouble();
            double vy1 = vy0 + 0.2 + rnd.nextDouble();
            boolean culledNow = ObbCuller2D.isCulled(poly, n, vx0, vy0, vx1, vy1);
            boolean overlaps = clipNonEmpty(poly, vx0, vy0, vx1, vy1);
            if (culledNow) {
                culled++;
                if (overlaps) {
                    falseNegatives++;
                }
            }
        }
        assertEquals(0, falseNegatives, "falsch-negative Culling-Entscheidungen");
        assertTrue(culled > 1000, "Testdaten zu wenig getrennt: " + culled);
    }

    @Test
    void obbFarOutsideIsCulledAndTouchingIsKept() {
        // Quadrat mit Halbkante 1 um (0,0), gedreht um 45 Grad: Spitze liegt bei (±1.414, 0), (0, ±1.414).
        assertTrue(ObbCuller2D.isObbCulled(10, 10, 1, 1, Math.PI / 4, -1, -1, 1, 1));
        // Rechteck, dessen Kante genau die Viewkante berührt: nicht verwerfen.
        assertFalse(ObbCuller2D.isObbCulled(2, 0, 1, 1, 0, -1, -1, 1, 1));
    }

    @Test
    void rejectsDegenerateInputs() {
        double[] tri = {0, 0, 1, 0, 0, 1};
        assertThrows(IllegalArgumentException.class, () -> ObbCuller2D.isCulled(tri, 2, 0, 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> ObbCuller2D.isCulled(tri, 3, 1, 0, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> ObbCuller2D.isObbCulled(0, 0, -1, 1, 0, 0, 0, 1, 1));
    }

    private static double[] randomConvexPolygon(Random rnd) {
        int n = 3 + rnd.nextInt(6);
        double cx = rnd.nextDouble() * 4 - 2;
        double cy = rnd.nextDouble() * 4 - 2;
        double scale = 0.1 + rnd.nextDouble() * 0.8;
        List<double[]> pts = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            double a = rnd.nextDouble() * 2 * Math.PI;
            double r = scale * (0.5 + 0.5 * rnd.nextDouble());
            pts.add(new double[] {cx + r * Math.cos(a), cy + r * Math.sin(a)});
        }
        double[] flat = new double[2 * n];
        for (int i = 0; i < n; i++) {
            flat[2 * i] = pts.get(i)[0];
            flat[2 * i + 1] = pts.get(i)[1];
        }
        int[] hull = ConvexHull2D.hull(flat);
        double[] out = new double[2 * hull.length];
        for (int i = 0; i < hull.length; i++) {
            out[2 * i] = flat[2 * hull[i]];
            out[2 * i + 1] = flat[2 * hull[i] + 1];
        }
        return out;
    }

    /** Referenz: Sutherland-Hodgman-Abschneiden des Polygons an den vier Kanten des Rechtecks. */
    private static boolean clipNonEmpty(double[] poly, double x0, double y0, double x1, double y1) {
        List<double[]> pts = new ArrayList<>();
        for (int i = 0; i < poly.length / 2; i++) {
            pts.add(new double[] {poly[2 * i], poly[2 * i + 1]});
        }
        pts = clip(pts, 0, x0);
        pts = clip(pts, 1, x1);
        pts = clip(pts, 2, y0);
        pts = clip(pts, 3, y1);
        return !pts.isEmpty();
    }

    private static List<double[]> clip(List<double[]> in, int edge, double bound) {
        List<double[]> out = new ArrayList<>();
        int m = in.size();
        for (int i = 0; i < m; i++) {
            double[] p = in.get(i);
            double[] q = in.get((i + 1) % m);
            boolean pIn = inside(p, edge, bound);
            boolean qIn = inside(q, edge, bound);
            if (pIn) {
                out.add(p);
            }
            if (pIn != qIn) {
                out.add(intersect(p, q, edge, bound));
            }
        }
        return out;
    }

    private static boolean inside(double[] p, int edge, double bound) {
        return switch (edge) {
            case 0 -> p[0] >= bound;
            case 1 -> p[0] <= bound;
            case 2 -> p[1] >= bound;
            default -> p[1] <= bound;
        };
    }

    private static double[] intersect(double[] p, double[] q, int edge, double bound) {
        boolean vertical = edge < 2;
        int k = vertical ? 0 : 1;
        double t = (bound - p[k]) / (q[k] - p[k]);
        return new double[] {p[0] + t * (q[0] - p[0]), p[1] + t * (q[1] - p[1])};
    }
}

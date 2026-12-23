package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link VisibilityMesh2D} (Ziel {@code #1534}). */
class VisibilityMesh2DTest {

    private static final double[] ROOM = {
        -10, -10, 10, -10,
        10, -10, 10, 10,
        10, 10, -10, 10,
        -10, 10, -10, -10,
    };

    @Test
    void sharpCornerIsHitExactlyWithoutJitter() {
        // Spitze Mauerecke bei (3, 0): zwei Wände, die sich im spitzen Winkel treffen.
        double[] walls = concat(ROOM, new double[] {3, 0, 6, 2, 3, 0, 6, -2});
        double[] poly = VisibilityMesh2D.compute(0, 0, walls);
        boolean hasCorner = false;
        for (int i = 0; i < poly.length; i += 2) {
            if (Math.hypot(poly[i] - 3, poly[i + 1]) < 1e-9) {
                hasCorner = true;
            }
        }
        assertTrue(hasCorner, "Mauerecke fehlt im Sichtbarkeitsfächer");
    }

    @Test
    void fanBoundaryMatchesIndependentRaycastOverRandomRays() {
        double[] walls = concat(ROOM, new double[] {-4, -3, 2, -5, 3, 4, -2, 6, 5, -6, 7, 2});
        double[] poly = VisibilityMesh2D.compute(0.5, 0.25, walls);
        int n = poly.length / 2;
        double[] edges = new double[n * 4];
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            edges[4 * i] = poly[2 * i];
            edges[4 * i + 1] = poly[2 * i + 1];
            edges[4 * i + 2] = poly[2 * j];
            edges[4 * i + 3] = poly[2 * j + 1];
        }
        Random rnd = new Random(1534L);
        for (int k = 0; k < 2000; k++) {
            double a = rnd.nextDouble() * 2 * Math.PI;
            double dx = Math.cos(a);
            double dy = Math.sin(a);
            double expected = VisibilityMesh2D.nearestHit(0.5, 0.25, dx, dy, walls);
            double fan = VisibilityMesh2D.nearestHit(0.5, 0.25, dx, dy, edges);
            assertEquals(expected, fan, 1e-6, "Abweichung bei Winkel " + a);
        }
    }

    @Test
    void emptyWallSetReturnsEmptyFan() {
        assertEquals(0, VisibilityMesh2D.compute(0, 0, new double[0]).length);
    }

    @Test
    void rejectsPartialSegmentValues() {
        assertThrows(IllegalArgumentException.class, () -> VisibilityMesh2D.compute(0, 0, new double[] {1, 2, 3}));
    }

    private static double[] concat(double[] a, double[] b) {
        double[] out = new double[a.length + b.length];
        System.arraycopy(a, 0, out, 0, a.length);
        System.arraycopy(b, 0, out, a.length, b.length);
        return out;
    }
}

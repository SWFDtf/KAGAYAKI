package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #1102}: rotierte überlappende Sechsecke trennen sich nach dem MTV auf Distanz 0. */
class ConvexCollision2DTest {

    private static double[] hexagon(double cx, double cy, double r, double rot) {
        double[] p = new double[12];
        for (int i = 0; i < 6; i++) {
            double a = rot + i * Math.PI / 3.0;
            p[2 * i] = cx + r * Math.cos(a);
            p[2 * i + 1] = cy + r * Math.sin(a);
        }
        return p;
    }

    @Test
    void overlappingRotatedHexagonsSeparateToZeroDistanceAfterMtv() {
        double[] a = hexagon(0.0, 0.0, 1.0, 0.3);
        double[] b = hexagon(1.2, 0.3, 1.0, 0.9);
        assertEquals(0.0, ConvexCollision2D.distance(a, b), 0.0);
        ConvexCollision2D.Penetration pen = ConvexCollision2D.penetration(a, b);
        assertNotNull(pen);
        assertTrue(pen.depth() > 0.0);
        double[] moved = new double[b.length];
        for (int i = 0; i < b.length; i += 2) {
            moved[i] = b[i] + pen.nx() * pen.depth();
            moved[i + 1] = b[i + 1] + pen.ny() * pen.depth();
        }
        assertTrue(ConvexCollision2D.distance(a, moved) <= 1e-4, "after MTV");
    }

    @Test
    void separatedSquaresReportExactGap() {
        double[] a = {0, 0, 1, 0, 1, 1, 0, 1};
        double[] b = {2, 0, 3, 0, 3, 1, 2, 1};
        assertNull(ConvexCollision2D.penetration(a, b));
        assertEquals(1.0, ConvexCollision2D.distance(a, b), 1e-12);
    }
}

package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link CurveSubdivider2D} (Ziel {@code #1535}). */
class CurveSubdivider2DTest {

    private static final double[] CONTROL = {
        0, 0, 4, 0, 5, 2, 3, 5, 0.5, 4, -1, 2, -0.5, 1,
    };

    @Test
    void afterThreeLevelsAllCornersStayInsideControlHull() {
        double[] refined = CurveSubdivider2D.subdivide(CONTROL, 3);
        int[] hull = ConvexHull2D.hull(CONTROL);
        int m = hull.length;
        double area = 0;
        for (int i = 0; i < m; i++) {
            int a = hull[i];
            int b = hull[(i + 1) % m];
            area += CONTROL[2 * a] * CONTROL[2 * b + 1] - CONTROL[2 * b] * CONTROL[2 * a + 1];
        }
        double orient = Math.signum(area);
        for (int p = 0; p < refined.length / 2; p++) {
            double px = refined[2 * p];
            double py = refined[2 * p + 1];
            for (int i = 0; i < m; i++) {
                int a = hull[i];
                int b = hull[(i + 1) % m];
                double ax = CONTROL[2 * a];
                double ay = CONTROL[2 * a + 1];
                double cross = (CONTROL[2 * b] - ax) * (py - ay) - (CONTROL[2 * b + 1] - ay) * (px - ax);
                assertTrue(orient * cross >= -1e-9, "Punkt " + p + " liegt außerhalb der Hülle");
            }
        }
    }

    @Test
    void vertexCountDoublesPerLevelAndZeroLevelIsIdentity() {
        assertEquals(CONTROL.length, CurveSubdivider2D.subdivide(CONTROL, 0).length);
        assertEquals(CONTROL.length * 8, CurveSubdivider2D.subdivide(CONTROL, 3).length);
    }

    @Test
    void squareRefinesTowardsSmoothRoundedShape() {
        double[] square = {0, 0, 1, 0, 1, 1, 0, 1};
        double[] refined = CurveSubdivider2D.subdivide(square, 4);
        double minX = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < refined.length; i += 2) {
            minX = Math.min(minX, refined[i]);
            maxX = Math.max(maxX, refined[i]);
        }
        assertTrue(minX >= 0 && maxX <= 1, "Wertebereich verlässt das Kontrollpolygon");
    }

    @Test
    void rejectsInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> CurveSubdivider2D.subdivide(new double[] {0, 0, 1, 1}, 1));
        assertThrows(IllegalArgumentException.class, () -> CurveSubdivider2D.subdivide(CONTROL, -1));
        assertThrows(IllegalArgumentException.class, () -> CurveSubdivider2D.subdivide(CONTROL, 11));
    }
}

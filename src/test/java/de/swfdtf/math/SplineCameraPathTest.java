package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link SplineCameraPath} (Ziel {@code #1596}). */
class SplineCameraPathTest {

    /** Stützpunkte mit sehr ungleichen Abständen. */
    private static final double[] POINTS = {0, 0, 1, 0, 1.1, 0.2, 5, 3, 5.5, 3.2, 9, 0};
    private static final double[] ZOOM = {1.0, 1.0, 2.0, 1.5, 1.0, 0.5};

    @Test
    void uniformProgressGivesConstantPixelSpeedWithinOnePercent() {
        SplineCameraPath path = new SplineCameraPath(POINTS, ZOOM);
        int n = 2000;
        double[] prev = path.at(0, null);
        double minStep = Double.POSITIVE_INFINITY;
        double maxStep = 0;
        for (int i = 1; i <= n; i++) {
            double[] cur = path.at(i / (double) n, null);
            double step = Math.hypot(cur[0] - prev[0], cur[1] - prev[1]);
            minStep = Math.min(minStep, step);
            maxStep = Math.max(maxStep, step);
            prev = cur;
        }
        double expected = path.length() / n;
        assertTrue(maxStep / minStep < 1.01, "Schrittverhältnis " + maxStep / minStep);
        assertEquals(expected, (maxStep + minStep) / 2, expected * 0.01);
    }

    @Test
    void zoomStartsAndEndsAtFirstAndLastStopAndStaysInRange() {
        SplineCameraPath path = new SplineCameraPath(POINTS, ZOOM);
        double[] start = path.at(0, null);
        double[] end = path.at(1, null);
        assertEquals(POINTS[0], start[0], 1e-9);
        assertEquals(POINTS[1], start[1], 1e-9);
        assertEquals(ZOOM[0], start[2], 1e-9);
        assertEquals(POINTS[10], end[0], 1e-9);
        assertEquals(POINTS[11], end[1], 1e-9);
        assertEquals(ZOOM[5], end[2], 1e-9);
        for (int i = 0; i <= 200; i++) {
            double z = path.at(i / 200.0, null)[2];
            assertTrue(z >= 0.5 - 1e-9 && z <= 2.0 + 1e-9, "Zoom außerhalb der Stützwerte: " + z);
        }
    }

    @Test
    void rejectsMismatchedZoomAndNonPositiveZoom() {
        assertThrows(IllegalArgumentException.class,
                () -> new SplineCameraPath(POINTS, new double[] {1, 1}));
        assertThrows(IllegalArgumentException.class,
                () -> new SplineCameraPath(POINTS, new double[] {1, 0, 1, 1, 1, 1}));
    }
}

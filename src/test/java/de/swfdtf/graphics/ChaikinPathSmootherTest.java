package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link ChaikinPathSmoother} (Ziel {@code #1190}). */
class ChaikinPathSmootherTest {

    /** Treppenpfad mit 90°-Ecken; Zellmittelpunkte liegen bei {@code i + 0.5}. */
    private static final double[] STAIRCASE = {
        0.5, 0.5, 1.5, 0.5, 1.5, 1.5, 2.5, 1.5, 2.5, 2.5, 3.5, 2.5, 3.5, 3.5, 4.5, 3.5
    };

    /** Nur die Zellen des Treppenpfads sind frei, alle anderen gesperrt. */
    private static boolean blockedOffPath(int x, int y) {
        for (int i = 0; i + 1 < STAIRCASE.length; i += 2) {
            if ((int) Math.floor(STAIRCASE[i]) == x && (int) Math.floor(STAIRCASE[i + 1]) == y) {
                return false;
            }
        }
        for (int i = 2; i + 1 < STAIRCASE.length; i += 2) {
            // Verbindungszellen entlang der Kanten.
            int px = (int) Math.floor(STAIRCASE[i - 2]);
            int py = (int) Math.floor(STAIRCASE[i - 1]);
            int qx = (int) Math.floor(STAIRCASE[i]);
            int qy = (int) Math.floor(STAIRCASE[i + 1]);
            if (x >= Math.min(px, qx) && x <= Math.max(px, qx) && y >= Math.min(py, qy) && y <= Math.max(py, qy)) {
                return false;
            }
        }
        return true;
    }

    /** Größter Winkelwechsel an einem inneren Stützpunkt in Grad. */
    private static double maxTurnDegrees(double[] p) {
        double max = 0;
        for (int i = 2; i + 3 < p.length; i += 2) {
            double ax = p[i] - p[i - 2];
            double ay = p[i + 1] - p[i - 1];
            double bx = p[i + 2] - p[i];
            double by = p[i + 3] - p[i + 1];
            double angle = Math.toDegrees(Math.abs(Math.atan2(ax * by - ay * bx, ax * bx + ay * by)));
            max = Math.max(max, angle);
        }
        return max;
    }

    /** Geglätteter Pfad hat kleinere Winkelwechsel als die eckige Eingabe. */
    @Test
    void smoothingReducesMaximumTurnAngle() {
        double[] smooth = ChaikinPathSmoother.smooth(STAIRCASE, 2, ChaikinPathSmootherTest::blockedOffPath);
        assertTrue(maxTurnDegrees(smooth) < maxTurnDegrees(STAIRCASE) - 1.0,
                "Erwartet deutlich kleinere Winkel, erhalten: " + maxTurnDegrees(smooth));
    }

    /** Kein Segment des geglätteten Pfads schneidet eine gesperrte Zelle. */
    @Test
    void smoothedPathDoesNotCutBlockedCells() {
        ChaikinPathSmoother.BlockedCell blocked = ChaikinPathSmootherTest::blockedOffPath;
        double[] smooth = ChaikinPathSmoother.smooth(STAIRCASE, 3, blocked);
        for (int i = 0; i + 3 < smooth.length; i += 2) {
            assertTrue(ChaikinPathSmoother.segmentFree(smooth[i], smooth[i + 1], smooth[i + 2], smooth[i + 3],
                    blocked), "Segment " + i + " schneidet gesperrte Zelle");
        }
    }

    /** Endpunkte bleiben erhalten. */
    @Test
    void endpointsAreKept() {
        double[] smooth = ChaikinPathSmoother.smooth(STAIRCASE, 2, ChaikinPathSmootherTest::blockedOffPath);
        assertEquals(STAIRCASE[0], smooth[0], 0.0);
        assertEquals(STAIRCASE[1], smooth[1], 0.0);
        assertEquals(STAIRCASE[STAIRCASE.length - 2], smooth[smooth.length - 2], 0.0);
        assertEquals(STAIRCASE[STAIRCASE.length - 1], smooth[smooth.length - 1], 0.0);
    }

    /** Eine gesperrte Diagonalzelle verhindert den Schnitt; der Pfad bleibt unverändert. */
    @Test
    void blockedCornerLeavesPathUnchanged() {
        ChaikinPathSmoother.BlockedCell everything = (x, y) -> true;
        double[] smooth = ChaikinPathSmoother.smooth(STAIRCASE, 1, everything);
        assertEquals(STAIRCASE.length, smooth.length);
        for (int i = 0; i < STAIRCASE.length; i++) {
            assertEquals(STAIRCASE[i], smooth[i], 0.0);
        }
        assertFalse(ChaikinPathSmoother.segmentFree(0.5, 0.5, 1.5, 0.5, everything));
    }
}

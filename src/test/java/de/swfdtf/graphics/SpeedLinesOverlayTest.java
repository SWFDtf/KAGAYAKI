package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpeedLinesOverlayTest {

    private static int alpha(int argb) {
        return (argb >>> 24) & 0xFF;
    }

    @Test
    void centerStaysClearAndLinesFadeOutwards() {
        SpeedLinesOverlay overlay = new SpeedLinesOverlay(200, 200, 36, 20, 80, 7L);
        int[] out = overlay.render(0);
        assertEquals(0, alpha(out[100 * 200 + 100]), "Zentrum bleibt frei");
        int visible = 0;
        for (int y = 0; y < 200; y++) {
            for (int x = 0; x < 200; x++) {
                double r = Math.hypot(x + 0.5 - 100, y + 0.5 - 100);
                int a = alpha(out[y * 200 + x]);
                if (a > 0) {
                    visible++;
                }
                assertTrue(a <= Math.round(255 * SpeedLinesOverlay.smoothstep(20, 80, r)) + 1,
                        "Alpha darf nicht über der Radialausblendung liegen (r=" + r + ")");
            }
        }
        assertTrue(visible > 0, "es entstehen Linien");
    }

    @Test
    void focusFollowsMovingTargetWithSmoothConvergence() {
        SpeedLinesOverlay overlay = new SpeedLinesOverlay(200, 200, 36, 20, 80, 7L);
        double targetX = 150;
        double targetY = 60;
        double last = Double.MAX_VALUE;
        for (int i = 0; i < 80; i++) {
            overlay.follow(targetX, targetY, 0.25);
            double distance = Math.hypot(overlay.focusX() - targetX, overlay.focusY() - targetY);
            assertTrue(distance < last, "Abstand schrumpft jeden Schritt");
            last = distance;
        }
        assertTrue(last < 1e-3, "Fokus erreicht das Ziel");
        int[] out = overlay.render(3);
        int center = (int) Math.round(overlay.focusY()) * 200 + (int) Math.round(overlay.focusX());
        assertEquals(0, alpha(out[center]), "freies Zentrum folgt dem Ziel");
    }
}

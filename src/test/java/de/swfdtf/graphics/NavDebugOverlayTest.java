package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link NavDebugOverlay} (Ziel {@code #1188}). */
class NavDebugOverlayTest {

    /** Ohne Aktivierung erzeugt das Overlay keine Linien und speichert nichts. */
    @Test
    void disabledOverlayDrawsNothingAndRecordsNothing() {
        NavDebugOverlay overlay = new NavDebugOverlay(4, 4);
        overlay.recordTraversal(1, 1, 1.0, 0.0);
        assertEquals(0, overlay.traversalCount(1, 1));
        try (DebugLineBuffer buffer = new DebugLineBuffer(256)) {
            assertEquals(0, overlay.render(buffer, 1.0, 0.0, 0.0, 1));
            assertEquals(0, buffer.lineCount());
        }
    }

    /** Aktiviert zeichnet das Overlay Flusspfeile und Engstellen. */
    @Test
    void enabledOverlayDrawsArrowsAndBottleneckMarks() {
        NavDebugOverlay overlay = new NavDebugOverlay(4, 4);
        overlay.setEnabled(true);
        for (int i = 0; i < 3; i++) {
            overlay.recordTraversal(2, 2, 1.0, 0.5);
        }
        overlay.recordTraversal(0, 0, 0.0, 1.0);
        assertTrue(overlay.isBottleneck(2, 2, 3));
        assertFalse(overlay.isBottleneck(0, 0, 3));
        try (DebugLineBuffer buffer = new DebugLineBuffer(256)) {
            int drawn = overlay.render(buffer, 1.0, 0.0, 0.0, 3);
            // Zwei Zellen mit Pfeil, eine Engstelle mit Kreuz (zwei Linien).
            assertEquals(4, drawn);
            assertEquals(drawn, buffer.lineCount());
        }
    }

    /** Das Overlay beeinflusst die Simulation nicht: Endzustände sind bitgleich mit und ohne Overlay. */
    @Test
    void overlayDoesNotChangeSimulationState() {
        double[] withOverlay = runWalker(true);
        double[] withoutOverlay = runWalker(false);
        assertArrayEquals(withoutOverlay, withOverlay, 0.0);
    }

    /** Ein deterministischer Zufallsläufer, der das Overlay optional befüttert. */
    private static double[] runWalker(boolean overlayOn) {
        NavDebugOverlay overlay = new NavDebugOverlay(16, 16);
        overlay.setEnabled(overlayOn);
        Random random = new Random(42);
        double x = 8.0;
        double y = 8.0;
        for (int step = 0; step < 5000; step++) {
            double dx = random.nextDouble() - 0.5;
            double dy = random.nextDouble() - 0.5;
            overlay.recordTraversal((int) x, (int) y, dx, dy);
            x = Math.max(0.0, Math.min(15.999, x + dx));
            y = Math.max(0.0, Math.min(15.999, y + dy));
        }
        return new double[] {x, y};
    }
}

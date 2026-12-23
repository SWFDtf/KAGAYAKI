package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link GlfwCursorAnimator} (#1594, Zeitlogik ohne GLFW-Hochladen). */
class GlfwCursorAnimatorTest {

    private static final long MONITOR_PERIOD_NS = 16_666_667L;

    /** Frame-Auswahl folgt der Zeit und läuft nach dem letzten Frame wieder auf 0. */
    @Test
    void frameIndexFollowsTimeAndWraps() {
        GlfwCursorAnimator animator = new GlfwCursorAnimator(8, 12.0);
        assertEquals(0, animator.frameAt(0L));
        assertEquals(1, animator.frameAt(83_334_000L));
        assertEquals(0, animator.frameAt(666_668_000L));
    }

    /**
     * Akzeptanz #1594: Bei gedrosselten 15 Spiel-FPS aktualisiert der Mauszeiger im Monitortakt weiter.
     * Die Zeit-Simulation zählt eine Sekunde in 1-ms-Schritten.
     */
    @Test
    void cursorUpdatesAtMonitorRateEvenWhenGameIsThrottledToFifteenFps() {
        int updates = 0;
        long last = Long.MIN_VALUE / 2;
        for (long ms = 0; ms < 1000; ms++) {
            long now = ms * 1_000_000L;
            if (GlfwCursorAnimator.shouldUpdate(now, last, MONITOR_PERIOD_NS)) {
                updates++;
                last = now;
            }
        }
        assertTrue(updates >= 58 && updates <= 61, "Updates pro Sekunde: " + updates);
        assertTrue(updates > 15, "Mauszeiger darf nicht an die 15 Game-FPS gebunden sein");
    }

    /** Eine Aktualisierung vor Ablauf des Monitortakts wird unterdrückt. */
    @Test
    void updateIsSuppressedBeforeMonitorPeriodElapses() {
        assertFalse(GlfwCursorAnimator.shouldUpdate(10_000_000L, 0L, MONITOR_PERIOD_NS));
        assertTrue(GlfwCursorAnimator.shouldUpdate(MONITOR_PERIOD_NS, 0L, MONITOR_PERIOD_NS));
        assertThrows(IllegalArgumentException.class, () -> GlfwCursorAnimator.shouldUpdate(1L, 0L, 0L));
    }
}

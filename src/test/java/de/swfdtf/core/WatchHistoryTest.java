package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft den {@link WatchHistory} (#1359): exakte Min-/Max-Grenzen, Sparkline-Höhen und Klick-auf-Schritt. */
class WatchHistoryTest {

    @Test
    void oscillatingVariableReportsExactMinAndMax() {
        WatchHistory history = new WatchHistory(64);
        double[] wave = {3.0, -7.5, 12.25, 0.0, 12.25, -7.5, 3.0};
        for (int i = 0; i < wave.length; i++) {
            assertTrue(history.record(i, wave[i]));
        }
        assertEquals(-7.5, history.min().orElseThrow());
        assertEquals(12.25, history.max().orElseThrow());
    }

    @Test
    void nonNumericAndNonFiniteValuesAreSkipped() {
        WatchHistory history = new WatchHistory(8);
        assertFalse(history.record(0, "text"));
        assertFalse(history.record(1, Double.NaN));
        assertFalse(history.record(2, Double.POSITIVE_INFINITY));
        assertTrue(history.record(3, 5));
        assertEquals(List.of(new WatchHistory.Point(3, 5.0)), history.points());
    }

    @Test
    void ringKeepsOnlyTheLastCapacityValuesInOrder() {
        WatchHistory history = new WatchHistory(3);
        for (int i = 0; i < 5; i++) {
            history.record(i, i * 10);
        }
        assertEquals(List.of(new WatchHistory.Point(2, 20.0), new WatchHistory.Point(3, 30.0),
                new WatchHistory.Point(4, 40.0)), history.points());
        assertEquals(20.0, history.min().orElseThrow());
        assertEquals(40.0, history.max().orElseThrow());
    }

    @Test
    void sparklineNormalizesToMinMaxAndClickMapsToStep() {
        WatchHistory history = new WatchHistory(16);
        double[] values = {0, 10, 0, 10};
        for (int i = 0; i < values.length; i++) {
            history.record(100 + i, values[i]);
        }
        double[] heights = history.sparkline(4);
        assertEquals(0.0, heights[0], 1e-9);
        assertEquals(1.0, heights[1], 1e-9);
        assertEquals(0.0, heights[2], 1e-9);
        assertEquals(1.0, heights[3], 1e-9);

        Optional<Long> step = history.stepAtColumn(1, 4);
        assertEquals(101L, step.orElseThrow(), "Klick auf den Maximalpunkt springt zu Schritt 101");
    }

    @Test
    void emptyHistoryHasNoBoundsAndMidlineSparkline() {
        WatchHistory history = new WatchHistory(4);
        assertTrue(history.min().isEmpty());
        assertTrue(history.max().isEmpty());
        assertTrue(history.stepAtColumn(0, 2).isEmpty());
        assertEquals(0.5, history.sparkline(2)[0]);
    }

    @Test
    void invalidArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new WatchHistory(0));
        WatchHistory history = new WatchHistory(2);
        assertThrows(IllegalArgumentException.class, () -> history.sparkline(0));
        assertThrows(IllegalArgumentException.class, () -> history.stepAtColumn(2, 2));
    }
}

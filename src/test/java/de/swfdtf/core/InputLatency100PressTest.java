package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Median und p95 über 100 Tastendrücke mit deterministischen Zeitwerten {@code #1393}. */
class InputLatency100PressTest {

    private static InputLatencyTracker.LatencySnapshot measureHundredPresses() {
        InputLatencyTracker tracker = new InputLatencyTracker(InputLatencyTracker.DEFAULT_WINDOW_CAPACITY);
        for (int press = 1; press <= 100; press++) {
            tracker.recordEndToEndNanos(press * 1_000_000L);
        }
        return tracker.snapshot();
    }

    @Test
    void hundredPressesGiveReproducibleMedianAndP95InMilliseconds() {
        InputLatencyTracker.LatencySnapshot first = measureHundredPresses();
        InputLatencyTracker.LatencySnapshot second = measureHundredPresses();
        assertEquals(100, first.sampleCount());
        assertEquals(50.0, first.p50Ms(), 1.0e-9, "Median nach Nearest-Rank");
        assertEquals(95.0, first.p95Ms(), 1.0e-9, "p95 nach Nearest-Rank");
        assertEquals(first.p50Ms(), second.p50Ms(), 0.0);
        assertEquals(first.p95Ms(), second.p95Ms(), 0.0);
    }
}

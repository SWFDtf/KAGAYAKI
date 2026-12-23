package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #1100}: kritisch gedämpft, dt = 0.25 s, ohne Überschwingen über das Ziel. */
class SmoothDampTest {

    @Test
    void criticallyDampedStepWithLargeTimestepNeverOvershoots() {
        SmoothDamp.State s = new SmoothDamp.State(0.0, 0.0);
        double maxValue = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < 400; i++) {
            s = SmoothDamp.step(s, 1.0, 1.0, 0.25);
            maxValue = Math.max(maxValue, s.value());
        }
        assertTrue(maxValue <= 1.0 + 1e-12, "overshoot " + maxValue);
        assertEquals(1.0, s.value(), 1e-6);
    }

    @Test
    void overshootClampHoldsWhenStartingWithLargeVelocity() {
        SmoothDamp.State s = new SmoothDamp.State(0.0, 50.0);
        double maxValue = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < 200; i++) {
            s = SmoothDamp.step(s, 1.0, 0.5, 0.25);
            maxValue = Math.max(maxValue, s.value());
        }
        assertTrue(maxValue <= 1.0 + 1e-12, "overshoot " + maxValue);
    }

    @Test
    void hermitePolynomialsHaveCorrectEndpointsAndMidpoint() {
        assertEquals(0.0, SmoothDamp.smoothstep(0.0), 0.0);
        assertEquals(1.0, SmoothDamp.smoothstep(1.0), 0.0);
        assertEquals(0.5, SmoothDamp.smoothstep(0.5), 1e-15);
        assertEquals(0.5, SmoothDamp.smootherstep(0.5), 1e-15);
        assertEquals(0.0, SmoothDamp.smootherstep(-3.0), 0.0);
        assertEquals(1.0, SmoothDamp.smootherstep(7.0), 0.0);
        assertThrows(IllegalArgumentException.class,
                () -> SmoothDamp.step(new SmoothDamp.State(0, 0), 1, 0.0, 0.1));
    }
}

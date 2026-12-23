package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die reine Entscheidungslogik des Leichtgewichtsmodus ({@code #5595}). Die 30-FPS-Messung auf einem
 * gedrosselten Chrome-Profil ist in dieser Prüfung nicht enthalten.
 */
class LightweightModePolicyTest {

    @Test
    void weakDeviceGetsReducedSettings() {
        LightweightModePolicy.Settings s = LightweightModePolicy.decide(2, Double.NaN);

        assertEquals(LightweightModePolicy.LIGHTWEIGHT_RENDER_SCALE, s.renderScale(), 0.0);
        assertEquals(1, s.workerThreads());
        assertFalse(s.effectsEnabled());
    }

    @Test
    void slowFrameTimeMakesDeviceWeakEvenWithManyCores() {
        LightweightModePolicy.Settings s = LightweightModePolicy.decide(8, 40.0);

        assertFalse(s.effectsEnabled());
        assertEquals(1, s.workerThreads());
    }

    @Test
    void frameAtThirtyFpsBudgetIsNotWeak() {
        LightweightModePolicy.Settings s = LightweightModePolicy.decide(8, LightweightModePolicy.FRAME_BUDGET_MILLIS);

        assertTrue(s.effectsEnabled());
        assertEquals(1.0, s.renderScale(), 0.0);
    }

    @Test
    void strongDeviceKeepsFullSettingsWithWorkersLeftForMainThread() {
        LightweightModePolicy.Settings s = LightweightModePolicy.decide(8, 16.0);

        assertEquals(1.0, s.renderScale(), 0.0);
        assertEquals(7, s.workerThreads());
        assertTrue(s.effectsEnabled());
    }

    @Test
    void rejectsZeroCores() {
        assertThrows(IllegalArgumentException.class, () -> LightweightModePolicy.decide(0, 10.0));
    }
}

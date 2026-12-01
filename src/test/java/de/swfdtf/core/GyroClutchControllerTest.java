package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für die Gyro-Ratcheting- &amp; Pause-Button-Steuerung ({@code #2449}).
 */
class GyroClutchControllerTest {

    @Test
    void holdingClutchButtonRampsGyroDeltaToZeroIn40MsAndPreventsDrift() {
        GyroClutchController clutch = new GyroClutchController();
        assertEquals(0.040, clutch.getFadeOutSeconds(), 1e-9);

        // Ungedämpftes Baseline-Delta vor Clutch
        GyroClutchController.GyroDelta base = clutch.update(2.0, -1.5, 0.005, GyroClutchController.ClutchInput.NONE);
        assertEquals(1.0, base.gain(), 1e-9);
        assertEquals(2.0, base.yawDegrees(), 1e-9);
        assertEquals(-1.5, base.pitchDegrees(), 1e-9);
        assertFalse(base.paused());

        // Clutch-Taste halten in 1-ms-Schritten: sanfter monotoner Abfall, bei 40 ms exakt (0, 0)
        double prevGain = 1.0;
        for (int ms = 1; ms < 40; ms++) {
            GyroClutchController.GyroDelta step = clutch.update(
                    2.0, -1.5, 0.001, GyroClutchController.ClutchInput.button(true));
            assertTrue(step.paused());
            assertTrue(step.gain() < prevGain && step.gain() > 0.0,
                    "Erwartet sanfte Rampe bei " + ms + " ms: " + step.gain());
            prevGain = step.gain();
        }

        GyroClutchController.GyroDelta at40Ms = clutch.update(
                2.0, -1.5, 0.001, GyroClutchController.ClutchInput.button(true));
        assertEquals(0.0, at40Ms.gain(), 1e-12);
        assertEquals(0.0, at40Ms.yawDegrees(), 1e-12);
        assertEquals(0.0, at40Ms.pitchDegrees(), 1e-12);
        assertTrue(clutch.isFullyMuted());

        // Umsetzen der Hände (heftige Gegenbewegung über 200 ms bei gehaltener Taste) erzeugt null Drift
        double yawDrift = 0.0;
        double pitchDrift = 0.0;
        for (int i = 0; i < 200; i++) {
            GyroClutchController.GyroDelta reposition = clutch.update(
                    -6.0, 4.5, 0.001, GyroClutchController.ClutchInput.button(true));
            yawDrift += reposition.yawDegrees();
            pitchDrift += reposition.pitchDegrees();
        }
        assertEquals(0.0, yawDrift, 1e-12);
        assertEquals(0.0, pitchDrift, 1e-12);

        // Loslassen fährt sanft in 40 ms wieder auf 1.0 hoch
        for (int ms = 1; ms <= 40; ms++) {
            clutch.update(1.0, 0.0, 0.001, GyroClutchController.ClutchInput.NONE);
        }
        assertEquals(1.0, clutch.currentGain(), 1e-9);
    }

    @Test
    void supportsCapacitiveTouchpadTriggerHalfPullWithHysteresisToggleAndRwsScaler() {
        GyroClutchController clutch = new GyroClutchController();
        clutch.setEnabledSources(Set.of(
                GyroClutchController.ClutchSource.CAPACITIVE_TOUCHPAD,
                GyroClutchController.ClutchSource.TRIGGER_HALF_PULL));
        clutch.setTriggerHalfPull(0.50f, 0.08f);

        // Touchpad-On-Modus (HOLD_TO_ENABLE): nur aktiv bei Touchpad-Berührung
        clutch.setMode(GyroClutchController.ActivationMode.HOLD_TO_ENABLE);
        GyroClutchController.GyroDelta muted = clutch.update(
                3.0, 2.0, 0.050, GyroClutchController.ClutchInput.NONE);
        assertEquals(0.0, muted.yawDegrees(), 1e-12);
        GyroClutchController.GyroDelta active = clutch.update(
                3.0, 2.0, 0.050, GyroClutchController.ClutchInput.touchpad(true));
        assertEquals(3.0, active.yawDegrees(), 1e-9);

        // Trigger-Halbzug mit Hysterese im CLUTCH_PAUSE-Modus
        clutch.setMode(GyroClutchController.ActivationMode.CLUTCH_PAUSE);
        assertFalse(clutch.update(1.0, 0.0, 0.010, GyroClutchController.ClutchInput.trigger(0.49f)).paused());
        assertTrue(clutch.update(1.0, 0.0, 0.010, GyroClutchController.ClutchInput.trigger(0.52f)).paused());
        // Innerhalb Hysterese (0.50 - 0.08 = 0.42) bleibt Trigger eingerastet
        assertTrue(clutch.update(1.0, 0.0, 0.010, GyroClutchController.ClutchInput.trigger(0.45f)).paused());
        // Unterhalb Hysterese löst er aus
        assertFalse(clutch.update(1.0, 0.0, 0.010, GyroClutchController.ClutchInput.trigger(0.40f)).paused());

        // Toggle-Modus + GyroRwsScaler-Integration
        clutch.setEnabledSources(Set.of(GyroClutchController.ClutchSource.DEDICATED_BUTTON));
        clutch.setMode(GyroClutchController.ActivationMode.TOGGLE);
        GyroRwsScaler scaler = new GyroRwsScaler(2.0);
        GyroClutchController.GyroDelta rwsUnpaused = clutch.updateRates(
                90.0, 0.0, 0.010, GyroClutchController.ClutchInput.NONE, scaler);
        assertEquals(1.8, rwsUnpaused.yawDegrees(), 1e-6);

        clutch.update(0.0, 0.0, 0.050, GyroClutchController.ClutchInput.button(true));
        GyroClutchController.GyroDelta rwsPaused = clutch.updateRates(
                90.0, 0.0, 0.010, GyroClutchController.ClutchInput.NONE, scaler);
        assertEquals(0.0, rwsPaused.yawDegrees(), 1e-12);
    }
}

package de.swfdtf.platform;

import de.swfdtf.platform.ForceFeedbackEffect.ConstantForce;
import de.swfdtf.platform.ForceFeedbackEffect.Damper;
import de.swfdtf.platform.ForceFeedbackEffect.Envelope;
import de.swfdtf.platform.ForceFeedbackEffect.PeriodicSine;
import de.swfdtf.platform.ForceFeedbackEffect.Ramp;
import de.swfdtf.platform.ForceFeedbackEffect.Spring;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #2440}: Die Effect-Envelope-Berechnung (Attack, Sustain, Fade) klammert Kräfte sicher auf
 * {@code [-1.0, 1.0]} und gibt Handles bei Device-Disconnect frei.
 */
class ForceFeedbackDriverTest {

    private static final double EPS = 1e-9;

    @Test
    void envelopeRisesDuringAttackHoldsSustainAndFallsDuringFade() {
        ConstantForce effect = new ConstantForce(0.8, 1000, new Envelope(0.0, 200, 0.0, 300));
        assertEquals(0.0, effect.force(0, 0, 0), EPS);
        assertEquals(0.4, effect.force(100, 0, 0), EPS);
        assertEquals(0.8, effect.force(200, 0, 0), EPS);
        assertEquals(0.8, effect.force(500, 0, 0), EPS);
        assertEquals(0.8, effect.force(700, 0, 0), EPS);
        assertEquals(0.4, effect.force(850, 0, 0), EPS);
        assertEquals(0.0, effect.force(1000, 0, 0), EPS);
    }

    @Test
    void allEffectKindsAreClampedToUnitRangeForExtremeInputs() {
        Envelope none = Envelope.NONE;
        List<ForceFeedbackEffect> effects = List.of(
                new ConstantForce(50.0, 1000, none), new ConstantForce(-50.0, 1000, none),
                new ConstantForce(Double.NaN, 1000, none), new ConstantForce(Double.POSITIVE_INFINITY, 1000, none),
                new Spring(1e9, 0.0, 0.0, 1000, none), new Damper(1e9, 1000, none),
                new PeriodicSine(40.0, 30.0, 0.0, 100, 1000, none), new Ramp(-9.0, 9.0, 1000, none));
        for (ForceFeedbackEffect effect : effects) {
            for (long t = 0; t <= 1000; t += 37) {
                for (double pos : new double[] {-1e6, -1.0, 0.0, 1.0, 1e6, Double.NaN}) {
                    for (double vel : new double[] {-1e6, 0.0, 1e6, Double.NaN}) {
                        double f = effect.force(t, pos, vel);
                        assertTrue(f >= -1.0 && f <= 1.0 && !Double.isNaN(f), effect + " t=" + t + " -> " + f);
                    }
                }
            }
        }
    }

    @Test
    void invalidEnvelopeLevelsAreClamped() {
        Envelope env = new Envelope(7.0, -5, Double.NaN, -1);
        assertEquals(1.0, env.attackLevel(), EPS);
        assertEquals(0.0, env.fadeLevel(), EPS);
        assertEquals(0L, env.attackMillis());
        assertEquals(1.0, env.gain(0, 100), EPS);
    }

    @Test
    void springDamperAndRampFollowTheirModels() {
        Spring spring = new Spring(0.5, 0.1, 0.0, ForceFeedbackEffect.INFINITE, Envelope.NONE);
        assertEquals(0.0, spring.force(0, 0.05, 0), EPS);
        assertEquals(-0.2, spring.force(0, 0.5, 0), EPS);
        assertEquals(0.2, spring.force(0, -0.5, 0), EPS);
        assertEquals(-0.3, new Damper(0.1, 100, Envelope.NONE).force(0, 0, 3.0), EPS);
        Ramp ramp = new Ramp(-1.0, 1.0, 1000, Envelope.NONE);
        assertEquals(0.0, ramp.force(500, 0, 0), EPS);
        assertEquals(1.0, ramp.force(2000, 0, 0), EPS);
        PeriodicSine sine = new PeriodicSine(1.0, 0.0, 0.0, 400, 4000, Envelope.NONE);
        assertEquals(1.0, sine.force(100, 0, 0), EPS);
        assertEquals(-1.0, sine.force(300, 0, 0), EPS);
    }

    @Test
    void driverSumsAndClampsAndReleasesFinishedEffects() {
        SimulatedForceFeedbackBackend device = new SimulatedForceFeedbackBackend();
        ForceFeedbackDriver driver = new ForceFeedbackDriver(device);
        long a = driver.play(new ConstantForce(0.9, 500, Envelope.NONE));
        long b = driver.play(new ConstantForce(0.9, ForceFeedbackEffect.INFINITE, Envelope.NONE));
        assertEquals(1.0, driver.advance(100, 0, 0), EPS);
        assertEquals(2, device.liveHandles());
        driver.advance(500, 0, 0);
        assertFalse(driver.isActive(a));
        assertTrue(driver.isActive(b));
        assertEquals(1, device.liveHandles());
        assertTrue(driver.stop(b));
        assertFalse(driver.stop(b));
        assertEquals(0, device.liveHandles());
        assertEquals(2, device.destroyedHandles());
    }

    @Test
    void handlesAreReleasedOnDeviceDisconnect() {
        SimulatedForceFeedbackBackend device = new SimulatedForceFeedbackBackend();
        ForceFeedbackDriver driver = new ForceFeedbackDriver(device);
        driver.play(new ConstantForce(0.5, ForceFeedbackEffect.INFINITE, Envelope.NONE));
        driver.play(new Spring(1.0, 0, 0, ForceFeedbackEffect.INFINITE, Envelope.NONE));
        driver.play(new Damper(1.0, ForceFeedbackEffect.INFINITE, Envelope.NONE));
        assertEquals(3, device.liveHandles());
        device.disconnect();
        assertEquals(0.0, driver.advance(16, 0.3, 0.3), EPS);
        assertEquals(0, driver.activeCount());
        assertEquals(0, device.liveHandles());
        assertThrows(IllegalStateException.class,
                () -> driver.play(new ConstantForce(0.1, 10, Envelope.NONE)));
    }

    @Test
    void explicitDisconnectCallbackAlsoReleasesAndCloseIsIdempotent() {
        SimulatedForceFeedbackBackend device = new SimulatedForceFeedbackBackend();
        ForceFeedbackDriver driver = new ForceFeedbackDriver(device);
        driver.play(new Ramp(0, 1, 1000, Envelope.NONE));
        device.disconnect();
        driver.onDeviceDisconnected();
        assertEquals(0, driver.activeCount());
        assertEquals(0, device.liveHandles());
        driver.close();
        driver.close();
    }
}

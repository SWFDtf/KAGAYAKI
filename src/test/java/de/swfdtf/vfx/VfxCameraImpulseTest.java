package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Akzeptanztest für {@code #4958}: Impulsstärke halbiert sich bei doppelter Distanz gemäß konfiguriertem Abfall.
 */
class VfxCameraImpulseTest {

    @Test
    void inverseDistanceImpulseHalvesAtDoubleDistance() {
        VfxCameraImpulse impulse = new VfxCameraImpulse(1.0f, 0.4f, 0.6f, 2.0f);

        VfxCameraImpulse.Sample near = impulse.evaluate(0f, 0f, 0f, 10f, 0f, 0f);
        VfxCameraImpulse.Sample far = impulse.evaluate(0f, 0f, 0f, 20f, 0f, 0f);

        assertEquals(10f, near.distance(), 1e-5f);
        assertEquals(20f, far.distance(), 1e-5f);
        assertEquals(near.impulseStrength() * 0.5f, far.impulseStrength(), 1e-6f);
        assertEquals(near.chromaticAberration() * 0.5f, far.chromaticAberration(), 1e-6f);
        assertEquals(near.vignetteIntensity() * 0.5f, far.vignetteIntensity(), 1e-6f);

        // Inverse Square: doppelte Distanz = Viertelstärke
        VfxCameraImpulse quad = new VfxCameraImpulse(
                1.0f, 0.4f, 0.6f, 2.0f, 100f, VfxCameraImpulse.Falloff.INVERSE_SQUARE);
        assertEquals(quad.evaluate(0f, 0f, 0f, 10f, 0f, 0f).impulseStrength() * 0.25f,
                quad.evaluate(0f, 0f, 0f, 20f, 0f, 0f).impulseStrength(), 1e-6f);
    }
}

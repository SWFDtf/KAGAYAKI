package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4871}: {@link PropertyCurveTrack} animiert Eigenschaften wie Emissionsstärke
 * synchron zur Bewegung mit Frame-genauer Abtastung.
 */
class PropertyCurveTrackTest {

    @Test
    void animatesEmissionSynchronizedWithClipFrames() {
        SkeletonAsset skeleton = AnimationTestData.humanoid(false);
        ClipAsset clip = AnimationTestData.mocap(skeleton, 61, 60f, 4871L);
        PropertyCurveTrack emission = new PropertyCurveTrack(
                "material.emissive",
                PropertyCurveTrack.Interpolation.LINEAR,
                List.of(
                        new PropertyCurveTrack.Keyframe(0.0f, 0.0f),
                        new PropertyCurveTrack.Keyframe(0.5f, 4.0f),
                        new PropertyCurveTrack.Keyframe(1.0f, 1.0f)));

        assertEquals("material.emissive", emission.propertyName());
        assertEquals(0.0f, emission.evaluateAtFrame(0, clip.frameRate()), 1e-5f);
        assertEquals(2.0f, emission.evaluateAtFrame(15, clip.frameRate()), 1e-5f);
        assertEquals(4.0f, emission.evaluateAtFrame(30, clip.frameRate()), 1e-5f);
        assertEquals(2.5f, emission.evaluateAtFrame(45, clip.frameRate()), 1e-5f);
        assertEquals(1.0f, emission.evaluateAtFrame(60, clip.frameRate()), 1e-5f);

        // Begrenzung außerhalb des Keyframe-Bereichs
        assertEquals(0.0f, emission.evaluate(-1.0f), 1e-5f);
        assertEquals(1.0f, emission.evaluate(2.0f), 1e-5f);
    }

    @Test
    void supportsStepAndCubicHermiteInterpolation() {
        PropertyCurveTrack step = new PropertyCurveTrack(
                "light.enabled",
                PropertyCurveTrack.Interpolation.STEP,
                List.of(
                        new PropertyCurveTrack.Keyframe(0.0f, 0.0f),
                        new PropertyCurveTrack.Keyframe(1.0f, 1.0f)));
        assertEquals(0.0f, step.evaluate(0.99f), 1e-5f);
        assertEquals(1.0f, step.evaluate(1.0f), 1e-5f);

        PropertyCurveTrack hermite = new PropertyCurveTrack(
                "blendshape.smile",
                PropertyCurveTrack.Interpolation.CUBIC_HERMITE,
                List.of(
                        new PropertyCurveTrack.Keyframe(0.0f, 0.0f, 0.0f, 0.0f),
                        new PropertyCurveTrack.Keyframe(1.0f, 1.0f, 0.0f, 0.0f)));
        assertEquals(0.0f, hermite.evaluate(0.0f), 1e-5f);
        assertEquals(0.5f, hermite.evaluate(0.5f), 1e-5f);
        assertEquals(1.0f, hermite.evaluate(1.0f), 1e-5f);
        assertTrue(hermite.evaluate(0.25f) < 0.25f, "Smoothstep-Hermite startet flach");
    }
}

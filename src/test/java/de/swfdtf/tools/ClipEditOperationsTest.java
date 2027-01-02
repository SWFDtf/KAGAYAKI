package de.swfdtf.tools;

import de.swfdtf.graphics.ClipAsset;
import de.swfdtf.graphics.PoseBuffer;
import org.joml.Quaternionf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4884}: Loop-Angleichung reduziert den Pose-Sprung am Schleifenpunkt auf unter
 * {@code 0,5°}; Trim, Root-Nullung und Tempo arbeiten nicht-destruktiv.
 */
class ClipEditOperationsTest {

    private static ClipAsset nonLoopingClip() {
        int bones = 3;
        int frames = 40;
        int f10 = PoseBuffer.FLOATS_PER_BONE;
        float[] samples = new float[frames * bones * f10];
        Quaternionf q = new Quaternionf();
        for (int f = 0; f < frames; f++) {
            float u = f / (float) (frames - 1);
            for (int b = 0; b < bones; b++) {
                int o = (f * bones + b) * f10;
                if (b == 0) {
                    samples[o] = 0.5f * u;
                    samples[o + 2] = 1.8f * u;
                }
                q.identity().rotateX(u * (float) Math.toRadians(28.0 + b * 10.0)).normalize();
                samples[o + 3] = q.x;
                samples[o + 4] = q.y;
                samples[o + 5] = q.z;
                samples[o + 6] = q.w;
                samples[o + 7] = 1f;
                samples[o + 8] = 1f;
                samples[o + 9] = 1f;
            }
        }
        return new ClipAsset("walk_raw", bones, frames, 30f, samples);
    }

    @Test
    void makeLoopableReducesSeamJumpBelowHalfDegree() {
        ClipAsset raw = nonLoopingClip();
        float seamBefore = ClipEditOperations.loopSeamMaxAngleDeg(raw);
        assertTrue(seamBefore > 20f, "Ausgangsclip muss deutlichen Sprung haben");

        ClipAsset looped = ClipEditOperations.makeLoopable(raw, 10);
        float seamAfter = ClipEditOperations.loopSeamMaxAngleDeg(looped);
        assertTrue(seamAfter < 0.5f, "Loop-Sprung war " + seamAfter + "° (Limit < 0.5°)");
        // Original unverändert (nicht-destruktiv)
        assertEquals(seamBefore, ClipEditOperations.loopSeamMaxAngleDeg(raw), 1e-4f);
    }

    @Test
    void trimZeroRootAndScaleSpeedAreNonDestructive() {
        ClipAsset raw = nonLoopingClip();
        ClipAsset trimmed = ClipEditOperations.trim(raw, 5, 20);
        assertEquals(16, trimmed.frameCount());
        assertEquals(40, raw.frameCount());

        ClipAsset zeroed = ClipEditOperations.zeroRootHorizontal(raw, 0);
        for (int f = 0; f < zeroed.frameCount(); f++) {
            assertEquals(0f, zeroed.value(f, 0, PoseBuffer.TX), 1e-6f);
            assertEquals(0f, zeroed.value(f, 0, PoseBuffer.TZ), 1e-6f);
        }

        ClipAsset faster = ClipEditOperations.scaleSpeed(raw, 2.0f);
        assertEquals(raw.frameRate() * 2.0f, faster.frameRate(), 1e-5f);
        assertEquals(raw.duration() * 0.5f, faster.duration(), 1e-4f);
    }
}

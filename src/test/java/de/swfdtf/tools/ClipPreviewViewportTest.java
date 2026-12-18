package de.swfdtf.tools;

import de.swfdtf.graphics.ClipAsset;
import de.swfdtf.graphics.PoseBuffer;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Akzeptanztest für {@link ClipPreviewViewport} ({@code #4840}): Scrubbing zeigt jeden Frame exakt, ohne
 * Interpolationsfehler gegenüber den Quelldaten.
 */
class ClipPreviewViewportTest {

    private static final int BONES = 3;

    @Test
    void scrubbingLiefertJedenFrameBitGenauWieDieQuelldaten() {
        int frames = 120;
        float fps = 30f;
        float[] samples = randomSamples(frames, 7L);
        ClipAsset clip = new ClipAsset("walk", BONES, frames, fps, samples);
        ClipPreviewViewport view = new ClipPreviewViewport(clip);
        float[] buf = new float[BONES * PoseBuffer.FLOATS_PER_BONE];

        for (int f = 0; f < frames; f++) {
            view.scrubToFrame(f);
            assertEquals(f, view.frame());
            view.readCurrentFrame(buf);
            for (int i = 0; i < buf.length; i++) {
                int src = f * buf.length + i;
                assertEquals(Float.floatToRawIntBits(samples[src]), Float.floatToRawIntBits(buf[i]),
                        "Frame " + f + " Element " + i + " weicht von den Quelldaten ab");
            }
            for (int b = 0; b < BONES; b++) {
                for (int c = 0; c < PoseBuffer.FLOATS_PER_BONE; c++) {
                    assertEquals(Float.floatToRawIntBits(samples[(f * BONES + b) * PoseBuffer.FLOATS_PER_BONE + c]),
                            Float.floatToRawIntBits(view.channel(b, c)));
                }
            }
        }
    }

    @Test
    void zeitwerteRastenExaktAufDenFrameEin() {
        int frames = 3000;
        float fps = 60f;
        ClipAsset clip = new ClipAsset("long", 1, frames, fps, randomSamples(frames, 1, 3L));
        ClipPreviewViewport view = new ClipPreviewViewport(clip);
        for (int f = 0; f < frames; f++) {
            view.scrubToTime(f / fps);
            assertEquals(f, view.frame(), "Zeit " + (f / fps) + " muss Frame " + f + " ergeben");
        }
    }

    @Test
    void abspielenBleibtFrameGenauOhneDrift() {
        int frames = 240;
        float fps = 30f;
        ClipAsset clip = new ClipAsset("drift", 1, frames, fps, randomSamples(frames, 1, 11L));
        ClipPreviewViewport view = new ClipPreviewViewport(clip);
        view.scrubToFrame(0);
        for (int step = 1; step <= 2 * frames; step++) {
            view.advance(1.0 / fps);
            assertEquals(step % frames, view.frame(), "Schritt " + step);
        }
    }

    @Test
    void geschwindigkeitUndKurvenWerdenUebernommen() {
        int frames = 10;
        float[] samples = randomSamples(frames, 5L);
        ClipAsset clip = new ClipAsset("curve", BONES, frames, 10f, samples);
        ClipPreviewViewport view = new ClipPreviewViewport(clip);
        view.setSpeed(2f);
        view.advance(0.1);
        assertEquals(2, view.frame());
        float[] curve = view.boneCurve(1, 4);
        assertEquals(frames, curve.length);
        for (int f = 0; f < frames; f++) {
            assertEquals(samples[(f * BONES + 1) * PoseBuffer.FLOATS_PER_BONE + 4], curve[f], 0f);
        }
        view.scrubToFrame(999);
        assertEquals(frames - 1, view.frame(), "Scrub über das Ende wird geklemmt");
        assertThrows(IllegalArgumentException.class, () -> view.setSpeed(0f));
    }

    private static float[] randomSamples(int frames, long seed) {
        return randomSamples(frames, BONES, seed);
    }

    private static float[] randomSamples(int frames, int bones, long seed) {
        Random rnd = new Random(seed);
        float[] s = new float[frames * bones * PoseBuffer.FLOATS_PER_BONE];
        for (int i = 0; i < s.length; i++) {
            s[i] = (float) (rnd.nextGaussian() * 3.0);
        }
        return s;
    }
}

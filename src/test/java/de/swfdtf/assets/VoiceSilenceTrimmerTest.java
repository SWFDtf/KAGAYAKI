package de.swfdtf.assets;

import de.swfdtf.assets.VoiceSilenceTrimmer.TrimResult;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link VoiceSilenceTrimmer} ({@code #5671}). */
class VoiceSilenceTrimmerTest {

    /** Akzeptanz: Getrimmte Takes haben höchstens 50 ms Stille am Anfang. */
    @Test
    void trimsLeadingAndTrailingSilenceToBelowFiftyMilliseconds() {
        int sampleRate = 48000;
        int leadFrames = sampleRate / 2;
        int activeFrames = sampleRate;
        int trailFrames = (int) (sampleRate * 0.4);
        int total = leadFrames + activeFrames + trailFrames;
        float[] audio = new float[total];
        for (int i = 0; i < activeFrames; i++) {
            audio[leadFrames + i] = (float) (0.5 * Math.sin(2.0 * Math.PI * 440.0 * i / sampleRate));
        }

        TrimResult result = VoiceSilenceTrimmer.trim(audio, 1, sampleRate);
        assertFalse(result.allSilent());
        assertTrue(result.leadingSilenceMillis() <= 50.0,
                "Führende Stille zu lang: " + result.leadingSilenceMillis() + " ms");
        assertTrue(result.trailingSilenceMillis() <= 50.0,
                "Nachlaufende Stille zu lang: " + result.trailingSilenceMillis() + " ms");
        assertTrue(result.trimmedLeadingFrames() > sampleRate / 3);
        assertTrue(result.trimmedTrailingFrames() > sampleRate / 4);
        assertTrue(result.samples().length >= activeFrames);
        assertEquals(0.0f, result.samples()[0], 1e-6f);
        assertEquals(0.0f, result.samples()[result.samples().length - 1], 1e-6f);
    }

    @Test
    void handlesAllSilentAndStereoInputsCleanly() {
        TrimResult silent = VoiceSilenceTrimmer.trim(new float[4800], 1, 48000);
        assertTrue(silent.allSilent());
        assertEquals(0, silent.samples().length);

        float[] stereo = new float[2000 * 2];
        for (int f = 800; f < 1200; f++) {
            stereo[f * 2 + 1] = 0.6f;
        }
        TrimResult stereoResult = VoiceSilenceTrimmer.trim(stereo, 2, 48000);
        assertFalse(stereoResult.allSilent());
        assertEquals(0, stereoResult.samples().length % 2);
        assertTrue(stereoResult.leadingSilenceMillis() <= 50.0);
    }
}

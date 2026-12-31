package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import static de.swfdtf.audio.DspTestSupport.amplitude;
import static de.swfdtf.audio.DspTestSupport.sine;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VoiceColourAndTempoTest {

    private static final int FS = 48_000;

    @Test
    void fasterTempoKeepsThePitchWithinFiveCents() {
        TempoWarp warp = new TempoWarp(sine(440, 0.5, FS * 4, FS), FS, 120);
        warp.setTempo(135);
        float[] out = new float[FS * 6];
        warp.render(out, out.length);
        assertEquals(135, warp.tempo(), 0.1);
        int first = -1;
        int last = -1;
        int crossings = 0;
        for (int i = FS * 2; i < out.length - 1; i++) {
            if (out[i] < 0 && out[i + 1] >= 0) {
                if (first < 0) {
                    first = i;
                } else {
                    crossings++;
                }
                last = i;
            }
        }
        double hz = crossings * (double) FS / (last - first);
        assertTrue(Math.abs(1200 * Math.log(hz / 440) / Math.log(2)) < 5, "pitch " + hz);
    }

    @Test
    void formantsMoveWhileTheFundamentalStays() {
        float[] voice = new float[FS];
        for (int i = 0; i < FS; i += 400) {
            voice[i] = 1f;
        }
        float[] resonant = new float[FS];
        AudioDsp.BiquadFilter formant = AudioDsp.BiquadFilter.createBandpass(FS, 1200f, 3f);
        for (int i = 0; i < FS; i++) {
            resonant[i] = formant.processSample(voice[i]);
        }
        float[] shifted = FormantShifter.shift(resonant, FS, 0.85);
        // Grundton 120 Hz: die Energie bleibt auf den Vielfachen.
        assertEquals(1200, strongestHarmonic(resonant));
        assertEquals(1020, strongestHarmonic(shifted), 120);
        assertTrue(amplitude(shifted, 9600, 33_600, 960, FS) > 5 * amplitude(shifted, 9600, 33_600, 1020, FS));
    }

    private static int strongestHarmonic(float[] x) {
        int best = 120;
        double level = 0;
        for (int hz = 120; hz <= 3000; hz += 120) {
            double a = amplitude(x, 9600, 33_600, hz, FS);
            if (a > level) {
                level = a;
                best = hz;
            }
        }
        return best;
    }
}

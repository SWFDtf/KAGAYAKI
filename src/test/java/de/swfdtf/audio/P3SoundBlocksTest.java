package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static de.swfdtf.audio.DspTestSupport.amplitude;
import static de.swfdtf.audio.DspTestSupport.db;
import static de.swfdtf.audio.DspTestSupport.sine;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class P3SoundBlocksTest {

    private static final int FS = 48_000;

    private static float[] run(DspNode node, float[] in) {
        float[] out = new float[in.length];
        float[] block = new float[256];
        float[] result = new float[256];
        for (int at = 0; at < in.length; at += 256) {
            int n = Math.min(256, in.length - at);
            System.arraycopy(in, at, block, 0, n);
            node.process(block, result, n);
            System.arraycopy(result, 0, out, at, n);
        }
        return out;
    }

    private static float[] noise(int frames, long seed, float amp) {
        Random random = new Random(seed);
        float[] out = new float[frames];
        for (int i = 0; i < frames; i++) {
            out[i] = amp * (random.nextFloat() * 2 - 1);
        }
        return out;
    }

    @Test
    void convolutionStartsAtSampleZeroAndMatchesDirectForm() {
        float[] ir = noise(3000, 1, 0.05f);
        float[] in = noise(5000, 2, 0.5f);
        float[] out = new float[in.length];
        new ZeroLatencyConvolver(ir).process(in, out, in.length);
        for (int n = 0; n < in.length; n += 7) {
            double expected = 0;
            for (int k = 0; k <= Math.min(n, ir.length - 1); k++) {
                expected += ir[k] * in[n - k];
            }
            assertEquals(expected, out[n], 1e-3, "n=" + n);
        }
    }

    @Test
    void trueStereoRoomAnswersLeftInputOnTheRight() {
        float[] direct = {1};
        float[] cross = new float[200];
        cross[150] = 0.3f;
        float[] left = new float[400];
        float[] right = new float[400];
        left[0] = 1;
        new TrueStereoConvolver(direct, cross, new float[] {0}, direct).process(left, right, 400);
        assertEquals(1.0f, left[0], 1e-4);
        assertEquals(0.3f, right[150], 1e-4);
        assertEquals(0.0f, right[0], 1e-4);
    }

    @Test
    void frozenGrainsKeepSoundingWithoutClicks() {
        GrainCloud cloud = new GrainCloud(FS);
        run(cloud, sine(220, 0.5, FS, FS));
        cloud.setParameter(GrainCloud.FREEZE, 1);
        float[] out = run(cloud, new float[FS * 3]);
        double energy = 0;
        for (int i = FS * 2; i < out.length; i++) {
            energy += out[i] * out[i];
            assertTrue(Math.abs(out[i] - out[i - 1]) < 0.05f, "click at " + i);
        }
        assertTrue(Math.sqrt(energy / FS) > 0.05, "pad is silent");
    }

    @Test
    void longerBladesRingLower() {
        for (double length : new double[] {0.5, 1.0}) {
            float[] strike = KarplusStrong.strike(length, 1.0, 1.0, FS, 3);
            float[] window = java.util.Arrays.copyOfRange(strike, 4800, 4800 + 4096);
            double expected = KarplusStrong.frequencyFor(length);
            assertEquals(expected, PitchDetector.detect(window, FS, 100, 800), expected * 0.02);
        }
    }

    @Test
    void yinFindsVoicePitchWithoutOctaveErrors() {
        int wrong = 0;
        int total = 0;
        for (double hz = 100; hz <= 400; hz += 7) {
            float[] tone = sine(hz, 0.5, 2048, FS);
            float[] second = sine(2 * hz, 0.3, 2048, FS);
            for (int i = 0; i < tone.length; i++) {
                tone[i] += second[i];
            }
            total++;
            wrong += Math.abs(PitchDetector.detect(tone, FS, 70, 500) - hz) > hz * 0.02 ? 1 : 0;
        }
        assertTrue(wrong < total * 0.02, wrong + " of " + total);
    }

    @Test
    void regressionComparatorCatchesGainAndMissingReverb() {
        float[] reference = noise(FS / 2, 4, 0.3f);
        assertTrue(SpectralRegression.compare(reference, reference.clone(), FS).isEmpty());
        float[] louder = reference.clone();
        for (int i = 0; i < louder.length; i++) {
            louder[i] *= (float) Math.pow(10, 0.6 / 20);
        }
        assertTrue(!SpectralRegression.compare(reference, louder, FS).isEmpty());
        float[] dry = sine(440, 0.5, FS / 2, FS);
        java.util.Arrays.fill(dry, FS / 4, dry.length, 0);
        float[] wet = dry.clone();
        for (int i = FS / 4; i < wet.length; i++) {
            wet[i] = (float) (0.2 * Math.sin(i * 0.0576) * Math.exp(-(i - FS / 4) / 4000.0));
        }
        assertTrue(!SpectralRegression.compare(wet, dry, FS).isEmpty());
    }

    @Test
    void swingMovesOffbeatsToTheTripletGrid() {
        assertEquals(0.0, SwingQuantizer.beatOf(0, 66), 1e-12);
        assertEquals(1.0 / 3, SwingQuantizer.beatOf(1, 66), 1e-12);
        assertEquals(0.5, SwingQuantizer.beatOf(2, 66), 1e-12);
        assertEquals(0.25, SwingQuantizer.beatOf(1, 50), 1e-12);
        double[] a = {1, 2};
        double[] b = {1, 2};
        int[] va = {100, 100};
        int[] vb = {100, 100};
        SwingQuantizer.humanize(a, va, 0.01, 10, 5);
        SwingQuantizer.humanize(b, vb, 0.01, 10, 5);
        assertEquals(a[1], b[1]);
        assertEquals(va[1], vb[1]);
        assertTrue(a[0] != 1);
    }

    @Test
    void thunderArrivesTwoSecondsLate() {
        SoundDelayLine line = new SoundDelayLine(FS, 1000);
        line.setParameter(SoundDelayLine.DISTANCE, 686);
        float[] impulse = new float[FS * 3];
        impulse[0] = 1;
        float[] out = run(line, impulse);
        assertEquals(1.0f, out[FS * 2], 1e-3);
        assertEquals(0.0f, out[FS * 2 - 1], 1e-3);
    }

    @Test
    void missingFundamentalGetsHarmonicsMinus18Db() {
        float[] out = run(new VirtualBass(FS), sine(45, 0.5, FS * 2, FS));
        assertEquals(-18, db(amplitude(out, FS, FS * 2, 90, FS) / 0.5), 1.0);
        assertEquals(-18, db(amplitude(out, FS, FS * 2, 135, FS) / 0.5), 1.0);
        float[] mid = run(new VirtualBass(FS), sine(200, 0.5, FS * 2, FS));
        assertTrue(db(amplitude(mid, FS, FS * 2, 400, FS) / 0.5) < -50);
    }

    @Test
    void hardPannedSignalReachesTheOtherEarLaterAndDarker() {
        float[] left = new float[2000];
        float[] right = new float[2000];
        left[0] = 1;
        new Crossfeed(FS).process(left, right, 2000);
        for (int i = 0; i < 14; i++) {
            assertEquals(0.0f, right[i], 1e-6);
        }
        assertTrue(right[40] > 0);
        float[] tone = sine(6000, 0.5, FS, FS);
        float[] other = new float[FS];
        new Crossfeed(FS).process(tone, other, FS);
        assertTrue(db(amplitude(other, FS / 2, FS, 6000, FS) / 0.5) < -30);
    }

    @Test
    void handheldProfileRemovesDeepBassAndAddsHarmonics() {
        float[] left = sine(45, 0.5, FS * 2, FS);
        float[] right = left.clone();
        PlaybackProfile.HANDHELD_SPEAKER.create(FS).process(left, right, left.length);
        assertTrue(db(amplitude(left, FS, FS * 2, 45, FS) / 0.5) < -14);
        assertTrue(db(amplitude(left, FS, FS * 2, 135, FS) / 0.5) > -20);
        float[] tv = sine(1000, 0.9, FS, FS);
        PlaybackProfile.TV.create(FS).process(tv, tv.clone(), FS);
        assertTrue(amplitude(tv, FS / 2, FS, 1000, FS) < 0.75);
    }

    @Test
    void deEsserLowersSibilantsButNotVowels() {
        float[] ess = run(new DeEsser(FS), sine(8000, 0.5, FS, FS));
        assertEquals(-6, db(amplitude(ess, FS / 2, FS, 8000, FS) / 0.5), 0.7);
        float[] vowel = run(new DeEsser(FS), sine(300, 0.5, FS, FS));
        assertEquals(0, db(amplitude(vowel, FS / 2, FS, 300, FS) / 0.5), 0.1);
    }

    @Test
    void breathIsLoweredAndTheWordStartsIntact() {
        float[] in = sine(300, 0.004, FS, FS);
        float[] word = sine(300, 0.5, FS / 2, FS);
        System.arraycopy(word, 0, in, FS / 2, word.length);
        BreathGate gate = new BreathGate(FS);
        float[] out = run(gate, in);
        assertEquals(-15, db(amplitude(out, FS / 8, 3 * FS / 8, 300, FS) / 0.004), 0.5);
        int late = gate.latencyFrames();
        for (int i = FS / 2 + 40; i < FS / 2 + 400; i++) {
            assertEquals(in[i], out[i + late], 0.01);
        }
    }

    @Test
    void quieterCopyIsReportedAsDuplicate() {
        short[] sound = new short[8000];
        short[] quieter = new short[8000];
        short[] other = new short[8000];
        for (int i = 0; i < sound.length; i++) {
            double value = Math.sin(2 * Math.PI * 440 * i / 8000.0) * Math.exp(-i / 2000.0);
            sound[i] = (short) (20_000 * value);
            quieter[i] = (short) (14_160 * value);
            other[i] = (short) (20_000 * Math.sin(2 * Math.PI * 660 * i / 8000.0));
        }
        Map<String, AudioDecoder.DecodedAudio> files = new LinkedHashMap<>();
        files.put("a.wav", decode(sound));
        files.put("b.wav", decode(quieter));
        files.put("c.wav", decode(other));
        assertEquals(List.of(new AudioFingerprint.Duplicate("a.wav", "b.wav")), AudioFingerprint.duplicates(files));
    }

    private static AudioDecoder.DecodedAudio decode(short[] pcm) {
        try {
            return AudioDecoder.decodeWav(AudioDecoder.encodeWav(pcm, 1, 8000));
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    @Test
    void sCurveDuckingHasNoKinks() {
        AudioDuckingController ducking = new AudioDuckingController(0.2f, 3.0, 3.0);
        ducking.setSCurve(true);
        ducking.setVoiceActive(true);
        ducking.update(0.03);
        assertTrue(1.0f - ducking.getDuckMultiplier() < 0.001f);
        for (int i = 1; i < 50; i++) {
            ducking.update(0.03);
        }
        assertEquals(0.6f, ducking.getDuckMultiplier(), 0.01f);
        for (int i = 0; i < 60; i++) {
            ducking.update(0.03);
        }
        assertEquals(0.2f, ducking.getDuckMultiplier(), 1e-4f);
    }
}

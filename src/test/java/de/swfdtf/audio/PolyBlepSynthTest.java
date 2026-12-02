package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link PolyBlepSynth} ({@code #2042}).
 */
class PolyBlepSynthTest {

    private static final int SR = 44_100;
    private static final int FFT = 65_536;

    private static double[] magnitudeSpectrum(float[] x) {
        int n = x.length;
        double[] re = new double[n];
        double[] im = new double[n];
        for (int i = 0; i < n; i++) {
            double w = 0.35875 - 0.48829 * Math.cos(2 * Math.PI * i / (n - 1))
                    + 0.14128 * Math.cos(4 * Math.PI * i / (n - 1)) - 0.01168 * Math.cos(6 * Math.PI * i / (n - 1));
            re[i] = x[i] * w;
        }
        for (int i = 1, j = 0; i < n; i++) {
            int bit = n >> 1;
            for (; (j & bit) != 0; bit >>= 1) {
                j ^= bit;
            }
            j ^= bit;
            if (i < j) {
                double t = re[i];
                re[i] = re[j];
                re[j] = t;
            }
        }
        for (int len = 2; len <= n; len <<= 1) {
            double a = -2 * Math.PI / len;
            for (int i = 0; i < n; i += len) {
                for (int k = 0; k < len / 2; k++) {
                    double c = Math.cos(a * k);
                    double s = Math.sin(a * k);
                    int u = i + k;
                    int v = u + len / 2;
                    double tr = re[v] * c - im[v] * s;
                    double ti = re[v] * s + im[v] * c;
                    re[v] = re[u] - tr;
                    im[v] = im[u] - ti;
                    re[u] += tr;
                    im[u] += ti;
                }
            }
        }
        double[] m = new double[n / 2];
        for (int i = 0; i < m.length; i++) {
            m[i] = Math.hypot(re[i], im[i]);
        }
        return m;
    }

    /** Größtes Nicht-Harmonischen-Maximum relativ zum Grundton in dB. */
    private static double aliasLevelDb(float[] x, double f0) {
        double[] m = magnitudeSpectrum(x);
        double bin = (double) SR / FFT;
        int pk = (int) Math.round(f0 / bin);
        double peak = 0.0;
        for (int i = pk - 6; i <= pk + 6; i++) {
            peak = Math.max(peak, m[i]);
        }
        double worst = 0.0;
        for (int i = (int) (100 / bin); i < m.length; i++) {
            double f = i * bin;
            double h = f / f0;
            if (Math.abs(h - Math.round(h)) * f0 > 60.0) {
                worst = Math.max(worst, m[i]);
            }
        }
        return 20.0 * Math.log10(worst / peak);
    }

    private static float[] naiveSaw(double f0, int n) {
        float[] x = new float[n];
        double phase = 0.0;
        for (int i = 0; i < n; i++) {
            x[i] = (float) (2.0 * phase - 1.0);
            phase += f0 / SR;
            if (phase >= 1.0) {
                phase -= 1.0;
            }
        }
        return x;
    }

    /** Akzeptanz: Aliasing-Artefakte eines 4-kHz-Sägezahns liegen mindestens 50 dB unter dem Grundton. */
    @Test
    void aliasingOfFourKilohertzSawIsAtLeastFiftyDbBelowFundamental() {
        double f0 = 4000.0;
        double note = 69.0 + 12.0 * Math.log(f0 / 440.0) / Math.log(2.0);
        int midi = (int) Math.round(note);
        // Feinstimmung auf exakt 4000 Hz über die Tonhöhen-Hüllkurve (Sustain 1 = voller Hub)
        double fine = note - midi;
        PolyBlepSynth synth = new PolyBlepSynth(SR, 4);
        PolyBlepSynth.Patch open = PolyBlepSynth.Patch.open(PolyBlepSynth.Waveform.SAW);
        synth.setPatch(new PolyBlepSynth.Patch(PolyBlepSynth.Waveform.SAW, 0.5, open.filter1(), open.cutoff1Hz(),
                open.filter2(), open.cutoff2Hz(), 0.0, open.ampEnv(), open.filterEnv(), 0.0,
                new PolyBlepSynth.Dadsr(0, 0.0005, 0.001, 1.0, 0.01), fine));
        synth.noteOn(midi, 127);
        float[] all = new float[FFT + 8192];
        synth.render(all, 0, all.length);
        float[] x = java.util.Arrays.copyOfRange(all, 8192, 8192 + FFT);
        double poly = aliasLevelDb(x, f0);
        double naive = aliasLevelDb(naiveSaw(f0, FFT), f0);
        System.out.printf("#2042 Aliasing 4-kHz-Saege: PolyBLEP %.1f dB, naiv %.1f dB%n", poly, naive);
        assertTrue(naive > -40.0, "Messung muss naives Aliasing erkennen: " + naive);
        assertTrue(poly <= -50.0, "Aliasing " + poly + " dB");
    }

    @Test
    void allWaveformsAreFiniteBoundedAndAudible() {
        for (PolyBlepSynth.Waveform w : PolyBlepSynth.Waveform.values()) {
            PolyBlepSynth synth = new PolyBlepSynth(SR, 2);
            synth.setPatch(PolyBlepSynth.Patch.open(w));
            synth.noteOn(57, 100);
            float[] out = new float[SR / 2];
            synth.render(out, 0, out.length);
            double e = 0.0;
            for (float v : out) {
                assertTrue(Float.isFinite(v) && Math.abs(v) < 1.5f, w + " " + v);
                e += (double) v * v;
            }
            assertTrue(Math.sqrt(e / out.length) > 0.02, w + " zu leise");
        }
    }

    @Test
    void dualSvfLowpassRemovesHighFrequencies() {
        PolyBlepSynth.Patch open = PolyBlepSynth.Patch.open(PolyBlepSynth.Waveform.SAW);
        double bright = highBandEnergy(open);
        PolyBlepSynth.Patch dark = new PolyBlepSynth.Patch(PolyBlepSynth.Waveform.SAW, 0.5,
                PolyBlepSynth.FilterMode.LOWPASS, 600.0, PolyBlepSynth.FilterMode.LOWPASS, 600.0, 0.2,
                open.ampEnv(), open.filterEnv(), 0.0, open.pitchEnv(), 0.0);
        assertTrue(highBandEnergy(dark) < bright * 0.001, "Filter muss über 3 kHz um >30 dB dämpfen");
    }

    private static double highBandEnergy(PolyBlepSynth.Patch patch) {
        PolyBlepSynth synth = new PolyBlepSynth(SR, 1);
        synth.setPatch(patch);
        synth.noteOn(57, 127);
        float[] out = new float[SR / 2];
        synth.render(out, 0, out.length);
        return AudioDsp.computeGoertzelMagnitude(out, 4096, 16384, 3520.0f, SR)
                + AudioDsp.computeGoertzelMagnitude(out, 4096, 16384, 4400.0f, SR);
    }

    @Test
    void dadsrEnvelopeDelaysAttacksAndReleases() {
        PolyBlepSynth synth = new PolyBlepSynth(SR, 1);
        PolyBlepSynth.Patch open = PolyBlepSynth.Patch.open(PolyBlepSynth.Waveform.PULSE);
        synth.setPatch(new PolyBlepSynth.Patch(PolyBlepSynth.Waveform.PULSE, 0.5, open.filter1(),
                open.cutoff1Hz(), open.filter2(), open.cutoff2Hz(), 0.0,
                new PolyBlepSynth.Dadsr(0.050, 0.020, 0.050, 0.5, 0.100), open.filterEnv(), 0.0,
                open.pitchEnv(), 0.0));
        synth.noteOn(60, 127);
        float[] a = new float[SR / 10];
        synth.render(a, 0, a.length);
        double early = AudioDsp.computeRms(a, 0, SR / 100 * 4);       // 0..40 ms: Delay
        double sustain = AudioDsp.computeRms(a, SR / 10 - 441, 441);  // um 100 ms: Sustain
        assertTrue(early < 1.0e-6, "Delay: Stille, war " + early);
        assertTrue(sustain > 0.05);
        synth.noteOff(60);
        float[] r = new float[SR / 4];
        synth.render(r, 0, r.length);
        assertTrue(AudioDsp.computeRms(r, r.length - 441, 441) < 1.0e-6, "nach Release stumm");
        assertEquals(0, synth.activeVoices());
    }

    @Test
    void voiceStealingPrefersReleasedVoiceThenOldest() {
        PolyBlepSynth synth = new PolyBlepSynth(SR, 4);
        PolyBlepSynth.Patch open = PolyBlepSynth.Patch.open(PolyBlepSynth.Waveform.SAW);
        synth.setPatch(new PolyBlepSynth.Patch(PolyBlepSynth.Waveform.SAW, 0.5, open.filter1(), open.cutoff1Hz(),
                open.filter2(), open.cutoff2Hz(), 0.0, new PolyBlepSynth.Dadsr(0, 0.001, 0.01, 1.0, 2.0),
                open.filterEnv(), 0.0, open.pitchEnv(), 0.0));
        for (int n : new int[] {60, 62, 64, 66}) {
            synth.noteOn(n, 100);
        }
        float[] buf = new float[512];
        synth.render(buf, 0, buf.length);
        synth.noteOff(64);
        synth.render(buf, 0, buf.length);
        synth.noteOn(70, 100);
        assertEquals(4, synth.activeVoices());
        assertTrue(synth.isNoteHeld(60) && synth.isNoteHeld(62) && synth.isNoteHeld(66) && synth.isNoteHeld(70));
        synth.noteOn(72, 100);
        assertEquals(4, synth.activeVoices());
        assertFalse(synth.isNoteHeld(60), "älteste gehaltene Stimme wird übernommen");
        assertTrue(synth.isNoteHeld(72));
    }
}

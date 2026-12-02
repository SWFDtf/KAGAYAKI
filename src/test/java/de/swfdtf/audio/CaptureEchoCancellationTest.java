package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link CaptureResampler}, {@link NlmsEchoCanceller} und {@link CapturePipeline} ({@code #2048}).
 */
class CaptureEchoCancellationTest {

    private static final int FS = 48_000;

    /** Gefärbtes Spielaudio: Rauschen durch Ein-Pol-Tiefpass plus zwei Töne. */
    private static float[] gameAudio(int n, long seed) {
        Random rnd = new Random(seed);
        float[] x = new float[n];
        double lp = 0;
        for (int i = 0; i < n; i++) {
            lp = 0.8 * lp + 0.2 * rnd.nextGaussian();
            x[i] = (float) (0.35 * lp + 0.08 * Math.sin(2 * Math.PI * 440.0 * i / FS)
                    + 0.05 * Math.sin(2 * Math.PI * 1234.0 * i / FS));
        }
        return x;
    }

    /** Simulierter Lautsprecher-Raum-Mikrofon-Pfad: 5 ms Verzug, 10 ms exponentiell abklingende Impulsantwort. */
    private static float[] room(float[] speaker, long seed, double noiseDb) {
        Random rnd = new Random(seed);
        int delay = 240;
        int len = 480;
        double[] ir = new double[len];
        for (int k = 0; k < len; k++) {
            ir[k] = rnd.nextGaussian() * Math.exp(-k / 90.0);
        }
        ir[0] += 3.0;
        float[] mic = new float[speaker.length];
        double echoEnergy = 0;
        for (int n = 0; n < speaker.length; n++) {
            double acc = 0;
            for (int k = 0; k < len; k++) {
                int idx = n - delay - k;
                if (idx >= 0) {
                    acc += ir[k] * speaker[idx];
                }
            }
            mic[n] = (float) (0.4 * acc);
            echoEnergy += mic[n] * (double) mic[n];
        }
        double noiseRms = Math.sqrt(echoEnergy / speaker.length) * Math.pow(10.0, noiseDb / 20.0);
        for (int n = 0; n < mic.length; n++) {
            mic[n] += (float) (noiseRms * rnd.nextGaussian());
        }
        return mic;
    }

    @Test
    void erleReachesAtLeast22DbInSimulatedLoudspeakerFeedback() {
        int n = FS * 15;
        float[] ref = gameAudio(n, 1L);
        float[] mic = room(ref, 2L, -50.0);
        CapturePipeline pipe = new CapturePipeline(FS, 1024, 0.5);
        float[] out = new float[n];
        float[] block = new float[480];
        float[] refBlock = new float[480];
        float[] outBlock = new float[pipe.resampler().maxOutput(480)];
        int written = 0;
        for (int off = 0; off + 480 <= n; off += 480) {
            System.arraycopy(mic, off, block, 0, 480);
            System.arraycopy(ref, off, refBlock, 0, 480);
            pipe.feedReference(refBlock, 480);
            int m = pipe.process(block, 480, outBlock);
            System.arraycopy(outBlock, 0, out, written, m);
            written += m;
        }
        assertEquals(0, pipe.referenceUnderruns());
        // Der Resampler arbeitet nicht kausal verschoben: Ausgabe m entspricht Eingabe m (nur Vorlauf).
        double erle = NlmsEchoCanceller.erleDb(mic, out, written - 3 * FS, written);
        assertTrue(erle >= 22.0, "ERLE nur " + erle + " dB");
    }

    @Test
    void erleHoldsWhenMicrophoneRunsAt44100Hz() {
        int n = FS * 15;
        float[] ref = gameAudio(n, 3L);
        float[] mic48 = room(ref, 4L, -50.0);
        CaptureResampler down = new CaptureResampler(FS, 44_100);
        float[] mic441 = new float[down.maxOutput(n)];
        int m441 = down.process(mic48, n, mic441);
        CapturePipeline pipe = new CapturePipeline(44_100, 1536, 0.5);
        float[] out = new float[n];
        float[] outBlock = new float[pipe.resampler().maxOutput(441)];
        float[] block = new float[441];
        float[] refBlock = new float[480];
        int written = 0;
        int refPos = 0;
        for (int off = 0; off + 441 <= m441; off += 441) {
            System.arraycopy(mic441, off, block, 0, 441);
            if (refPos + 480 <= n) {
                System.arraycopy(ref, refPos, refBlock, 0, 480);
                pipe.feedReference(refBlock, 480);
                refPos += 480;
            }
            int m = pipe.process(block, 441, outBlock);
            System.arraycopy(outBlock, 0, out, written, m);
            written += m;
        }
        float[] micRef = new float[new CaptureResampler(44_100, FS).maxOutput(m441)];
        new CaptureResampler(44_100, FS).process(mic441, m441, micRef);
        double erle = NlmsEchoCanceller.erleDb(micRef, out, written - 3 * FS, written);
        assertTrue(erle >= 22.0, "ERLE (44,1 kHz) nur " + erle + " dB");
    }

    @Test
    void nearEndToneSurvivesAfterConvergence() {
        int n = FS * 10;
        float[] ref = gameAudio(n, 5L);
        float[] echo = room(ref, 6L, -60.0);
        NlmsEchoCanceller aec = new NlmsEchoCanceller(1024, 0.5, 1e-3);
        float[] out = new float[n];
        aec.process(echo, ref, out, n);
        double erleConverged = NlmsEchoCanceller.erleDb(echo, out, n - 2 * FS, n);
        assertTrue(erleConverged > 22.0);
        aec.setAdaptationEnabled(false);
        float[] near = DspTestSupport.sine(700.0, 0.1, FS, FS);
        float[] ref2 = gameAudio(FS, 7L);
        float[] mic2 = new float[FS];
        float[] echo2 = room(ref2, 6L, -60.0);
        for (int i = 0; i < FS; i++) {
            mic2[i] = echo2[i] + near[i];
        }
        // Referenzhistorie des Cancellers ist durch ref fortgesetzt; neuer Block startet mit dessen Historie.
        float[] out2 = new float[FS];
        aec.process(mic2, ref2, out2, FS);
        double a = DspTestSupport.amplitude(out2, FS / 2, FS / 2 + 48 * 400, 700.0, FS);
        assertEquals(0.1, a, 0.02, "Nahsprecher-Ton muss erhalten bleiben");
    }

    @Test
    void resamplerKeepsPassbandToneAndRejectsAliasingFrequency() {
        CaptureResampler up = new CaptureResampler(44_100, FS);
        int inLen = 44_100;
        float[] in = DspTestSupport.sine(1000.0, 0.5, inLen, 44_100.0);
        float[] out = new float[up.maxOutput(inLen)];
        int m = up.process(in, inLen, out);
        assertEquals(FS, m, 20);
        double amp = DspTestSupport.amplitude(out, 24_000, 24_000 + 48 * 100, 1000.0, FS);
        assertEquals(0.5, amp, 0.005);

        CaptureResampler down = new CaptureResampler(FS, 16_000);
        float[] hi = DspTestSupport.sine(12_000.0, 0.5, FS, FS);
        float[] lo = DspTestSupport.sine(3_000.0, 0.5, FS, FS);
        float[] o1 = new float[down.maxOutput(FS)];
        int m1 = down.process(hi, FS, o1);
        float[] o2 = new float[down.maxOutput(FS)];
        int m2 = new CaptureResampler(FS, 16_000).process(lo, FS, o2);
        assertEquals(16_000, m1, 20);
        assertEquals(16_000, m2, 20);
        double rms1 = 0;
        double rms2 = 0;
        for (int i = 8000; i < 12_000; i++) {
            rms1 += o1[i] * (double) o1[i];
            rms2 += o2[i] * (double) o2[i];
        }
        assertTrue(DspTestSupport.db(Math.sqrt(rms1 / rms2)) < -60.0, "Aliasing nicht unterdrückt");
        assertEquals(0.5, DspTestSupport.amplitude(o2, 8000, 8000 + 16 * 100, 3000.0, 16_000.0), 0.01);
    }
}

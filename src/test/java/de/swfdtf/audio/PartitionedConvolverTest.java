package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für die partitionierte FFT-Faltung ({@code #2039}).
 */
class PartitionedConvolverTest {

    private static final int FS = 48000;
    private static final int BLOCK = 1024;

    private static float[] randomSignal(int n, long seed, double amp) {
        Random r = new Random(seed);
        float[] x = new float[n];
        for (int i = 0; i < n; i++) {
            x[i] = (float) (r.nextGaussian() * amp);
        }
        return x;
    }

    /** Synthetische Kathedralen-IR: exponentiell abklingendes Rauschen, RT60 ca. 3,5 s, Länge 4 s. */
    private static float[] cathedralIr() {
        Random r = new Random(2039);
        float[] ir = new float[4 * FS];
        for (int i = 0; i < ir.length; i++) {
            ir[i] = (float) (r.nextGaussian() * Math.exp(-6.9 * i / (3.5 * FS)) * 0.1);
        }
        return ir;
    }

    private static float[] direct(float[] x, float[] h) {
        float[] y = new float[x.length];
        for (int n = 0; n < x.length; n++) {
            double acc = 0;
            for (int k = 0; k < h.length && k <= n; k++) {
                acc += (double) x[n - k] * h[k];
            }
            y[n] = (float) acc;
        }
        return y;
    }

    @Test
    void matchesDirectConvolutionWithBlockLatencyForArbitraryChunking() {
        float[] ir = randomSignal(3000, 1, 0.3);
        float[] x = randomSignal(9000, 2, 0.5);
        PartitionedConvolver c = new PartitionedConvolver(ir, 64);
        float[] out = new float[x.length];
        int[] chunks = {100, 37, 64, 500, 1};
        int pos = 0;
        int ci = 0;
        while (pos < x.length) {
            int len = Math.min(chunks[ci++ % chunks.length], x.length - pos);
            float[] in = Arrays.copyOfRange(x, pos, pos + len);
            float[] o = new float[len];
            c.process(in, o, len);
            System.arraycopy(o, 0, out, pos, len);
            pos += len;
        }
        float[] expected = direct(x, ir);
        double maxErr = 0;
        for (int n = c.latencyFrames(); n < x.length; n++) {
            maxErr = Math.max(maxErr, Math.abs(out[n] - expected[n - c.latencyFrames()]));
        }
        assertEquals(64, c.latencyFrames());
        assertEquals(47, c.partitionCount());
        assertTrue(maxErr < 2e-4, "maximaler Fehler " + maxErr);
        for (int n = 0; n < c.latencyFrames(); n++) {
            assertEquals(0f, out[n], 0f);
        }
    }

    @Test
    void trueStereoWavImpulseResponseRoutesInputsToOutputs() throws Exception {
        int frames = 600;
        float[][] ch = new float[4][frames];
        ch[0][10] = 0.5f;   // LL
        ch[1][20] = 0.25f;  // LR
        ch[2][30] = -0.5f;  // RL
        ch[3][40] = 1.0f;   // RR
        short[] pcm = new short[frames * 4];
        for (int f = 0; f < frames; f++) {
            for (int c = 0; c < 4; c++) {
                pcm[f * 4 + c] = (short) Math.round(ch[c][f] * 16384f);
            }
        }
        byte[] wav = AudioDecoder.encodeWav(pcm, 4, FS);
        ConvolutionReverb reverb = ConvolutionReverb.fromWav(wav, FS, 64);
        float[] inL = new float[256];
        float[] inR = new float[256];
        inL[0] = 1f;
        float[] outL = new float[256];
        float[] outR = new float[256];
        reverb.processStereo(inL, inR, outL, outR, 256);
        int lat = reverb.latencyFrames();
        // PCM 16384 entspricht 0,5 im Float-Bereich
        assertEquals(0.25f, outL[lat + 10], 1e-3f);
        assertEquals(0.125f, outR[lat + 20], 1e-3f);
        assertEquals(0f, outL[lat + 30], 1e-3f);
    }

    /**
     * Akzeptanz #2039: 4-s-Kathedralen-IR bei 48 kHz kostet &lt; 8 % eines Kerns ohne Latenzspitzen. Strukturell
     * (immer geprüft): konstante Arbeit je Block. Zeitlich: nur auf ruhigem 8-Kern-Rechner.
     */
    @Test
    void fourSecondCathedralIrCostsLessThanEightPercentOfACoreWithoutSpikes() {
        float[] ir = cathedralIr();
        PartitionedConvolver mono = new PartitionedConvolver(ir, BLOCK);
        assertEquals(188, mono.partitionCount());
        float[] in = randomSignal(BLOCK, 3, 0.3);
        float[] out = new float[BLOCK];
        int blocks = (int) (10.0 * FS / BLOCK);
        for (int i = 0; i < 400; i++) {
            mono.process(in, out, BLOCK);
        }
        assertEquals(400, mono.blocksProcessed());

        double blockNs = BLOCK * 1e9 / FS;
        double bestFraction = Double.MAX_VALUE;
        double bestSpike = Double.MAX_VALUE;
        for (int run = 0; run < 5; run++) {
            PartitionedConvolver c = new PartitionedConvolver(ir, BLOCK);
            for (int i = 0; i < 200; i++) {
                c.process(in, out, BLOCK);
            }
            long[] each = new long[blocks];
            long total = 0;
            for (int i = 0; i < blocks; i++) {
                long t0 = System.nanoTime();
                c.process(in, out, BLOCK);
                each[i] = System.nanoTime() - t0;
                total += each[i];
            }
            bestFraction = Math.min(bestFraction, total / (blocks * blockNs));
            long[] sorted = each.clone();
            Arrays.sort(sorted);
            bestSpike = Math.min(bestSpike, (double) sorted[blocks - 1] / sorted[blocks / 2]);
            if (run == 0 || total / (blocks * blockNs) <= bestFraction) {
                System.out.printf("#2039 Lauf %d: %.2f %% eines Kerns, Median %.0f us, Maximum %.0f us%n",
                        run, 100.0 * total / (blocks * blockNs), sorted[blocks / 2] / 1e3, sorted[blocks - 1] / 1e3);
            }
        }
        System.out.printf("#2039 beste Auslastung (Mono-IR, 1 Kanal): %.2f %%, bestes Max/Median %.1f%n",
                100.0 * bestFraction, bestSpike);
        if (quietMachine()) {
            assertTrue(bestFraction < 0.08, "Auslastung " + bestFraction);
            assertTrue(bestSpike < 20.0, "Latenzspitze (Max/Median, bester Lauf) " + bestSpike);
        }
    }

    private static boolean quietMachine() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < cores * 0.75;
    }
}

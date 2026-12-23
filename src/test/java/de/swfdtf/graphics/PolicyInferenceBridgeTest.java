package de.swfdtf.graphics;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link PolicyInferenceBridge} (Ziel {@code #1211}). */
class PolicyInferenceBridgeTest {

    private static final int[] LAYERS = {12, 32, 32, 4};

    private static float[][] randomWeights(long seed) {
        Random random = new Random(seed);
        int wCount = 0;
        int bCount = 0;
        for (int l = 1; l < LAYERS.length; l++) {
            wCount += LAYERS[l] * LAYERS[l - 1];
            bCount += LAYERS[l];
        }
        float[] w = new float[wCount];
        float[] b = new float[bCount];
        for (int i = 0; i < w.length; i++) {
            w[i] = (float) (random.nextGaussian() * 0.2);
        }
        for (int i = 0; i < b.length; i++) {
            b[i] = (float) (random.nextGaussian() * 0.05);
        }
        return new float[][] {w, b};
    }

    /** Unabhängige Referenzrechnung in doppelter Genauigkeit. */
    private static double[] reference(float[][] params, float[] obs) {
        double[] in = new double[obs.length];
        for (int i = 0; i < obs.length; i++) {
            in[i] = obs[i];
        }
        int wOff = 0;
        int bOff = 0;
        for (int l = 1; l < LAYERS.length; l++) {
            double[] out = new double[LAYERS[l]];
            for (int r = 0; r < LAYERS[l]; r++) {
                double s = params[1][bOff + r];
                for (int c = 0; c < LAYERS[l - 1]; c++) {
                    s += params[0][wOff + r * LAYERS[l - 1] + c] * in[c];
                }
                out[r] = l < LAYERS.length - 1 ? Math.max(0.0, s) : s;
            }
            wOff += LAYERS[l] * LAYERS[l - 1];
            bOff += LAYERS[l];
            in = out;
        }
        return in;
    }

    /** Ausgabe stimmt mit der Referenzrechnung überein. */
    @Test
    void inferenceMatchesReferenceComputation() {
        float[][] params = randomWeights(7L);
        PolicyInferenceBridge bridge = new PolicyInferenceBridge(LAYERS, params[0], params[1]);
        Random random = new Random(11);
        float[] obs = new float[12];
        float[] out = new float[4];
        for (int trial = 0; trial < 50; trial++) {
            for (int i = 0; i < obs.length; i++) {
                obs[i] = (float) random.nextGaussian();
            }
            bridge.infer(obs, out);
            double[] expected = reference(params, obs);
            for (int i = 0; i < out.length; i++) {
                assertEquals(expected[i], out[i], 1e-4, "Ausgabe " + i);
            }
        }
    }

    /** Gleiche Eingabe liefert bitgleiche Ausgabe, auch über zwei Instanzen. */
    @Test
    void inferenceIsDeterministic() {
        float[][] params = randomWeights(3L);
        PolicyInferenceBridge a = new PolicyInferenceBridge(LAYERS, params[0], params[1]);
        PolicyInferenceBridge b = new PolicyInferenceBridge(LAYERS, params[0], params[1]);
        float[] obs = new float[12];
        for (int i = 0; i < obs.length; i++) {
            obs[i] = i * 0.1f - 0.5f;
        }
        float[] first = new float[4];
        float[] second = new float[4];
        float[] other = new float[4];
        a.infer(obs, first);
        a.infer(obs, second);
        b.infer(obs, other);
        assertArrayEquals(first, second, 0f);
        assertArrayEquals(first, other, 0f);
    }

    /** Die Batch-Auswertung entspricht der Einzelauswertung je Agent. */
    @Test
    void batchMatchesSingleAgentInference() {
        float[][] params = randomWeights(5L);
        PolicyInferenceBridge bridge = new PolicyInferenceBridge(LAYERS, params[0], params[1]);
        float[] obs = new float[12 * 3];
        for (int i = 0; i < obs.length; i++) {
            obs[i] = (float) Math.sin(i);
        }
        float[] batch = new float[4 * 3];
        bridge.inferBatch(obs, 3, batch);
        for (int a = 0; a < 3; a++) {
            float[] single = new float[4];
            bridge.infer(Arrays.copyOfRange(obs, a * 12, a * 12 + 12), single);
            assertArrayEquals(single, Arrays.copyOfRange(batch, a * 4, a * 4 + 4), 0f);
        }
    }

    /** Falsche Gewichtslängen werden abgelehnt. */
    @Test
    void wrongWeightLengthIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new PolicyInferenceBridge(new int[] {2, 3}, new float[5], new float[3]));
    }

    /**
     * Zeitbudget: 16 Agenten unter 0,5 ms pro Tick (Median über 200 Ticks).
     * Wird nur ausgeführt, wenn mindestens acht Kerne vorliegen und die Last unter 3/4 der Kerne liegt.
     */
    @Test
    void sixteenAgentsStayUnderHalfMillisecondPerTick() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        Assumptions.assumeTrue(cores >= 8 && load >= 0 && load < 0.75 * cores,
                "Zeitmessung nur bei >= 8 Kernen und niedriger Last");
        float[][] params = randomWeights(9L);
        PolicyInferenceBridge bridge = new PolicyInferenceBridge(LAYERS, params[0], params[1]);
        float[] obs = new float[12 * 16];
        float[] out = new float[4 * 16];
        for (int i = 0; i < obs.length; i++) {
            obs[i] = (float) Math.cos(i * 0.01);
        }
        for (int warm = 0; warm < 50; warm++) {
            bridge.inferBatch(obs, 16, out);
        }
        long[] samples = new long[200];
        for (int tick = 0; tick < samples.length; tick++) {
            long start = System.nanoTime();
            bridge.inferBatch(obs, 16, out);
            samples[tick] = System.nanoTime() - start;
        }
        Arrays.sort(samples);
        double medianMs = samples[samples.length / 2] / 1_000_000.0;
        assertTrue(medianMs < 0.5, "Median " + medianMs + " ms pro Tick");
    }
}

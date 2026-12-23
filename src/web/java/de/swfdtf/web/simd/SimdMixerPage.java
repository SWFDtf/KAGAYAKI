package de.swfdtf.web.simd;

import org.teavm.jso.JSBody;

/** Testseite zu {@code #5518}: Vergleich mit einer skalaren Referenz und Zeitmessung mit 64 Stimmen. */
public final class SimdMixerPage {

    private static final int FRAMES = 480;
    private static final int VOICES = 64;
    private static final int SOURCE = 4800;

    private SimdMixerPage() {
    }

    /**
     * Misst und vermerkt das Ergebnis an {@code document.body}.
     *
     * @param args unbenutzt
     */
    public static void main(String[] args) {
        WebSimdMixer mixer = new WebSimdMixer(FRAMES, VOICES);
        float[][] samples = new float[VOICES][SOURCE];
        double[] rate = new double[VOICES];
        for (int v = 0; v < VOICES; v++) {
            for (int i = 0; i < SOURCE; i++) {
                samples[v][i] = (float) Math.sin(2 * Math.PI * (v + 1) * i / SOURCE);
            }
            rate[v] = 0.5 + v / 48.0;
            mixer.addVoice(samples[v], rate[v], 1f / VOICES, v / 32f - 1);
        }
        double[] position = new double[VOICES];
        double worst = 0;
        double peak = 0;
        for (int block = 0; block < 50; block++) {
            mixer.mix();
            float[] left = new float[FRAMES];
            float[] right = new float[FRAMES];
            for (int v = 0; v < VOICES; v++) {
                double angle = (v / 32f - 1 + 1) * Math.PI / 4;
                for (int i = 0; i < FRAMES; i++) {
                    double p = position[v] + i * rate[v];
                    int base = (int) p;
                    float a = samples[v][base % SOURCE];
                    float b = samples[v][(base + 1) % SOURCE];
                    double s = (a + (b - a) * (p - base)) / VOICES;
                    left[i] += (float) (s * Math.cos(angle));
                    right[i] += (float) (s * Math.sin(angle));
                }
                position[v] = (position[v] + FRAMES * rate[v]) % SOURCE;
            }
            for (int i = 0; i < FRAMES; i++) {
                worst = Math.max(worst, Math.abs(left[i] - mixer.output(0, i)));
                worst = Math.max(worst, Math.abs(right[i] - mixer.output(1, i)));
                peak = Math.max(peak, Math.abs(left[i]));
            }
        }
        for (int i = 0; i < 2000; i++) {
            mixer.mix();
        }
        // Timer sind in Browsern vergröbert: in Stapeln messen und je Stapel mitteln.
        double best = Double.MAX_VALUE;
        double slowest = 0;
        double total = 0;
        for (int batch = 0; batch < 20; batch++) {
            double before = now();
            for (int i = 0; i < 500; i++) {
                mixer.mix();
            }
            double perBlock = (now() - before) / 500;
            best = Math.min(best, perBlock);
            slowest = Math.max(slowest, perBlock);
            total += perBlock;
        }
        publish(worst, peak, total / 20, best, slowest);
    }

    @JSBody(script = "return performance.now();")
    private static native double now();

    @JSBody(params = {"error", "peak", "mean", "best", "slowest"}, script = """
            document.body.dataset.result = JSON.stringify(
              { error: error, peak: peak, mean: mean, best: best, slowest: slowest });""")
    private static native void publish(double error, double peak, double mean, double best, double slowest);
}

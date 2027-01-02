package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4869}: Kieferöffnung aus {@link JawFromAudio} korreliert mit der RMS-Lautstärke
 * mit Pearson {@code r > 0.8}.
 */
class JawFromAudioTest {

    private static double pearson(float[] a, float[] b) {
        double meanA = 0.0;
        double meanB = 0.0;
        int n = a.length;
        for (int i = 0; i < n; i++) {
            meanA += a[i];
            meanB += b[i];
        }
        meanA /= n;
        meanB /= n;
        double num = 0.0;
        double denA = 0.0;
        double denB = 0.0;
        for (int i = 0; i < n; i++) {
            double da = a[i] - meanA;
            double db = b[i] - meanB;
            num += da * db;
            denA += da * da;
            denB += db * db;
        }
        return num / Math.sqrt(denA * denB);
    }

    @Test
    void jawOpeningCorrelatesWithVolumeAbovePointEight() {
        int sampleRate = 16_000;
        int hop = 320;
        int frames = 60;
        float[] pcm = new float[hop * frames];
        for (int f = 0; f < frames; f++) {
            // Sprachähnliche Silben-Hüllkurve mit Pausen und lauten Vokalen
            float env = (f % 10 < 2)
                    ? 0.01f
                    : (0.08f + 0.32f * (float) (0.5 + 0.5 * Math.sin(2.0 * Math.PI * f / 12.0)));
            for (int i = 0; i < hop; i++) {
                int idx = f * hop + i;
                double t = idx / (double) sampleRate;
                pcm[idx] = env * (float) (Math.sin(2.0 * Math.PI * 220.0 * t)
                        + 0.4 * Math.sin(2.0 * Math.PI * 600.0 * t));
            }
        }

        JawFromAudio analyzer = new JawFromAudio();
        float[] rmsCurve = new float[frames];
        float[] jawCurve = new float[frames];
        float dt = hop / (float) sampleRate;
        for (int f = 0; f < frames; f++) {
            rmsCurve[f] = JawFromAudio.computeRms(pcm, f * hop, hop);
            jawCurve[f] = analyzer.update(pcm, f * hop, hop, dt);
        }

        double r = pearson(rmsCurve, jawCurve);
        System.out.printf("JawFromAudio Pearson r = %.4f%n", r);
        assertTrue(r > 0.8, "Korrelation r war " + r + " (Limit > 0.8)");
        assertTrue(analyzer.jawAngleRad() >= 0f);
    }
}

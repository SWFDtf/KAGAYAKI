package de.swfdtf.audio;

/**
 * Verschiebt die Klangfarbe einer Stimme bei gleicher Grundfrequenz ({@code #2110}): Die spektrale
 * Einhüllende wird über das Cepstrum abgetrennt und gestreckt oder gestaucht, die Obertöne bleiben
 * an ihrem Platz.
 */
public final class FormantShifter {

    private static final int SIZE = 2048;
    private static final int HOP = 512;
    private static final int ITERATIONS = 12;

    private FormantShifter() {
    }

    /**
     * Glatte Kurve über den Spitzen des Spektrums (iteriertes Cepstrum-Liftering).
     */
    private static void trueEnvelope(double[] re, double[] im, double[] envelope, double[] scratch, int lifter) {
        double[] magnitude = new double[SIZE];
        for (int k = 0; k < SIZE; k++) {
            magnitude[k] = Math.log(Math.hypot(re[k], im[k]) + 1e-9);
            envelope[k] = magnitude[k];
        }
        for (int round = 0; round < ITERATIONS; round++) {
            if (round > 0) {
                for (int k = 0; k < SIZE; k++) {
                    envelope[k] = Math.max(envelope[k], magnitude[k]);
                }
            }
            java.util.Arrays.fill(scratch, 0);
            AudioDsp.fftInPlace(envelope, scratch);
            for (int q = 0; q < SIZE; q++) {
                envelope[q] = q <= lifter || q >= SIZE - lifter ? envelope[q] / SIZE : 0;
            }
            java.util.Arrays.fill(scratch, 0);
            AudioDsp.fftInPlace(envelope, scratch);
        }
    }

    /**
     * Verschiebt die Formanten.
     *
     * @param in         Monosignal
     * @param sampleRate Abtastrate in Hz
     * @param factor     Faktor der Formantfrequenzen, etwa 0,85 für -15 %
     * @return Signal gleicher Länge
     */
    public static float[] shift(float[] in, int sampleRate, double factor) {
        if (!(factor >= 0.5 && factor <= 2.0)) {
            throw new IllegalArgumentException("factor must be between 0.5 and 2");
        }
        float[] out = new float[in.length];
        double[] window = new double[SIZE];
        for (int i = 0; i < SIZE; i++) {
            window[i] = 0.5 - 0.5 * Math.cos(2 * Math.PI * i / SIZE);
        }
        // Alles unterhalb der Periodendauer (bis 350 Hz Grundfrequenz) zählt zur Einhüllenden.
        int lifter = sampleRate / 350;
        double[] re = new double[SIZE];
        double[] im = new double[SIZE];
        double[] envelope = new double[SIZE];
        double[] unused = new double[SIZE];
        for (int start = HOP - SIZE; start < in.length; start += HOP) {
            for (int i = 0; i < SIZE; i++) {
                int at = start + i;
                re[i] = at >= 0 && at < in.length ? in[at] * window[i] : 0;
                im[i] = 0;
            }
            AudioDsp.fftInPlace(re, im);
            trueEnvelope(re, im, envelope, unused, lifter);
            for (int k = 0; k <= SIZE / 2; k++) {
                double from = Math.min(SIZE / 2.0, k / factor);
                int low = (int) from;
                int high = Math.min(SIZE / 2, low + 1);
                double warped = envelope[low] + (envelope[high] - envelope[low]) * (from - low);
                double gain = Math.exp(Math.clamp(warped - envelope[k], -4, 4));
                re[k] *= gain;
                im[k] *= gain;
                if (k > 0 && k < SIZE / 2) {
                    re[SIZE - k] *= gain;
                    im[SIZE - k] *= gain;
                }
            }
            for (int k = 0; k < SIZE; k++) {
                im[k] = -im[k];
            }
            AudioDsp.fftInPlace(re, im);
            for (int i = 0; i < SIZE; i++) {
                int at = start + i;
                if (at >= 0 && at < out.length) {
                    // Hann-Fenster im Quadrat summiert sich bei 75 % Überlappung zu 1,5.
                    out[at] += (float) (re[i] / SIZE * window[i] / 1.5);
                }
            }
        }
        return out;
    }
}

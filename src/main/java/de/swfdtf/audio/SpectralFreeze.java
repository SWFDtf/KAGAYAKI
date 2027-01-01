package de.swfdtf.audio;

/**
 * Phase-Vocoder-Freeze ({@code #2115}): hält die Magnituden eines Ausschnitts und führt die Phasen mit den
 * gemessenen Frequenzen der Spitzen weiter. Die Nachbarn einer Spitze bleiben zu ihr phasenstarr, damit nichts
 * verschmiert.
 */
public final class SpectralFreeze {

    private static final int SIZE = 2048;
    private static final int HOP = SIZE / 4;

    private SpectralFreeze() {
    }

    /**
     * Friert den Klang an einer Stelle ein.
     *
     * @param input  Mono-Signal
     * @param at     Frame, an dem eingefroren wird ({@code >= SIZE + HOP})
     * @param length Länge des gehaltenen Klangs
     * @return gehaltener Klang
     */
    public static float[] freeze(float[] input, int at, int length) {
        double[][] now = spectrum(input, at - SIZE);
        double[][] before = spectrum(input, at - SIZE - HOP);
        int bins = SIZE / 2 + 1;
        double[] magnitude = new double[bins];
        double[] phase = new double[bins];
        for (int k = 0; k < bins; k++) {
            magnitude[k] = Math.hypot(now[0][k], now[1][k]);
            phase[k] = Math.atan2(now[1][k], now[0][k]);
        }
        int[] peakOf = nearestPeaks(magnitude);
        double[] advance = new double[bins];
        for (int k = 0; k < bins; k++) {
            double expected = 2 * Math.PI * k * HOP / SIZE;
            double delta = phase[k] - Math.atan2(before[1][k], before[0][k]) - expected;
            advance[k] = expected + delta - 2 * Math.PI * Math.round(delta / (2 * Math.PI));
        }
        float[] out = new float[length];
        double[] window = window();
        for (int frame = 0, start = -SIZE + HOP; start < length; frame++, start += HOP) {
            double[] re = new double[SIZE];
            double[] im = new double[SIZE];
            for (int k = 0; k < bins; k++) {
                int p = peakOf[k];
                double angle = phase[k] + frame * advance[p];
                re[k] = magnitude[k] * Math.cos(angle);
                im[k] = magnitude[k] * Math.sin(angle);
                if (k > 0 && k < SIZE / 2) {
                    re[SIZE - k] = re[k];
                    im[SIZE - k] = -im[k];
                }
            }
            // Inverse FFT über die konjugierte Vorwärts-FFT.
            for (int i = 0; i < SIZE; i++) {
                im[i] = -im[i];
            }
            AudioDsp.fftInPlace(re, im);
            for (int i = 0; i < SIZE; i++) {
                int n = start + i;
                if (n >= 0 && n < length) {
                    // Hann² mit Vierfach-Überlappung summiert zu 1,5.
                    out[n] += (float) (re[i] / SIZE * window[i] / 1.5);
                }
            }
        }
        return out;
    }

    private static int[] nearestPeaks(double[] magnitude) {
        int[] peakOf = new int[magnitude.length];
        int last = -1;
        for (int k = 0; k < magnitude.length; k++) {
            boolean peak = (k == 0 || magnitude[k] > magnitude[k - 1])
                    && (k == magnitude.length - 1 || magnitude[k] >= magnitude[k + 1]);
            if (peak) {
                for (int i = last + 1; i <= k; i++) {
                    peakOf[i] = last >= 0 && i - last < k - i ? last : k;
                }
                last = k;
            }
        }
        for (int i = last + 1; i < magnitude.length; i++) {
            peakOf[i] = Math.max(last, 0);
        }
        return peakOf;
    }

    private static double[] window() {
        double[] window = new double[SIZE];
        for (int i = 0; i < SIZE; i++) {
            window[i] = 0.5 - 0.5 * Math.cos(2 * Math.PI * i / SIZE);
        }
        return window;
    }

    private static double[][] spectrum(float[] input, int start) {
        double[] re = new double[SIZE];
        double[] im = new double[SIZE];
        double[] window = window();
        for (int i = 0; i < SIZE; i++) {
            re[i] = input[start + i] * window[i];
        }
        AudioDsp.fftInPlace(re, im);
        return new double[][] {re, im};
    }
}

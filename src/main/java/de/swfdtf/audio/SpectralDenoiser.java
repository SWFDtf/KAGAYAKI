package de.swfdtf.audio;

/**
 * Wiener-Filter im Kurzzeitspektrum gegen stationäres Rauschen ({@code #2084}). Das Rauschprofil
 * wird aus einem Abschnitt ohne Sprache gelernt.
 */
public final class SpectralDenoiser {

    private static final int SIZE = 512;
    private static final int HOP = 128;
    private static final double SMOOTHING = 0.98;
    private static final double FLOOR = 0.06;
    private static final double OVERESTIMATE = 1.5;

    private final double[] window = new double[SIZE];
    private final double[] noise = new double[SIZE];

    /** Erzeugt den Filter ohne Rauschprofil (lässt alles durch). */
    public SpectralDenoiser() {
        for (int i = 0; i < SIZE; i++) {
            window[i] = Math.sqrt(0.5 - 0.5 * Math.cos(2 * Math.PI * i / SIZE));
        }
    }

    /**
     * Lernt das Rauschprofil.
     *
     * @param noiseOnly mindestens 512 Samples ohne Nutzsignal
     */
    public void learnNoise(float[] noiseOnly) {
        if (noiseOnly.length < SIZE) {
            throw new IllegalArgumentException("need at least " + SIZE + " samples");
        }
        java.util.Arrays.fill(noise, 0);
        double[] re = new double[SIZE];
        double[] im = new double[SIZE];
        int blocks = 0;
        for (int start = 0; start + SIZE <= noiseOnly.length; start += HOP, blocks++) {
            transform(noiseOnly, start, re, im);
            for (int k = 0; k < SIZE; k++) {
                noise[k] += re[k] * re[k] + im[k] * im[k];
            }
        }
        for (int k = 0; k < SIZE; k++) {
            noise[k] /= blocks;
        }
    }

    private void transform(float[] in, int start, double[] re, double[] im) {
        for (int i = 0; i < SIZE; i++) {
            int at = start + i;
            re[i] = at >= 0 && at < in.length ? in[at] * window[i] : 0;
            im[i] = 0;
        }
        AudioDsp.fftInPlace(re, im);
    }

    /**
     * Entrauscht ein Signal.
     *
     * @param in Monosignal
     * @return gefiltertes Signal gleicher Länge
     */
    public float[] process(float[] in) {
        float[] out = new float[in.length];
        double[] re = new double[SIZE];
        double[] im = new double[SIZE];
        double[] previous = new double[SIZE];
        for (int start = HOP - SIZE; start < in.length; start += HOP) {
            transform(in, start, re, im);
            for (int k = 0; k < SIZE; k++) {
                double power = re[k] * re[k] + im[k] * im[k];
                double reference = OVERESTIMATE * noise[k] + 1e-12;
                double posterior = power / reference;
                // Entscheidungsgerichtete Schätzung (Ephraim/Malah) gegen "Musical Noise".
                double prior = SMOOTHING * previous[k] + (1 - SMOOTHING) * Math.max(0, posterior - 1);
                double gain = noise[k] == 0 ? 1 : Math.max(FLOOR, prior / (1 + prior));
                previous[k] = gain * gain * posterior;
                re[k] *= gain;
                im[k] *= -gain;
            }
            // Rücktransformation über die konjugierte FFT.
            AudioDsp.fftInPlace(re, im);
            for (int i = 0; i < SIZE; i++) {
                int at = start + i;
                if (at >= 0 && at < out.length) {
                    out[at] += (float) (re[i] / SIZE * window[i] * HOP * 2 / SIZE);
                }
            }
        }
        return out;
    }
}

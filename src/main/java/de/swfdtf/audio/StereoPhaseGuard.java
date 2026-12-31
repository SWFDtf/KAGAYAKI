package de.swfdtf.audio;

/**
 * Stereo-Verbreiterung mit Phasenschutz ({@code #2142}): drei Bänder (bis 200 Hz, bis 4 kHz, darüber) werden
 * getrennt verbreitert; fällt die Korrelation eines Bands unter -0,2, wird sein Seitensignal zurückgeregelt.
 */
public final class StereoPhaseGuard {

    private static final float LIMIT = -0.2f;

    private final AudioDsp.BiquadFilter[][] lows = new AudioDsp.BiquadFilter[2][2];
    private final AudioDsp.BiquadFilter[][] mids = new AudioDsp.BiquadFilter[2][2];
    private final double[][] sums = new double[3][3];
    private final float[] guard = {1, 1, 1};
    private final double smoothing;
    private float width = 1;

    /**
     * Erzeugt den Prozessor.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public StereoPhaseGuard(float sampleRate) {
        for (int c = 0; c < 2; c++) {
            lows[c][0] = AudioDsp.BiquadFilter.createLowpass(sampleRate, 200.0f, 0.5f);
            mids[c][0] = AudioDsp.BiquadFilter.createLowpass(sampleRate, 4000.0f, 0.5f);
        }
        smoothing = Math.exp(-1.0 / (0.05 * sampleRate));
    }

    /**
     * Setzt die Breite.
     *
     * @param value {@code 0} mono, {@code 1} unverändert, größer breiter (höchstens 3)
     */
    public void setWidth(float value) {
        width = Math.clamp(value, 0, 3);
    }

    /**
     * Verarbeitet einen Block an Ort und Stelle.
     *
     * @param left   linker Kanal
     * @param right  rechter Kanal
     * @param frames Anzahl Frames
     */
    public void process(float[] left, float[] right, int frames) {
        float[] l = new float[3];
        float[] r = new float[3];
        for (int i = 0; i < frames; i++) {
            split(0, left[i], l);
            split(1, right[i], r);
            float outLeft = 0;
            float outRight = 0;
            for (int band = 0; band < 3; band++) {
                double[] s = sums[band];
                s[0] = smoothing * s[0] + (1 - smoothing) * l[band] * r[band];
                s[1] = smoothing * s[1] + (1 - smoothing) * l[band] * l[band];
                s[2] = smoothing * s[2] + (1 - smoothing) * r[band] * r[band];
                float mid = (l[band] + r[band]) / 2;
                float side = (l[band] - r[band]) / 2 * width;
                double power = Math.sqrt(s[1] * s[2]);
                double correlation = power > 1e-9 ? s[0] / power : 1;
                float wanted = correlation < LIMIT ? 0.15f : 1;
                guard[band] += (wanted - guard[band]) * 0.001f;
                // Gegenphasiges hat keine Mitte: ein Teil der Seite wandert dorthin, statt zu verschwinden.
                float folded = (1 - guard[band]) * side;
                outLeft += mid + folded + guard[band] * side;
                outRight += mid + folded - guard[band] * side;
            }
            left[i] = outLeft;
            right[i] = outRight;
        }
    }

    // Die Bänder ergeben zusammen wieder genau das Eingangssignal.
    private void split(int channel, float x, float[] bands) {
        bands[0] = lows[channel][0].processSample(x);
        float below = mids[channel][0].processSample(x);
        bands[1] = below - bands[0];
        bands[2] = x - below;
    }

    /**
     * Korrelation eines Bands.
     *
     * @param band {@code 0..2}
     * @return {@code -1..1}
     */
    public double correlation(int band) {
        double power = Math.sqrt(sums[band][1] * sums[band][2]);
        return power > 1e-9 ? sums[band][0] / power : 1;
    }
}

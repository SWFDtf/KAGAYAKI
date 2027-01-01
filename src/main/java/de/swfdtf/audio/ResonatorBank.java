package de.swfdtf.audio;

/**
 * 32 abstimmbare Resonator-Kämme ({@code #2115}); Eingang und Ausgang dürfen derselbe Puffer sein. Parameter
 * {@value #FEEDBACK}: Rückkopplung {@code 0..0.99}.
 */
public final class ResonatorBank implements DspNode {

    /** Parameter: Rückkopplung. */
    public static final int FEEDBACK = 0;
    /** Zahl der Bänder. */
    public static final int BANDS = 32;

    private final float sampleRate;
    private final float[][] lines = new float[BANDS][];
    private final int[] positions = new int[BANDS];
    private float feedback = 0.95f;

    /**
     * Erzeugt die Bank, gestimmt auf Halbtöne ab 110 Hz.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public ResonatorBank(float sampleRate) {
        this.sampleRate = sampleRate;
        for (int band = 0; band < BANDS; band++) {
            tune(band, (float) (110 * Math.pow(2, band / 12.0)));
        }
    }

    /**
     * Stimmt ein Band.
     *
     * @param band {@code 0..31}
     * @param hz   Grundfrequenz
     */
    public void tune(int band, float hz) {
        lines[band] = new float[Math.max(1, Math.round(sampleRate / hz))];
        positions[band] = 0;
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        float norm = (1 - feedback) / (float) Math.sqrt(BANDS);
        for (int i = 0; i < frames; i++) {
            float x = input[i];
            float sum = 0;
            for (int band = 0; band < BANDS; band++) {
                float[] line = lines[band];
                float y = x + feedback * line[positions[band]];
                line[positions[band]] = y;
                positions[band] = (positions[band] + 1) % line.length;
                sum += y;
            }
            output[i] = sum * norm;
        }
    }

    @Override
    public void setParameter(int paramId, float value) {
        if (paramId == FEEDBACK) {
            feedback = Math.clamp(value, 0, 0.99f);
        }
    }

    @Override
    public float getParameter(int paramId) {
        return paramId == FEEDBACK ? feedback : Float.NaN;
    }
}

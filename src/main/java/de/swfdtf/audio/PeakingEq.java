package de.swfdtf.audio;

/**
 * Parametrischer Glockenfilter (RBJ-Cookbook) mit live änderbarer Frequenz, Verstärkung und Güte; Grundlage der
 * Knoten im Bode-Plot ({@code #2131}).
 */
public final class PeakingEq implements DspNode {

    /** Parameter: Mittenfrequenz in Hz. */
    public static final int FREQUENCY = 0;
    /** Parameter: Verstärkung in dB. */
    public static final int GAIN_DB = 1;
    /** Parameter: Güte. */
    public static final int Q = 2;

    private final float sampleRate;
    private float frequency;
    private float gainDb;
    private float q;
    private double[] coefficients;
    private double z1;
    private double z2;

    /**
     * Erzeugt den Filter.
     *
     * @param sampleRate Abtastrate in Hz
     * @param frequency  Mittenfrequenz
     * @param gainDb     Anhebung oder Absenkung
     * @param q          Güte
     */
    public PeakingEq(float sampleRate, float frequency, float gainDb, float q) {
        this.sampleRate = sampleRate;
        this.frequency = frequency;
        this.gainDb = gainDb;
        this.q = q;
        update();
    }

    private void update() {
        double a = Math.pow(10, gainDb / 40.0);
        double w = 2 * Math.PI * frequency / sampleRate;
        double alpha = Math.sin(w) / (2 * q);
        double a0 = 1 + alpha / a;
        double b1 = -2 * Math.cos(w) / a0;
        coefficients = new double[] {(1 + alpha * a) / a0, b1, (1 - alpha * a) / a0, b1, (1 - alpha / a) / a0};
    }

    /**
     * Aktuelle Koeffizienten.
     *
     * @return {@code b0, b1, b2, a1, a2}
     */
    public double[] coefficients() {
        return coefficients.clone();
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        double[] c = coefficients;
        for (int i = 0; i < frames; i++) {
            double x = input[i];
            double y = c[0] * x + z1;
            z1 = c[1] * x - c[3] * y + z2;
            z2 = c[2] * x - c[4] * y;
            output[i] = (float) y;
        }
    }

    @Override
    public void setParameter(int paramId, float value) {
        switch (paramId) {
            case FREQUENCY -> frequency = Math.clamp(value, 20, sampleRate * 0.45f);
            case GAIN_DB -> gainDb = Math.clamp(value, -24, 24);
            case Q -> q = Math.clamp(value, 0.1f, 30);
            default -> {
                return;
            }
        }
        update();
    }

    @Override
    public float getParameter(int paramId) {
        return switch (paramId) {
            case FREQUENCY -> frequency;
            case GAIN_DB -> gainDb;
            case Q -> q;
            default -> Float.NaN;
        };
    }
}

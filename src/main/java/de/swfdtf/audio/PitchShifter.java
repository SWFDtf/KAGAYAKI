package de.swfdtf.audio;

/**
 * Längenerhaltender Echtzeit-Tonhöhenverschieber um ±12 Halbtöne ({@code #2064}) nach dem
 * WSOLA-Prinzip: Ein Lesezeiger läuft mit dem Tonhöhenverhältnis durch einen Ringpuffer und springt,
 * sobald er seinen Arbeitsbereich verlässt, an die ähnlichste Stelle (Kreuzkorrelation mit
 * Sub-Sample-Verfeinerung), mit kurzer Überblendung. Allokationsfrei.
 */
public final class PitchShifter implements DspNode {

    /** Parameter-ID für die Verschiebung in Halbtönen. */
    public static final int PARAM_SEMITONES = 0;

    private static final int SIZE = 8192;
    private static final int WINDOW = 512;
    private static final int FADE = 256;
    private static final int MIN_JUMP = 240;
    private static final int MAX_JUMP = 1200;

    private final float[] ring = new float[SIZE];
    private final double[] scores = new double[MAX_JUMP - MIN_JUMP + 1];
    private float semitones;
    private double ratio = 1.0;
    private long written;
    private double read;
    private double oldRead;
    private int fadeLeft;

    /**
     * Erzeugt den Verschieber.
     *
     * @param semitones Verschiebung in Halbtönen (-12 bis 12)
     */
    public PitchShifter(float semitones) {
        setParameter(PARAM_SEMITONES, semitones);
        read = -(FADE + 4 + MAX_JUMP);
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        for (int i = 0; i < frames; i++) {
            ring[(int) (written & (SIZE - 1))] = input[i];
            written++;
            if (fadeLeft == 0) {
                jumpIfNeeded();
            }
            double y = at(read);
            if (fadeLeft > 0) {
                double w = (double) fadeLeft / FADE;
                y = y * (1 - w) + at(oldRead) * w;
                oldRead += ratio;
                fadeLeft--;
            }
            read += ratio;
            output[i] = (float) y;
        }
    }

    private void jumpIfNeeded() {
        double delay = written - read;
        double minDelay = FADE * Math.max(ratio - 1, 0) + 4;
        boolean back = delay < minDelay;
        if (!back && delay <= minDelay + 2 * MAX_JUMP) {
            return;
        }
        // Zurück (mehr Verzögerung) beim Hochstimmen, vorwärts beim Tiefstimmen.
        int sign = back ? -1 : 1;
        long base = (long) Math.floor(read);
        int best = 0;
        for (int j = MIN_JUMP; j <= MAX_JUMP; j++) {
            double dot = 0;
            double energy = 1e-12;
            for (int k = 0; k < WINDOW; k++) {
                float a = ring[(int) ((base - k) & (SIZE - 1))];
                float b = ring[(int) ((base + (long) sign * j - k) & (SIZE - 1))];
                dot += a * b;
                energy += b * b;
            }
            scores[j - MIN_JUMP] = dot / Math.sqrt(energy);
            if (scores[j - MIN_JUMP] > scores[best]) {
                best = j - MIN_JUMP;
            }
        }
        double jump = MIN_JUMP + best;
        if (best > 0 && best < scores.length - 1) {
            double l = scores[best - 1];
            double r = scores[best + 1];
            double curve = l - 2 * scores[best] + r;
            if (curve < 0) {
                jump += 0.5 * (l - r) / curve;
            }
        }
        oldRead = read;
        read += sign * jump;
        fadeLeft = FADE;
    }

    private double at(double position) {
        double wrapped = position % SIZE;
        return LagrangeResampler.sample(ring, wrapped < 0 ? wrapped + SIZE : wrapped, true);
    }

    @Override
    public void setParameter(int paramId, float value) {
        if (paramId == PARAM_SEMITONES) {
            semitones = Math.clamp(value, -12f, 12f);
            ratio = Math.pow(2.0, semitones / 12.0);
        }
    }

    @Override
    public float getParameter(int paramId) {
        return paramId == PARAM_SEMITONES ? semitones : Float.NaN;
    }
}

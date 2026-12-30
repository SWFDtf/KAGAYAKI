package de.swfdtf.audio;

/**
 * Sättigungs-Knoten mit 2- oder 4-fachem Oversampling ({@code #2065}): FIR-Interpolation, Kennlinie,
 * FIR-Dezimation (Kaiser-Sinc, Grenzfrequenz bei der halben Ursprungsrate). Verzögert das Signal um
 * {@link #latencyFrames()} Frames. Allokationsfrei.
 */
public final class Waveshaper implements DspNode {

    /** Parameter-ID für die lineare Eingangsverstärkung. */
    public static final int PARAM_DRIVE = 0;

    private static final int TAPS_PER_FACTOR = 32;
    private static final double KAISER_BETA = 8.0;

    /** Kennlinie. */
    public enum Curve {
        /** Symmetrische {@code tanh}-Sättigung. */
        TANH,
        /** Asymmetrischer Trioden-Clip (negative Halbwelle begrenzt früher). */
        TRIODE,
        /** Sinus-Wavefolder. */
        WAVEFOLDER
    }

    private final Curve curve;
    private final int factor;
    private final float[] fir;
    private final float[] upHistory;
    private final float[] downHistory;
    private int upPos;
    private int downPos;
    private float drive;

    /**
     * Erzeugt den Knoten.
     *
     * @param curve  Kennlinie
     * @param factor Oversampling-Faktor (2 oder 4)
     * @param drive  lineare Eingangsverstärkung
     */
    public Waveshaper(Curve curve, int factor, float drive) {
        if (factor != 2 && factor != 4) {
            throw new IllegalArgumentException("factor must be 2 or 4");
        }
        this.curve = curve;
        this.factor = factor;
        this.drive = drive;
        int taps = TAPS_PER_FACTOR * factor + 1;
        fir = new float[taps];
        upHistory = new float[taps / factor + 1];
        downHistory = new float[taps];
        double cutoff = 0.5 / factor;
        double mid = (taps - 1) / 2.0;
        double sum = 0;
        for (int n = 0; n < taps; n++) {
            double t = n - mid;
            double sinc = t == 0 ? 2 * cutoff : Math.sin(2 * Math.PI * cutoff * t) / (Math.PI * t);
            double r = t / mid;
            fir[n] = (float) (sinc * bessel(KAISER_BETA * Math.sqrt(1 - r * r)) / bessel(KAISER_BETA));
            sum += fir[n];
        }
        for (int n = 0; n < taps; n++) {
            fir[n] /= (float) sum;
        }
    }

    private static double bessel(double x) {
        double term = 1;
        double sum = 1;
        for (int k = 1; k < 30; k++) {
            term *= (x / (2 * k)) * (x / (2 * k));
            sum += term;
        }
        return sum;
    }

    /**
     * Durch die beiden FIR-Filter verursachte Verzögerung.
     *
     * @return Verzögerung in Frames der Ursprungsrate
     */
    public int latencyFrames() {
        return TAPS_PER_FACTOR;
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        int upLen = upHistory.length;
        int downLen = downHistory.length;
        for (int i = 0; i < frames; i++) {
            upHistory[upPos] = input[i];
            for (int phase = 0; phase < factor; phase++) {
                float acc = 0;
                for (int n = phase, k = upPos; n < fir.length; n += factor) {
                    acc += fir[n] * upHistory[k];
                    k = k == 0 ? upLen - 1 : k - 1;
                }
                downHistory[downPos] = shape(acc * factor * drive);
                if (phase == 0) {
                    float out = 0;
                    for (int n = 0, k = downPos; n < fir.length; n++) {
                        out += fir[n] * downHistory[k];
                        k = k == 0 ? downLen - 1 : k - 1;
                    }
                    output[i] = out;
                }
                downPos = (downPos + 1) % downLen;
            }
            upPos = (upPos + 1) % upLen;
        }
    }

    private float shape(float x) {
        return switch (curve) {
            case TANH -> (float) Math.tanh(x);
            case TRIODE -> (float) (x >= 0 ? Math.tanh(x) : Math.tanh(1.6 * x) / 1.6);
            case WAVEFOLDER -> (float) Math.sin(x);
        };
    }

    @Override
    public void setParameter(int paramId, float value) {
        if (paramId == PARAM_DRIVE) {
            drive = value;
        }
    }

    @Override
    public float getParameter(int paramId) {
        return paramId == PARAM_DRIVE ? drive : Float.NaN;
    }
}

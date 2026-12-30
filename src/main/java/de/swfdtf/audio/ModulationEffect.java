package de.swfdtf.audio;

/**
 * Chorus, Flanger und 6-stufiger Phaser ({@code #2063}). Parameter werden über wenige Millisekunden
 * geglättet, die LFO-Phase läuft bei Ratenwechseln stetig weiter. Allokationsfrei.
 */
public final class ModulationEffect implements DspNode {

    /** Parameter-ID für die LFO-Rate in Hz. */
    public static final int PARAM_RATE = 0;
    /** Parameter-ID für die Modulationstiefe (0–1). */
    public static final int PARAM_DEPTH = 1;
    /** Parameter-ID für die Rückkopplung (-0,95 bis 0,95; nur Flanger und Phaser). */
    public static final int PARAM_FEEDBACK = 2;
    /** Parameter-ID für den Effektanteil (0–1). */
    public static final int PARAM_MIX = 3;

    private static final int VOICES = 3;
    private static final int STAGES = 6;
    private static final int PARAMS = 4;

    /** Effektart mit Grundverzögerung bzw. Grundfrequenz. */
    public enum Mode {
        /** Drei modulierte Verzögerungen um 15 ms. */
        CHORUS,
        /** Kurze modulierte Verzögerung um 1 ms mit Rückkopplung. */
        FLANGER,
        /** Sechs Allpässe erster Ordnung um 1 kHz. */
        PHASER
    }

    private final float sampleRate;
    private final Mode mode;
    private final double smoothing;
    private final float[] target = {0.5f, 0.7f, 0f, 0.5f};
    private final double[] current = {0.5, 0.7, 0, 0.5};
    private final float[] delayLine;
    private final double[] allpassIn = new double[STAGES];
    private final double[] allpassOut = new double[STAGES];
    private int writePos;
    private double phase;
    private double voiceOffset = 1.0 / VOICES;
    private double last;

    /**
     * Erzeugt den Effekt.
     *
     * @param sampleRate Abtastrate in Hz
     * @param mode       Effektart
     */
    public ModulationEffect(float sampleRate, Mode mode) {
        this.sampleRate = sampleRate;
        this.mode = mode;
        this.smoothing = 1.0 - Math.exp(-1.0 / (0.01 * sampleRate));
        this.delayLine = new float[(int) (sampleRate * 0.05) + 4];
    }

    /**
     * Setzt den LFO-Phasenversatz zwischen den Chorus-Stimmen.
     *
     * @param cycles Versatz als Anteil einer Periode
     */
    public void setVoicePhaseOffset(double cycles) {
        voiceOffset = cycles;
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        for (int i = 0; i < frames; i++) {
            for (int p = 0; p < PARAMS; p++) {
                current[p] += (target[p] - current[p]) * smoothing;
            }
            double depth = current[PARAM_DEPTH];
            double feedback = current[PARAM_FEEDBACK];
            double x = input[i];
            double wet = switch (mode) {
                case CHORUS -> chorus(x, depth);
                case FLANGER -> flanger(x, depth, feedback);
                case PHASER -> phaser(x, depth, feedback);
            };
            double mix = current[PARAM_MIX];
            output[i] = (float) (x * (1 - mix) + wet * mix);
            phase += current[PARAM_RATE] / sampleRate;
            phase -= Math.floor(phase);
        }
    }

    private double chorus(double x, double depth) {
        push(x);
        double sum = 0;
        for (int v = 0; v < VOICES; v++) {
            double lfo = Math.sin(2 * Math.PI * (phase + v * voiceOffset));
            sum += tap((0.015 + 0.005 * depth * lfo) * sampleRate);
        }
        return sum / VOICES;
    }

    private double flanger(double x, double depth, double feedback) {
        push(x + last * feedback);
        double lfo = Math.sin(2 * Math.PI * phase);
        last = tap((0.001 + 0.0009 * depth * lfo) * sampleRate);
        return last;
    }

    private double phaser(double x, double depth, double feedback) {
        double fc = 1000.0 * Math.pow(2.0, 2.0 * depth * Math.sin(2 * Math.PI * phase));
        double t = Math.tan(Math.PI * fc / sampleRate);
        double a = (t - 1) / (t + 1);
        double y = x + last * feedback;
        for (int s = 0; s < STAGES; s++) {
            double out = a * y + allpassIn[s] - a * allpassOut[s];
            allpassIn[s] = y;
            allpassOut[s] = out;
            y = out;
        }
        last = y;
        return y;
    }

    private void push(double x) {
        writePos = (writePos + 1) % delayLine.length;
        delayLine[writePos] = (float) x;
    }

    private double tap(double delayFrames) {
        double pos = writePos - delayFrames;
        if (pos < 0) {
            pos += delayLine.length;
        }
        return LagrangeResampler.sample(delayLine, pos, true);
    }

    @Override
    public void setParameter(int paramId, float value) {
        switch (paramId) {
            case PARAM_RATE -> target[paramId] = Math.clamp(value, 0f, 20f);
            case PARAM_DEPTH, PARAM_MIX -> target[paramId] = Math.clamp(value, 0f, 1f);
            case PARAM_FEEDBACK -> target[paramId] = Math.clamp(value, -0.95f, 0.95f);
            default -> { }
        }
    }

    @Override
    public float getParameter(int paramId) {
        return paramId >= 0 && paramId < PARAMS ? target[paramId] : Float.NaN;
    }
}

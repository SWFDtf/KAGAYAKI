package de.swfdtf.audio;

import java.util.SplittableRandom;

/**
 * Niederfrequenz-Oszillator als Steuersignal-Quelle ({@code #2067}), Ausgabe in {@code [-1, 1]}.
 * Ignoriert den Eingang, allokationsfrei.
 */
public final class Lfo implements DspNode {

    /** Parameter-ID für die Frequenz in Hz. */
    public static final int PARAM_RATE = 0;

    /** Wellenform. */
    public enum Shape {
        /** Sinus. */
        SINE,
        /** Zufallswert je Periode (Sample &amp; Hold). */
        SAMPLE_AND_HOLD
    }

    private final float sampleRate;
    private final Shape shape;
    private final SplittableRandom random;
    private float rateHz;
    private double phase;
    private float held;

    /**
     * Erzeugt den Oszillator.
     *
     * @param sampleRate Abtastrate in Hz
     * @param shape      Wellenform
     * @param rateHz     Frequenz in Hz
     * @param seed       Startwert für Sample &amp; Hold
     */
    public Lfo(float sampleRate, Shape shape, float rateHz, long seed) {
        this.sampleRate = sampleRate;
        this.shape = shape;
        this.rateHz = rateHz;
        this.random = new SplittableRandom(seed);
        this.held = (float) (random.nextDouble() * 2 - 1);
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        double inc = rateHz / sampleRate;
        for (int i = 0; i < frames; i++) {
            output[i] = shape == Shape.SINE ? (float) Math.sin(2 * Math.PI * phase) : held;
            phase += inc;
            if (phase >= 1.0) {
                phase -= Math.floor(phase);
                held = (float) (random.nextDouble() * 2 - 1);
            }
        }
    }

    @Override
    public void setParameter(int paramId, float value) {
        if (paramId == PARAM_RATE) {
            rateHz = Math.max(0f, value);
        }
    }

    @Override
    public float getParameter(int paramId) {
        return paramId == PARAM_RATE ? rateHz : Float.NaN;
    }
}

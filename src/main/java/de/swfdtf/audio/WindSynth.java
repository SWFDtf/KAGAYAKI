package de.swfdtf.audio;

import java.util.SplittableRandom;

/**
 * Windrauschen aus der Bewegungsgeschwindigkeit ({@code #2144}): Rauschen durch ein 2-Pol-Bandpassfilter, dessen
 * Frequenz, Resonanz und Pegel mit dem Tempo steigen. Parameter {@value #SPEED}: m/s. Quelle ohne Eingang.
 */
public final class WindSynth implements DspNode {

    /** Parameter: Geschwindigkeit in m/s. */
    public static final int SPEED = 0;

    private final float sampleRate;
    private final SplittableRandom random = new SplittableRandom(7);
    private double low;
    private double band;
    private double speed;
    private double target;

    /**
     * Erzeugt den Synthesizer.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public WindSynth(float sampleRate) {
        this.sampleRate = sampleRate;
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        for (int i = 0; i < frames; i++) {
            speed += (target - speed) * 0.0002;
            double amount = Math.clamp(speed / 55.0, 0, 1);
            double frequency = 200 + 1000 * amount;
            double q = 0.8 + 3 * amount;
            double f = 2 * Math.sin(Math.PI * frequency / sampleRate);
            low += f * band;
            double high = (random.nextDouble() * 2 - 1) - low - band / q;
            band += f * high;
            output[i] = (float) Math.clamp(band * amount * amount * 0.5, -1, 1);
        }
    }

    @Override
    public void setParameter(int paramId, float value) {
        if (paramId == SPEED) {
            target = Math.max(0, value);
        }
    }

    @Override
    public float getParameter(int paramId) {
        return paramId == SPEED ? (float) target : Float.NaN;
    }
}

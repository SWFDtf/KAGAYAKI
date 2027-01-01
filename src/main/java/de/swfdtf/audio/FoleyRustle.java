package de.swfdtf.audio;

import java.util.SplittableRandom;

/**
 * Kleidungs- und Rüstungsgeräusch aus der Bewegungsgeschwindigkeit ({@code #2200}). Parameter {@value #SPEED}: m/s
 * des Knochens. Bei Stillstand ist nach höchstens 120 ms völlige Ruhe. Quelle ohne Eingang.
 */
public final class FoleyRustle implements DspNode {

    /** Parameter: Geschwindigkeit. */
    public static final int SPEED = 0;

    private final SplittableRandom random = new SplittableRandom(13);
    private final StateVariableFilter filter;
    private final float attack;
    private final float release;
    private final float[] one = new float[1];
    private float speed;
    private float envelope;

    /**
     * Erzeugt das Geräusch.
     *
     * @param sampleRate Abtastrate in Hz
     * @param armor      {@code true} für metallisch hell, sonst Stoff
     */
    public FoleyRustle(float sampleRate, boolean armor) {
        this.filter = new StateVariableFilter(sampleRate, StateVariableFilter.Mode.BANDPASS,
                StateVariableFilter.Slope.DB_12, armor ? 4500f : 1500f, armor ? 3f : 0.8f, 0f);
        this.attack = (float) (1 - Math.exp(-1 / (0.01 * sampleRate)));
        // Von voll bis unter die Abschaltschwelle in unter 120 ms.
        this.release = (float) Math.exp(Math.log(1e-4) / (0.11 * sampleRate));
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        for (int i = 0; i < frames; i++) {
            float target = Math.clamp(speed / 3, 0, 1);
            envelope = target > envelope ? envelope + (target - envelope) * attack
                    : Math.max(target, envelope * release);
            if (envelope < 1e-4f) {
                envelope = 0;
            }
            one[0] = (float) (random.nextDouble() * 2 - 1);
            filter.process(one, one, 1);
            output[i] = envelope * one[0] * 0.5f;
        }
    }

    @Override
    public void setParameter(int paramId, float value) {
        if (paramId == SPEED) {
            speed = Math.max(0, value);
        }
    }

    @Override
    public float getParameter(int paramId) {
        return paramId == SPEED ? speed : Float.NaN;
    }
}

package de.swfdtf.audio;

/**
 * Laufzeit des Schalls über die Entfernung ({@code #2125}). Parameter {@value #DISTANCE}: Meter; Änderungen
 * gleiten, wodurch sich beim Nähern die Tonhöhe wie beim Doppler-Effekt verschiebt.
 */
public final class SoundDelayLine implements DspNode {

    /** Parameter: Entfernung in Metern. */
    public static final int DISTANCE = 0;
    /** Schallgeschwindigkeit in m/s. */
    public static final double SPEED_OF_SOUND = 343.0;

    private final float sampleRate;
    private final float[] ring;
    private double delay = -1;
    private double target;
    private int write;
    private float distance;

    /**
     * Erzeugt die Leitung.
     *
     * @param sampleRate Abtastrate in Hz
     * @param maxMeters  größte Entfernung
     */
    public SoundDelayLine(float sampleRate, float maxMeters) {
        this.sampleRate = sampleRate;
        this.ring = new float[(int) Math.ceil(maxMeters / SPEED_OF_SOUND * sampleRate) + 2];
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        if (delay < 0) {
            delay = target;
        }
        for (int i = 0; i < frames; i++) {
            ring[write] = input[i];
            // Höchstens ein halbes Sample je Sample, damit Sprünge nicht knacken.
            delay += Math.clamp(target - delay, -0.5, 0.5);
            double read = write - delay + ring.length;
            int index = (int) read;
            float fraction = (float) (read - index);
            float a = ring[index % ring.length];
            float b = ring[(index + 1) % ring.length];
            output[i] = a + fraction * (b - a);
            write = (write + 1) % ring.length;
        }
    }

    @Override
    public void setParameter(int paramId, float value) {
        if (paramId == DISTANCE) {
            target = Math.clamp(value / SPEED_OF_SOUND * sampleRate, 0, ring.length - 2);
            distance = value;
        }
    }

    @Override
    public float getParameter(int paramId) {
        return paramId == DISTANCE ? distance : Float.NaN;
    }
}

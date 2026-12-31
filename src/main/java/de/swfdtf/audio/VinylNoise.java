package de.swfdtf.audio;

import java.util.SplittableRandom;

/**
 * Schallplatte ({@code #2165}): Knistern, Rumpeln und Nadel-Aufsetzen werden auf das Signal addiert. Parameter
 * {@value #DUST}: Staubkörner je Sekunde.
 */
public final class VinylNoise implements DspNode {

    /** Parameter: Knisterdichte je Sekunde. */
    public static final int DUST = 0;
    /** Parameter: Rumpelpegel. */
    public static final int RUMBLE = 1;

    private final float sampleRate;
    private final SplittableRandom random = new SplittableRandom(5);
    private float dust;
    private float rumble;
    private float click;
    private float brown;
    private float thump;
    private long clicks;
    private long time;

    /**
     * Erzeugt den Knoten.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public VinylNoise(float sampleRate) {
        this.sampleRate = sampleRate;
    }

    /** Setzt die Nadel auf: ein kurzer dumpfer Schlag. */
    public void needleDrop() {
        thump = 0.5f;
        time = 0;
    }

    /**
     * Bisher erzeugte Knackser.
     *
     * @return Anzahl
     */
    public long clickCount() {
        return clicks;
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        for (int i = 0; i < frames; i++) {
            if (random.nextDouble() < dust / sampleRate) {
                click = (float) (0.05 + 0.2 * random.nextDouble()) * (random.nextBoolean() ? 1 : -1);
                clicks++;
            }
            brown = 0.995f * brown + 0.005f * (float) (random.nextDouble() * 2 - 1);
            float needle = thump * (float) Math.sin(2 * Math.PI * 60 * time++ / sampleRate);
            thump *= 0.9995f;
            output[i] = input[i] + click + rumble * brown * 4 + needle;
            click *= 0.7f;
        }
    }

    @Override
    public void setParameter(int paramId, float value) {
        if (paramId == DUST) {
            dust = Math.max(0, value);
        } else if (paramId == RUMBLE) {
            rumble = Math.clamp(value, 0, 1);
        }
    }

    @Override
    public float getParameter(int paramId) {
        return switch (paramId) {
            case DUST -> dust;
            case RUMBLE -> rumble;
            default -> Float.NaN;
        };
    }
}

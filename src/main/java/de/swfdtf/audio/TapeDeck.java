package de.swfdtf.audio;

import java.util.SplittableRandom;

/**
 * Kassettenband ({@code #2164}): Gleichlaufschwankungen, Bandsättigung, Rauschen und das Auslaufen des Motors.
 * Parameter {@value #WOW}: Schwankung {@code 0..1}, {@value #HISS}: Rauschpegel linear.
 */
public final class TapeDeck implements DspNode {

    /** Parameter: Gleichlaufschwankung. */
    public static final int WOW = 0;
    /** Parameter: Rauschpegel. */
    public static final int HISS = 1;

    private final float sampleRate;
    private final float[] ring;
    private final SplittableRandom random = new SplittableRandom(11);
    private float wow;
    private float hiss;
    private long written;
    private double read = -1;
    private long stopFrames;
    private long stopped;
    private float low;

    /**
     * Erzeugt das Band.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public TapeDeck(float sampleRate) {
        this.sampleRate = sampleRate;
        this.ring = new float[(int) (sampleRate * 8)];
    }

    /**
     * Lässt den Motor auslaufen: Tempo und Höhen sinken in der Zeit auf null.
     *
     * @param seconds Auslaufzeit, höchstens 8
     */
    public void tapeStop(double seconds) {
        stopFrames = Math.max(1, (long) (Math.min(seconds, 8) * sampleRate));
        stopped = 0;
    }

    /** Startet den Motor wieder. */
    public void play() {
        stopFrames = 0;
        read = -1;
    }

    /**
     * Aktuelles Tempo.
     *
     * @return {@code 1} normal, {@code 0} Stillstand
     */
    public double speed() {
        if (stopFrames == 0) {
            return 1;
        }
        double left = 1 - Math.min(1.0, (double) stopped / stopFrames);
        // Schwungmasse gegen Reibung: erst langsam, am Ende schnell.
        return Math.sqrt(left);
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        for (int i = 0; i < frames; i++) {
            ring[(int) (written % ring.length)] = input[i];
            written++;
            double speed = speed();
            if (stopFrames > 0) {
                stopped++;
            }
            double lfo = Math.sin(2 * Math.PI * 0.6 * written / sampleRate)
                    + 0.3 * Math.sin(2 * Math.PI * 7 * written / sampleRate);
            if (read < 0) {
                read = written - 1;
            }
            double at = Math.max(0, read - wow * 0.002 * sampleRate * (1 + lfo / 1.3));
            long index = (long) at;
            double fraction = at - index;
            double a = ring[(int) (index % ring.length)];
            double b = ring[(int) (Math.min(index + 1, written - 1) % ring.length)];
            float x = (float) (a + (b - a) * fraction);
            float noisy = x + hiss * (float) (random.nextDouble() * 2 - 1) * (speed > 0 ? 1 : 0);
            double cutoff = 18_000 * speed * speed;
            float k = (float) (1 - Math.exp(-2 * Math.PI * cutoff / sampleRate));
            low += k * (noisy - low);
            float wet = stopFrames > 0 ? low : noisy;
            output[i] = speed > 0 ? (float) (Math.tanh(1.2 * wet) / 1.2) : 0f;
            read += speed;
        }
    }

    @Override
    public void setParameter(int paramId, float value) {
        if (paramId == WOW) {
            wow = Math.clamp(value, 0, 1);
        } else if (paramId == HISS) {
            hiss = Math.clamp(value, 0, 1);
        }
    }

    @Override
    public float getParameter(int paramId) {
        return switch (paramId) {
            case WOW -> wow;
            case HISS -> hiss;
            default -> Float.NaN;
        };
    }
}

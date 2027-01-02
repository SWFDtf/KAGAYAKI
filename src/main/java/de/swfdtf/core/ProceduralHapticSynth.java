package de.swfdtf.core;

import java.util.Objects;

/**
 * Erzeugt Vibrations-Texturen für zwei Motoren aus LFO, Hüllkurve und Rauschen ohne Audiodateien ({@code #2528}).
 * Gleicher Seed und gleiche Zeit ergeben immer dieselben Werte.
 */
public final class ProceduralHapticSynth {

    /** Fertige Texturen. */
    public enum Texture {
        /** Prasselnder Regen. */
        RAIN,
        /** Herzschlag mit Doppelpuls. */
        HEARTBEAT,
        /** Motorendröhnen. */
        ENGINE,
        /** Schritte auf Kies. */
        GRAVEL
    }

    private final long seed;

    /**
     * Erzeugt die Instanz.
     *
     * @param seed Startwert des Rauschens
     */
    public ProceduralHapticSynth(long seed) {
        this.seed = seed;
    }

    /**
     * Berechnet die Motorstärken.
     *
     * @param texture     Textur
     * @param timeSeconds Zeit seit Beginn
     * @param gain        Stärke in {@code [0, 1]}
     * @param out         Ziel {@code [lowFreq, highFreq]}, Werte in {@code [0, 1]}
     */
    public void sample(Texture texture, double timeSeconds, float gain, float[] out) {
        Objects.requireNonNull(texture, "texture");
        double t = Math.max(0.0, timeSeconds);
        double low;
        double high;
        switch (texture) {
            case RAIN -> {
                double drop = noise((long) (t * 40.0));
                low = 0.08 * noise((long) (t * 8.0));
                high = drop > 0.6 ? (drop - 0.6) * 1.5 * (1.0 - (t * 40.0) % 1.0) : 0.0;
            }
            case HEARTBEAT -> {
                double phase = t % 0.9;
                low = pulse(phase, 0.0, 0.12) + 0.6 * pulse(phase, 0.22, 0.10);
                high = 0.15 * low;
            }
            case ENGINE -> {
                double lfo = Math.sin(2.0 * Math.PI * 28.0 * t);
                low = 0.55 + 0.2 * lfo + 0.1 * noise((long) (t * 60.0));
                high = 0.2 + 0.15 * Math.abs(lfo);
            }
            case GRAVEL -> {
                double phase = t % 0.5;
                double envelope = phase < 0.18 ? 1.0 - phase / 0.18 : 0.0;
                low = 0.5 * envelope * noise((long) (t * 50.0));
                high = envelope * noise((long) (t * 120.0) + 7L);
            }
            default -> throw new IllegalStateException(texture.name());
        }
        float g = Math.max(0.0f, Math.min(1.0f, gain));
        out[0] = (float) Math.max(0.0, Math.min(1.0, low)) * g;
        out[1] = (float) Math.max(0.0, Math.min(1.0, high)) * g;
    }

    private static double pulse(double phase, double start, double length) {
        double local = phase - start;
        return local < 0.0 || local >= length ? 0.0 : Math.sin(Math.PI * local / length);
    }

    private double noise(long step) {
        long z = seed + step * 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return ((z ^ (z >>> 31)) >>> 11) * 0x1.0p-53;
    }
}

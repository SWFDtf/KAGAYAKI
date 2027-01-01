package de.swfdtf.core;

import java.util.Random;

/**
 * Deterministische Frame-Dauern mit Poll-Jitter und Rucklern für Headless-Tests ({@code #2555}).
 */
public final class InputJitterSimulator {

    private final Random random;
    private final double frameSeconds;
    private final double jitterSeconds;
    private final double spikeSeconds;
    private final double spikeChance;

    /**
     * Erzeugt die Instanz.
     *
     * @param seed          Startwert
     * @param frameSeconds  normale Frame-Dauer
     * @param jitterSeconds größte Abweichung nach oben oder unten, kleiner als die Frame-Dauer
     * @param spikeSeconds  Dauer eines Ruckler-Frames
     * @param spikeChance   Anteil der Ruckler in {@code [0, 1]}
     */
    public InputJitterSimulator(long seed, double frameSeconds, double jitterSeconds, double spikeSeconds,
            double spikeChance) {
        if (!(frameSeconds > 0.0) || !(jitterSeconds >= 0.0 && jitterSeconds < frameSeconds)
                || !(spikeSeconds > 0.0) || !(spikeChance >= 0.0 && spikeChance <= 1.0)) {
            throw new IllegalArgumentException("Ungültige Jitter-Werte");
        }
        this.random = new Random(seed);
        this.frameSeconds = frameSeconds;
        this.jitterSeconds = jitterSeconds;
        this.spikeSeconds = spikeSeconds;
        this.spikeChance = spikeChance;
    }

    /**
     * Liefert: Dauer des nächsten Frames in Sekunden.
     *
     * @return Dauer des nächsten Frames in Sekunden
     */
    public double nextFrameSeconds() {
        if (random.nextDouble() < spikeChance) {
            return spikeSeconds;
        }
        return frameSeconds + (random.nextDouble() * 2.0 - 1.0) * jitterSeconds;
    }
}

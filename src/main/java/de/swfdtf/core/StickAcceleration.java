package de.swfdtf.core;

/**
 * Kamera-Beschleunigung ({@code #2583}): Kleine Auslenkungen bleiben unverändert, Vollausschlag wird nach 250 ms
 * auf das 2,2-Fache beschleunigt.
 */
public final class StickAcceleration {

    private static final float FULL = 0.98f;
    private static final double DELAY_SECONDS = 0.250;
    private static final float BOOST = 2.2f;

    private double full;

    /** Erzeugt den Zustand ohne Beschleunigung. */
    public StickAcceleration() {
    }

    /**
     * Berechnet den Faktor für diesen Tick.
     *
     * @param magnitude Auslenkung in {@code [0, 1]}
     * @param dtSeconds Tick-Dauer
     * @return Faktor auf die Drehgeschwindigkeit
     */
    public float multiplier(float magnitude, double dtSeconds) {
        full = magnitude >= FULL ? full + Math.max(0.0, dtSeconds) : 0.0;
        return full >= DELAY_SECONDS ? BOOST : 1.0f;
    }
}

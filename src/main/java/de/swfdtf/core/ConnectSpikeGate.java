package de.swfdtf.core;

import org.joml.Vector2f;

/**
 * Hält Analogwerte nach Verbindung, Aufwachen oder Fokusverlust für einige Frames zurück ({@code #2589}).
 */
public final class ConnectSpikeGate {

    /** Zahl der verworfenen Frames. */
    public static final int SETTLE_FRAMES = 3;

    private int remaining = SETTLE_FRAMES;

    /** Erzeugt eine Sperre, die wie nach einem Verbinden startet. */
    public ConnectSpikeGate() {
    }

    /** Nach Verbinden, Aufwachen oder Fokusrückkehr aufrufen. */
    public void arm() {
        remaining = SETTLE_FRAMES;
    }

    /**
     * Einmal pro Frame aufrufen.
     *
     * @param x Rohwert X
     * @param y Rohwert Y
     * @return {@code (0,0)} während der Einschwingzeit, sonst die Rohwerte
     */
    public Vector2f filter(float x, float y) {
        if (remaining > 0) {
            remaining--;
            return new Vector2f();
        }
        return new Vector2f(x, y);
    }
}

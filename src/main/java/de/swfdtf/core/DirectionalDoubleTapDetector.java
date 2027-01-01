package de.swfdtf.core;

import java.util.OptionalInt;

/**
 * Erkennt das doppelte Antippen einer Richtung (Numpad-Notation 1–9, 5 = neutral) mit Neutral-Rückkehr
 * ({@code #2460}). Ein gehaltener Ausschlag löst nie aus. Nicht thread-sicher.
 */
public final class DirectionalDoubleTapDetector {

    /** Standard-Zeitfenster zwischen beiden Antippern in Millisekunden. */
    public static final long DEFAULT_WINDOW_MS = 200L;

    private static final int NEUTRAL = 5;

    private final long windowMs;
    private int current = NEUTRAL;
    private int tapped = NEUTRAL;
    private long tappedAtMs;

    /** Erstellt einen Detektor mit 200 ms Zeitfenster. */
    public DirectionalDoubleTapDetector() {
        this(DEFAULT_WINDOW_MS);
    }

    /**
     * Erstellt einen Detektor.
     *
     * @param windowMs Zeitfenster, wird auf {@code [120, 300]} begrenzt
     */
    public DirectionalDoubleTapDetector(long windowMs) {
        this.windowMs = Math.clamp(windowMs, 120L, 300L);
    }

    /**
     * Verarbeitet die aktuelle Richtung.
     *
     * @param direction Numpad-Richtung 1–9
     * @param timeMs    monotone Zeit in Millisekunden
     * @return die Dash-Richtung genau im Tick des zweiten Antippens, sonst leer
     */
    public OptionalInt update(int direction, long timeMs) {
        if (direction < 1 || direction > 9) {
            throw new IllegalArgumentException("Ungültige Numpad-Richtung: " + direction);
        }
        int previous = current;
        current = direction;
        if (direction == previous || direction == NEUTRAL) {
            return OptionalInt.empty();
        }
        if (previous == NEUTRAL && direction == tapped && timeMs - tappedAtMs <= windowMs) {
            tapped = NEUTRAL;
            return OptionalInt.of(direction);
        }
        // Auch ein direkter Wechsel aus der Gegenrichtung ist ein erstes Antippen.
        tapped = previous == NEUTRAL || previous == 10 - direction ? direction : NEUTRAL;
        tappedAtMs = timeMs;
        return OptionalInt.empty();
    }
}

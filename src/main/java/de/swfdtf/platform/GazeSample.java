package de.swfdtf.platform;

/**
 * Ein Blickpunkt in Bildschirmpixeln.
 *
 * @param timestampNanos monotoner Zeitstempel in Nanosekunden
 * @param x horizontale Position in Pixeln
 * @param y vertikale Position in Pixeln
 * @param valid {@code false}, wenn der Tracker den Blick verloren hat (Lidschlag, Gesicht nicht erkannt)
 */
public record GazeSample(long timestampNanos, double x, double y, boolean valid) {

    /**
     * Erstellt einen gültigen Messpunkt.
     *
     * @param timestampNanos Zeitstempel in Nanosekunden
     * @param x horizontale Position in Pixeln
     * @param y vertikale Position in Pixeln
     * @return gültiger Messpunkt
     */
    public static GazeSample of(long timestampNanos, double x, double y) {
        return new GazeSample(timestampNanos, x, y, true);
    }
}

package de.swfdtf.platform;

/**
 * Gespeicherte Position, Größe und Monitor eines Fensters ({@code #5460}).
 *
 * @param windowId    stabile Fensterkennung (z. B. {@code studio} oder {@code game})
 * @param monitorName Name des Monitors zum Speicherzeitpunkt
 * @param x           linke Kante in Bildschirmkoordinaten
 * @param y           obere Kante in Bildschirmkoordinaten
 * @param width       Breite, muss größer als 0 sein
 * @param height      Höhe, muss größer als 0 sein
 */
public record WindowPlacement(String windowId, String monitorName, int x, int y, int width, int height) {

    /**
     * Prüft die Größe.
     *
     * @throws IllegalArgumentException wenn Breite oder Höhe nicht positiv sind
     */
    public WindowPlacement {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Fenstergröße muss positiv sein: " + width + "x" + height);
        }
    }
}

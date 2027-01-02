package de.swfdtf.core;

/**
 * Kacheln auf einem Trackpad ({@code #2521}): Die Fingerposition hebt eine Kachel hervor, der Klick bestätigt sie.
 *
 * @param columns Spalten
 * @param rows    Zeilen
 */
public record TrackpadTileGrid(int columns, int rows) {

    /** Prüft die Maße. */
    public TrackpadTileGrid {
        if (columns < 1 || rows < 1) {
            throw new IllegalArgumentException("Raster braucht mindestens eine Kachel");
        }
    }

    /**
     * Liefert die Kachel unter dem Finger, zeilenweise ab 1 gezählt.
     *
     * @param x Position in {@code [0, 1]}, links nach rechts
     * @param y Position in {@code [0, 1]}, oben nach unten
     * @return Kachelnummer
     */
    public int tileAt(float x, float y) {
        int column = Math.min(columns - 1, (int) (Math.max(0.0f, x) * columns));
        int row = Math.min(rows - 1, (int) (Math.max(0.0f, y) * rows));
        return row * columns + column + 1;
    }
}

package de.swfdtf.graphics;

/**
 * Kamera-zentrierter Ringpuffer für Fußabdruck-Spuren ({@code #1767}, CPU-Modell des {@code R16F}-Puffers).
 * Das sichtbare Fenster hat die Kantenlänge {@code size} in Weltzellen. Eine Verschiebung des Fensters
 * ({@link #moveTo(int, int)}) lässt alle Spuren erhalten, die im neuen und im alten Fenster liegen; Zellen,
 * die neu ins Fenster treten, sind leer.
 */
public final class ToroidalTrailBuffer {

    private final int size;
    private final float[] cells;
    private int originX;
    private int originY;

    /**
     * Erzeugt einen leeren Ringpuffer mit dem Fenster bei {@code (0, 0)}.
     *
     * @param size Kantenlänge des Fensters in Zellen ({@code > 0})
     * @throws IllegalArgumentException wenn {@code size <= 0}
     */
    public ToroidalTrailBuffer(int size) {
        if (size <= 0) {
            throw new IllegalArgumentException("size must be > 0, was: " + size);
        }
        this.size = size;
        this.cells = new float[size * size];
    }

    /**
     * Liefert die Kantenlänge des Fensters.
     *
     * @return Kantenlänge in Zellen
     */
    public int size() {
        return size;
    }

    /**
     * Liefert die X-Koordinate der linken oberen Weltzelle des Fensters.
     *
     * @return Ursprung X
     */
    public int originX() {
        return originX;
    }

    /**
     * Liefert die Y-Koordinate der linken oberen Weltzelle des Fensters.
     *
     * @return Ursprung Y
     */
    public int originY() {
        return originY;
    }

    /**
     * Prüft, ob eine Weltzelle im aktuellen Fenster liegt.
     *
     * @param worldX Weltzelle X
     * @param worldY Weltzelle Y
     * @return {@code true}, wenn die Zelle im Fenster liegt
     */
    public boolean contains(int worldX, int worldY) {
        return inWindow(worldX, worldY, originX, originY);
    }

    /**
     * Drückt eine Spur in eine Weltzelle; bereits tiefere Spuren bleiben erhalten. Außerhalb des Fensters ohne Wirkung.
     *
     * @param worldX Weltzelle X
     * @param worldY Weltzelle Y
     * @param depth  Eindrucktiefe, geklemmt auf {@code [0, 1]}
     */
    public void stamp(int worldX, int worldY, float depth) {
        if (!contains(worldX, worldY)) {
            return;
        }
        int i = index(worldX, worldY);
        cells[i] = Math.max(cells[i], Math.clamp(depth, 0.0f, 1.0f));
    }

    /**
     * Liest die Spurtiefe einer Weltzelle.
     *
     * @param worldX Weltzelle X
     * @param worldY Weltzelle Y
     * @return Tiefe in {@code [0, 1]}; {@code 0} außerhalb des Fensters
     */
    public float read(int worldX, int worldY) {
        return contains(worldX, worldY) ? cells[index(worldX, worldY)] : 0.0f;
    }

    /**
     * Verschiebt das Fenster toroidal zur neuen Position. Spuren in der Überlappung bleiben unverändert;
     * Zellen, die neu ins Fenster treten, werden geleert, damit keine alten Werte wieder auftauchen.
     *
     * @param newOriginX neuer Ursprung X
     * @param newOriginY neuer Ursprung Y
     */
    public void moveTo(int newOriginX, int newOriginY) {
        for (int y = newOriginY; y < newOriginY + size; y++) {
            for (int x = newOriginX; x < newOriginX + size; x++) {
                if (!inWindow(x, y, originX, originY)) {
                    cells[index(x, y)] = 0.0f;
                }
            }
        }
        originX = newOriginX;
        originY = newOriginY;
    }

    private boolean inWindow(int x, int y, int ox, int oy) {
        return x >= ox && x < ox + size && y >= oy && y < oy + size;
    }

    private int index(int worldX, int worldY) {
        return Math.floorMod(worldY, size) * size + Math.floorMod(worldX, size);
    }
}

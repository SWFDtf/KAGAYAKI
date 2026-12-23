package de.swfdtf.platform;

import java.util.Objects;

/**
 * Graustufenbild eines E-Ink-Panels ({@code #5604}), zeilenweise von oben, je Pixel ein Byte (0 = schwarz).
 *
 * @param width  Breite in Pixeln
 * @param height Höhe in Pixeln
 * @param gray   Grauwerte, Länge {@code width * height}; wird beim Erzeugen kopiert
 */
public record EInkImage(int width, int height, byte[] gray) {

    /**
     * Prüft die Maße und kopiert die Daten.
     */
    public EInkImage {
        Objects.requireNonNull(gray, "gray");
        if (width <= 0 || height <= 0 || gray.length != width * height) {
            throw new IllegalArgumentException("Maße passen nicht zu den Daten: " + width + "x" + height);
        }
        gray = gray.clone();
    }

    /**
     * Liefert eine Kopie der Grauwerte.
     *
     * @return Grauwerte
     */
    @Override
    public byte[] gray() {
        return gray.clone();
    }

    /**
     * Liefert einen Grauwert.
     *
     * @param x Spalte
     * @param y Zeile (von oben)
     * @return Wert 0–255
     */
    public int at(int x, int y) {
        return gray[y * width + x] & 0xFF;
    }
}

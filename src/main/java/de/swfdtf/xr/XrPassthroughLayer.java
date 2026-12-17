package de.swfdtf.xr;

import java.util.Objects;

/**
 * Eine Ebene der Passthrough-Simulation: ein ARGB-Bild (Figur oder Textbox) an einer Position der Bildfläche
 * ({@code #6034}). Die Pixel sind nicht vormultipliziert; Alpha {@code 0} lässt die reale Umgebung durchscheinen.
 *
 * @param name Bezeichner der Ebene für Diagnose, nicht {@code null}
 * @param width Breite in Pixeln, größer als 0
 * @param height Höhe in Pixeln, größer als 0
 * @param argb Pixel zeilenweise als ARGB, Länge {@code width * height}; wird kopiert
 * @param x horizontale Position der linken Kante in der Bildfläche
 * @param y vertikale Position der oberen Kante in der Bildfläche
 */
public record XrPassthroughLayer(String name, int width, int height, int[] argb, int x, int y) {

    /**
     * Prüft die Maße und kopiert die Pixel.
     *
     * @throws IllegalArgumentException bei nicht positiven Maßen oder falscher Pixelanzahl
     */
    public XrPassthroughLayer {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(argb, "argb");
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Ebenenmaße müssen positiv sein: " + width + "x" + height);
        }
        if (argb.length != Math.multiplyExact(width, height)) {
            throw new IllegalArgumentException("Pixelanzahl passt nicht zu " + width + "x" + height);
        }
        argb = argb.clone();
    }

    /**
     * Liefert eine Kopie der Pixel, damit die Ebene unveränderlich bleibt.
     *
     * @return Kopie der ARGB-Pixel
     */
    @Override
    public int[] argb() {
        return argb.clone();
    }
}

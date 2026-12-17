package de.swfdtf.xr;

import org.joml.Vector3f;

/**
 * Geometrie des virtuellen Kinomodus ({@code #6029}): gekrümmte Leinwand um den {@code LOCAL}-Ursprung.
 *
 * <p>Die Leinwand zeigt das fertige 2D-Bild des Spiels, das Projekt selbst bleibt unverändert. Sie ist ein
 * Zylinderausschnitt vor dem Spieler (−Z), das Seitenverhältnis des Quellbilds bleibt erhalten.</p>
 */
public final class XrTheaterMode {

    private static final int SEGMENTS = 64;

    private final int sourceWidth;
    private final int sourceHeight;
    private final float radius;
    private final float arc;
    private final float screenHeight;

    /**
     * Erzeugt die Leinwand.
     *
     * @param sourceWidth Breite des 2D-Bilds in Pixeln
     * @param sourceHeight Höhe des 2D-Bilds in Pixeln
     * @param radius Abstand der Leinwand in Metern
     * @param arcDegrees horizontaler Öffnungswinkel, {@code [30, 120]}
     */
    public XrTheaterMode(int sourceWidth, int sourceHeight, float radius, float arcDegrees) {
        if (sourceWidth <= 0 || sourceHeight <= 0 || !(radius > 0.5f) || !(arcDegrees >= 30 && arcDegrees <= 120)) {
            throw new IllegalArgumentException("Ungültige Leinwand");
        }
        this.sourceWidth = sourceWidth;
        this.sourceHeight = sourceHeight;
        this.radius = radius;
        this.arc = (float) Math.toRadians(arcDegrees);
        this.screenHeight = radius * arc * sourceHeight / sourceWidth;
    }

    /**
     * Weltpunkt eines Quellpixels im {@code LOCAL}-Raum.
     *
     * @param x Pixel von links
     * @param y Pixel von oben
     * @return Punkt auf der Leinwand
     */
    public Vector3f pointAt(float x, float y) {
        float angle = (x / sourceWidth - 0.5f) * arc;
        return new Vector3f(radius * (float) Math.sin(angle), (0.5f - y / sourceHeight) * screenHeight,
                -radius * (float) Math.cos(angle));
    }

    /**
     * Dreiecksstreifen der Leinwand.
     *
     * @return je Vertex {@code x, y, z, u, v} ({@code v = 0} unten)
     */
    public float[] vertices() {
        float[] out = new float[(SEGMENTS + 1) * 2 * 5];
        int i = 0;
        for (int s = 0; s <= SEGMENTS; s++) {
            float u = (float) s / SEGMENTS;
            for (int row = 0; row < 2; row++) {
                Vector3f p = pointAt(u * sourceWidth, row * sourceHeight);
                out[i++] = p.x;
                out[i++] = p.y;
                out[i++] = p.z;
                out[i++] = u;
                out[i++] = 1 - row;
            }
        }
        return out;
    }

    /**
     * Kleinste Winkelgröße der Versalhöhe einer Schrift, von der Leinwandmitte aus gesehen (oberer/unterer Rand).
     *
     * @param fontPixels Schriftgröße in Quellpixeln
     * @return Winkel in Grad
     */
    public double capAngleDegrees(float fontPixels) {
        double cap = XrWorldTextbox.CAP_HEIGHT * fontPixels / sourceHeight * screenHeight;
        double edge = screenHeight / 2.0;
        return Math.toDegrees(Math.atan(edge / radius) - Math.atan((edge - cap) / radius));
    }
}

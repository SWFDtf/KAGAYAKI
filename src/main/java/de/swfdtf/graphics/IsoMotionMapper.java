package de.swfdtf.graphics;

/**
 * Isometrische und dimetrische Bewegungsprojektion für WASD-Eingaben ({@code #1093}).
 *
 * <p>Weltachsen wie beim Rautenraster: {@code +x} zeigt auf dem Bildschirm nach rechts unten, {@code +y} nach links
 * unten, {@code -y} ist die isometrische Nord-Achse (Bildschirm rechts oben). Die vertikale Eingabe wird um das
 * Achsenverhältnis gestaucht, sodass Diagonalen wie {@code W+D} exakt auf den Weltachsen liegen.</p>
 *
 * @param tileWidth  Kachelbreite auf dem Bildschirm
 * @param tileHeight Kachelhöhe auf dem Bildschirm (bei 2:1 die halbe Breite)
 */
public record IsoMotionMapper(double tileWidth, double tileHeight) {

    /**
     * Zweidimensionaler Vektor.
     *
     * @param x X-Anteil
     * @param y Y-Anteil
     */
    public record Vector(double x, double y) {
    }

    /** Prüft die Maße. */
    public IsoMotionMapper {
        if (!(tileWidth > 0.0 && tileHeight > 0.0)) {
            throw new IllegalArgumentException("Kachelmaße müssen positiv sein");
        }
    }

    /**
     * Klassisches 2:1-Raster.
     *
     * @return Mapper
     */
    public static IsoMotionMapper twoToOne() {
        return new IsoMotionMapper(2.0, 1.0);
    }

    /**
     * Rechnet gedrückte Tasten in eine normierte Weltrichtung um.
     *
     * @param up    Taste W
     * @param left  Taste A
     * @param down  Taste S
     * @param right Taste D
     * @return Einheitsvektor in Weltkoordinaten oder Nullvektor
     */
    public Vector worldDirection(boolean up, boolean left, boolean down, boolean right) {
        double sx = (right ? 1.0 : 0.0) - (left ? 1.0 : 0.0);
        double sy = (down ? 1.0 : 0.0) - (up ? 1.0 : 0.0);
        // Gestauchter Bildschirmvektor (sx, sy * h/w), geteilt durch die halben Kachelmaße: (sx, sy) * 2/w.
        double wx = (sx + sy) * 0.5;
        double wy = (sy - sx) * 0.5;
        double len = Math.hypot(wx, wy);
        return len == 0.0 ? new Vector(0.0, 0.0) : new Vector(wx / len, wy / len);
    }

    /**
     * Projiziert Weltkoordinaten samt Höhe auf den Bildschirm.
     *
     * @param wx     Welt X in Kacheln
     * @param wy     Welt Y in Kacheln
     * @param height Höhen-Offset in Bildschirmeinheiten (positiv = oben)
     * @return Bildschirmposition
     */
    public Vector toScreen(double wx, double wy, double height) {
        return new Vector((wx - wy) * tileWidth * 0.5, (wx + wy) * tileHeight * 0.5 - height);
    }

    /**
     * Umkehrung von {@link #toScreen} bei bekannter Höhe.
     *
     * @param sx     Bildschirm X
     * @param sy     Bildschirm Y
     * @param height Höhen-Offset
     * @return Weltposition in Kacheln
     */
    public Vector toWorld(double sx, double sy, double height) {
        double u = sx / (tileWidth * 0.5);
        double v = (sy + height) / (tileHeight * 0.5);
        return new Vector((u + v) * 0.5, (v - u) * 0.5);
    }
}

package de.swfdtf.graphics;

/**
 * Wählt für 2.5D-Figuren die passende Zeichnungsrichtung eines 8er- oder 16er-Sheets ({@code #1720}).
 *
 * <p>Index {@code 0} ist die Frontansicht; die Indizes zählen mit wachsendem Winkel
 * {@code Azimut(Kamera) − Blickrichtung(Figur)}. Gewechselt wird exakt an der Sektorgrenze (bei 8 Richtungen
 * ±22,5°). Nur die Rückkehr in den gerade verlassenen Sektor verlangt zusätzlich den Hysterese-Puffer, damit
 * Zittern an der Grenze nicht flackert.</p>
 */
public final class DirectionalSpriteSelector {

    private final int directions;
    private final double width;
    private final double hysteresisDegrees;
    private int current = -1;
    private int previous = -1;

    /**
     * Erzeugt eine Auswahl für eine Figur.
     *
     * @param directions        Anzahl Richtungen, 8 oder 16
     * @param hysteresisDegrees Puffer in Grad, kleiner als die halbe Sektorbreite
     * @throws IllegalArgumentException bei ungültigen Werten
     */
    public DirectionalSpriteSelector(int directions, double hysteresisDegrees) {
        if (directions != 8 && directions != 16) {
            throw new IllegalArgumentException("directions muss 8 oder 16 sein");
        }
        if (hysteresisDegrees < 0 || hysteresisDegrees >= 180.0 / directions) {
            throw new IllegalArgumentException("Hysterese außerhalb der halben Sektorbreite");
        }
        this.directions = directions;
        this.width = 360.0 / directions;
        this.hysteresisDegrees = hysteresisDegrees;
    }

    /**
     * Wählt den Sektor aus Figuren- und Kameraposition in der XZ-Ebene.
     *
     * @param facingDegrees Blickrichtung der Figur als Azimut {@code atan2(x, z)} in Grad
     * @param figureX       Figur X
     * @param figureZ       Figur Z
     * @param cameraX       Kamera X
     * @param cameraZ       Kamera Z
     * @return Sprite-Richtung {@code 0 .. directions−1}
     */
    public int select(double facingDegrees, double figureX, double figureZ, double cameraX, double cameraZ) {
        double azimuth = Math.toDegrees(Math.atan2(cameraX - figureX, cameraZ - figureZ));
        return selectAngle(azimuth - facingDegrees);
    }

    /**
     * Wählt den Sektor aus dem relativen Winkel.
     *
     * @param relativeDegrees Kamerawinkel relativ zur Blickrichtung
     * @return Sprite-Richtung {@code 0 .. directions−1}
     */
    public int selectAngle(double relativeDegrees) {
        double a = relativeDegrees % 360.0;
        a = a < 0 ? a + 360.0 : a;
        int raw = (int) Math.floor((a + width / 2) / width) % directions;
        if (current < 0) {
            current = raw;
        } else if (raw != current) {
            if (raw != previous || distanceFromSector(a, current) > hysteresisDegrees) {
                previous = current;
                current = raw;
            }
        }
        return current;
    }

    private double distanceFromSector(double angle, int sector) {
        double d = Math.abs(angle - sector * width) % 360.0;
        d = d > 180.0 ? 360.0 - d : d;
        return d - width / 2;
    }
}

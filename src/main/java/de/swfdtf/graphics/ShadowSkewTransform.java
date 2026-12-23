package de.swfdtf.graphics;

import de.swfdtf.math.KagayakiMath2D;

/**
 * Dynamische Schatten-Skewing-Transformation (Ziel {@code #1187}).
 *
 * <p>Der Bodenschatten eines Charakters wird mit der Sprunghöhe {@code h} linear kleiner
 * ({@code s = max(MIN_SCALE, 1 − shrink·h)}), entlang der Lichtrichtung verschoben ({@code offset = offset·h·L̂})
 * und entlang der horizontalen Bewegung geschert ({@code shear = skew·h·v̂x}). Das Ergebnis ist ein
 * {@link KagayakiMath2D.Mat3x2}.
 */
public final class ShadowSkewTransform {

    /** Untergrenze des Skalierungsfaktors, damit der Schatten nicht verschwindet. */
    static final double MIN_SCALE = 0.05;

    private final double shrinkPerUnit;
    private final double offsetPerUnit;
    private final double skewPerUnit;

    /**
     * Erzeugt die Transformation mit festen Koeffizienten.
     *
     * @param shrinkPerUnit Verkleinerung je Höheneinheit, nicht negativ
     * @param offsetPerUnit Verschiebung entlang des Lichtstrahls je Höheneinheit, nicht negativ
     * @param skewPerUnit Scherung je Höheneinheit, nicht negativ
     * @throws IllegalArgumentException bei negativen Koeffizienten
     */
    public ShadowSkewTransform(double shrinkPerUnit, double offsetPerUnit, double skewPerUnit) {
        if (shrinkPerUnit < 0 || offsetPerUnit < 0 || skewPerUnit < 0) {
            throw new IllegalArgumentException("Koeffizienten dürfen nicht negativ sein");
        }
        this.shrinkPerUnit = shrinkPerUnit;
        this.offsetPerUnit = offsetPerUnit;
        this.skewPerUnit = skewPerUnit;
    }

    /**
     * Berechnet die Schattenmatrix für einen Frame.
     *
     * @param jumpHeight Sprunghöhe, negative Werte werden als 0 behandelt
     * @param lightX x-Komponente der Lichtrichtung (vom Licht zum Boden), wird normiert
     * @param lightY y-Komponente der Lichtrichtung
     * @param moveX horizontale Bewegung des Charakters, Richtung wird normiert; 0 bedeutet keine Scherung
     * @param moveY vertikale Bewegung, nur für die Richtungsnormierung relevant
     * @param out Zielmatrix, wird überschrieben
     * @return {@code out}
     * @throws IllegalArgumentException wenn die Lichtrichtung der Nullvektor ist
     */
    public KagayakiMath2D.Mat3x2 compute(double jumpHeight, double lightX, double lightY,
                                         double moveX, double moveY, KagayakiMath2D.Mat3x2 out) {
        double h = Math.max(0.0, jumpHeight);
        double lightLength = Math.hypot(lightX, lightY);
        if (!(lightLength > 0)) {
            throw new IllegalArgumentException("Lichtrichtung darf kein Nullvektor sein");
        }
        double scale = Math.max(MIN_SCALE, 1.0 - shrinkPerUnit * h);
        double moveLength = Math.hypot(moveX, moveY);
        double unitMoveX = moveLength > 0 ? moveX / moveLength : 0.0;
        double shear = skewPerUnit * h * unitMoveX;
        double offset = offsetPerUnit * h;
        double tx = offset * lightX / lightLength;
        double ty = offset * lightY / lightLength;
        return out.set(scale, shear, 0.0, scale, tx, ty);
    }
}

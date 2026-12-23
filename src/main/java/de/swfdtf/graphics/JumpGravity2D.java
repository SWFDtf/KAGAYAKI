package de.swfdtf.graphics;

/**
 * Phasenabhängige Sprung-Schwerkraft ({@code #1087}): variable Sprunghöhe, Apex-Hangtime und Fast-Fall.
 *
 * <p>Die Schwerkraft beim Aufstieg mit losgelassener Taste wird aus der Sprunghöhe bei gehaltener Taste (inklusive
 * Hangtime) so berechnet, dass ein sofortiges Loslassen genau die halbe Höhe erreicht.</p>
 *
 * @param gravity        Grundschwerkraft in px/s² (positiv)
 * @param apexThreshold  Betrag der Y-Geschwindigkeit, unter dem die Hangtime gilt, in px/s
 * @param apexScale      Schwerkraftfaktor am Scheitel bei gehaltener Taste, in {@code (0, 1]}
 * @param fallScale      Schwerkraftfaktor beim Fallen
 */
public record JumpGravity2D(double gravity, double apexThreshold, double apexScale, double fallScale) {

    /**
     * Prüft die Parameter.
     *
     * @throws IllegalArgumentException bei nicht positiven Werten
     */
    public JumpGravity2D {
        if (!(gravity > 0.0) || !(apexThreshold >= 0.0) || !(apexScale > 0.0 && apexScale <= 1.0)
                || !(fallScale > 0.0)) {
            throw new IllegalArgumentException("Ungültige Sprungkurve");
        }
    }

    /**
     * Sprunghöhe bei dauerhaft gehaltener Taste.
     *
     * @param jumpSpeed Absprunggeschwindigkeit in px/s
     * @return Höhe in px
     */
    public double heldHeight(double jumpSpeed) {
        double t = Math.min(apexThreshold, jumpSpeed);
        return (jumpSpeed * jumpSpeed - t * t) / (2.0 * gravity) + t * t / (2.0 * gravity * apexScale);
    }

    /**
     * Aktuelle Schwerkraft.
     *
     * @param vy        Y-Geschwindigkeit (positiv = abwärts)
     * @param jumpHeld  {@code true}, solange die Sprungtaste gehalten wird
     * @param jumpSpeed Absprunggeschwindigkeit in px/s
     * @return Schwerkraft in px/s²
     */
    public double gravityAt(double vy, boolean jumpHeld, double jumpSpeed) {
        if (vy < 0.0 && !jumpHeld) {
            return jumpSpeed * jumpSpeed / heldHeight(jumpSpeed);
        }
        if (jumpHeld && Math.abs(vy) < apexThreshold) {
            return gravity * apexScale;
        }
        return vy > 0.0 ? gravity * fallScale : gravity;
    }
}

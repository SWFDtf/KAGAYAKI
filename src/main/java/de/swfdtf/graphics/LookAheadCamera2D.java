package de.swfdtf.graphics;

/**
 * Kamera mit Vorlauf in Laufrichtung, Richtungswechsel-Hysterese und Geschwindigkeitsglättung ({@code #1096}).
 *
 * <p>Solange sich der Spieler um weniger als die Flip-Deadzone vom weitesten Punkt in Laufrichtung zurückbewegt,
 * bleibt das Ziel unverändert. Erst darüber schwenkt der Vorlauf um. Die Kamera folgt dem Ziel kritisch
 * gedämpft.</p>
 */
public final class LookAheadCamera2D {

    private final double lead;
    private final double deadzone;
    private final double smoothTime;
    private int facing = 1;
    private double extreme;
    private double x;
    private double velocity;

    /**
     * Erzeugt eine Kamera mit Blick nach rechts.
     *
     * @param playerX    Startposition des Spielers
     * @param lead       Vorlaufstrecke
     * @param deadzone   Flip-Deadzone
     * @param smoothTime Glättungszeit in s (positiv)
     */
    public LookAheadCamera2D(double playerX, double lead, double deadzone, double smoothTime) {
        if (!(smoothTime > 0.0 && deadzone >= 0.0)) {
            throw new IllegalArgumentException("ungültige Parameter");
        }
        this.lead = lead;
        this.deadzone = deadzone;
        this.smoothTime = smoothTime;
        this.extreme = playerX;
        this.x = playerX + lead;
    }

    /**
     * Führt die Kamera nach.
     *
     * @param playerX Spielerposition
     * @param dt      Schrittweite in s
     * @return neue Kameraposition
     */
    public double update(double playerX, double dt) {
        double progress = (playerX - extreme) * facing;
        if (progress > 0.0) {
            extreme = playerX;
        } else if (-progress > deadzone) {
            facing = -facing;
            extreme = playerX;
        }
        double omega = 2.0 / smoothTime;
        double offset = x - targetX();
        double temp = (velocity + omega * offset) * dt;
        double decay = Math.exp(-omega * dt);
        velocity = (velocity - omega * temp) * decay;
        x = targetX() + (offset + temp) * decay;
        return x;
    }

    /**
     * Ungeglättetes Fokusziel.
     *
     * @return Ziel X
     */
    public double targetX() {
        return extreme + facing * lead;
    }

    /**
     * Kameraposition.
     *
     * @return X
     */
    public double x() {
        return x;
    }

    /**
     * Aktuelle Blickrichtung.
     *
     * @return {@code -1} oder {@code 1}
     */
    public int facing() {
        return facing;
    }
}

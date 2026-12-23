package de.swfdtf.graphics;

/**
 * Enterhaken-/Pendelsteuerung mit Seil-Längenbeschränkung, tangentialer Impulserhaltung und Aufrollen ({@code #1089}).
 *
 * <p>Bildschirmkoordinaten (Y nach unten). Bei straffem Seil wird im Winkelraum mit Runge-Kutta vierter Ordnung
 * integriert (energieerhaltend); wird die Seilspannung negativ, fliegt der Körper frei, bis das Seil wieder strafft.
 * Beim Straffen bleibt nur der tangentiale Geschwindigkeitsanteil erhalten.</p>
 */
public final class GrapplePendulum2D {

    private static final double MAX_SUBSTEP = 1.0 / 480.0;

    private final double anchorX;
    private final double anchorY;
    private final double gravity;
    private double length;
    private boolean taut = true;
    private double theta;
    private double omega;
    private double x;
    private double y;
    private double vx;
    private double vy;

    /**
     * Hängt den Körper an den Anker.
     *
     * @param anchorX Anker X
     * @param anchorY Anker Y
     * @param x       Körper X
     * @param y       Körper Y
     * @param vx      Geschwindigkeit X
     * @param vy      Geschwindigkeit Y
     * @param gravity Schwerkraft (positiv, abwärts)
     */
    public GrapplePendulum2D(double anchorX, double anchorY, double x, double y, double vx, double vy,
                             double gravity) {
        this.anchorX = anchorX;
        this.anchorY = anchorY;
        this.gravity = gravity;
        this.length = Math.hypot(x - anchorX, y - anchorY);
        if (!(length > 0.0)) {
            throw new IllegalArgumentException("Seillänge muss positiv sein");
        }
        attach(x, y, vx, vy);
    }

    private void attach(double px, double py, double pvx, double pvy) {
        theta = Math.atan2(px - anchorX, py - anchorY);
        // Tangente in Richtung wachsenden Winkels: (cos, -sin).
        omega = (pvx * Math.cos(theta) - pvy * Math.sin(theta)) / length;
        taut = true;
        sync();
    }

    private void sync() {
        double sin = Math.sin(theta);
        double cos = Math.cos(theta);
        x = anchorX + length * sin;
        y = anchorY + length * cos;
        vx = length * omega * cos;
        vy = -length * omega * sin;
    }

    /**
     * Simuliert einen Zeitschritt.
     *
     * @param dt Schrittweite in s
     */
    public void step(double dt) {
        int n = Math.max(1, (int) Math.ceil(dt / MAX_SUBSTEP));
        double h = dt / n;
        for (int i = 0; i < n; i++) {
            if (taut) {
                swing(h);
            } else {
                fly(h);
            }
        }
    }

    private void swing(double h) {
        double k1t = omega;
        double k1w = accel(theta);
        double k2t = omega + 0.5 * h * k1w;
        double k2w = accel(theta + 0.5 * h * k1t);
        double k3t = omega + 0.5 * h * k2w;
        double k3w = accel(theta + 0.5 * h * k2t);
        double k4t = omega + h * k3w;
        double k4w = accel(theta + h * k3t);
        theta += h / 6.0 * (k1t + 2.0 * k2t + 2.0 * k3t + k4t);
        omega += h / 6.0 * (k1w + 2.0 * k2w + 2.0 * k3w + k4w);
        sync();
        if (gravity * Math.cos(theta) + length * omega * omega < 0.0) {
            taut = false;
        }
    }

    private void fly(double h) {
        x += vx * h;
        y += vy * h + 0.5 * gravity * h * h;
        vy += gravity * h;
        double dx = x - anchorX;
        double dy = y - anchorY;
        if (Math.hypot(dx, dy) >= length && dx * vx + dy * vy > 0.0) {
            attach(x, y, vx, vy);
        }
    }

    private double accel(double angle) {
        return -gravity / length * Math.sin(angle);
    }

    /**
     * Rollt das Seil auf oder gibt Seil nach. Am straffen Seil bleibt der Drehimpuls erhalten.
     *
     * @param delta     gewünschte Längenänderung (negativ rollt auf)
     * @param minLength kleinste zulässige Länge (positiv)
     */
    public void reel(double delta, double minLength) {
        double next = Math.max(minLength, length + delta);
        if (taut) {
            omega *= (length / next) * (length / next);
            length = next;
            sync();
        } else {
            length = next;
        }
    }

    /**
     * Mechanische Energie je Masseeinheit; Nullniveau ist die Ankerhöhe.
     *
     * @return kinetische plus potenzielle Energie
     */
    public double energy() {
        return kineticEnergy() + potentialEnergy();
    }

    /**
     * Kinetische Energie je Masseeinheit.
     *
     * @return {@code v²/2}
     */
    public double kineticEnergy() {
        return 0.5 * (vx * vx + vy * vy);
    }

    /**
     * Potenzielle Energie je Masseeinheit bezogen auf den Anker.
     *
     * @return {@code -g · Höhe unter dem Anker}
     */
    public double potentialEnergy() {
        return -gravity * (y - anchorY);
    }

    /**
     * Körperposition X.
     *
     * @return X
     */
    public double x() {
        return x;
    }

    /**
     * Körperposition Y.
     *
     * @return Y
     */
    public double y() {
        return y;
    }

    /**
     * Geschwindigkeit X.
     *
     * @return X-Anteil
     */
    public double vx() {
        return vx;
    }

    /**
     * Geschwindigkeit Y.
     *
     * @return Y-Anteil
     */
    public double vy() {
        return vy;
    }

    /**
     * Aktuelle Seillänge.
     *
     * @return Länge
     */
    public double length() {
        return length;
    }

    /**
     * Ist das Seil gespannt?
     *
     * @return {@code true} beim Schwingen
     */
    public boolean isTaut() {
        return taut;
    }
}

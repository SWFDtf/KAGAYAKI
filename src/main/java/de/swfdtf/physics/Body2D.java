package de.swfdtf.physics;

/**
 * Starrkörper des 2D-Pfads ({@link PhysicsWorld2D}, {@code #3629}): Pose {@code (x, y, angle)}, skalare Trägheit
 * {@code I_z} und Form Kreis oder Quader – ohne 3D-Overhead (keine {@code Vec3}/{@code Quat}-Objekte, nur
 * {@code double}-Felder).
 *
 * <p>Masse 0 bedeutet statisch (unendliche Masse und Trägheit). Instanzen werden ausschließlich von der Welt erzeugt.
 * Nicht thread-sicher.</p>
 */
public final class Body2D {

    /** Form eines 2D-Körpers. */
    public enum ShapeType {
        /** Kreis um den Ursprung. */
        CIRCLE,
        /** Achsenparalleler Quader im Körperraum (rotiert mit {@code angle}). */
        BOX
    }

    final int id;
    final ShapeType type;
    final double halfWidth;
    final double halfHeight;
    final double boundingRadius;
    final double mass;
    final double invMass;
    final double inertia;
    final double invInertia;
    double x;
    double y;
    double angle;
    double vx;
    double vy;
    double omega;
    double cos = 1.0;
    double sin;
    double friction = 0.5;
    double restitution;

    Body2D(int id, ShapeType type, double halfWidth, double halfHeight, double mass, double x, double y,
           double angle) {
        this.id = id;
        this.type = type;
        this.halfWidth = halfWidth;
        this.halfHeight = halfHeight;
        this.boundingRadius = type == ShapeType.CIRCLE ? halfWidth : Math.hypot(halfWidth, halfHeight);
        this.mass = mass;
        this.invMass = mass == 0.0 ? 0.0 : 1.0 / mass;
        double i = mass == 0.0 ? 0.0 : type == ShapeType.CIRCLE
                ? 0.5 * mass * halfWidth * halfWidth
                : mass * (4.0 * halfWidth * halfWidth + 4.0 * halfHeight * halfHeight) / 12.0;
        this.inertia = i;
        this.invInertia = i == 0.0 ? 0.0 : 1.0 / i;
        this.x = x;
        this.y = y;
        setAngle(angle);
    }

    private void setAngle(double angle) {
        this.angle = angle;
        this.cos = Math.cos(angle);
        this.sin = Math.sin(angle);
    }

    /**
     * Stabile, aufsteigende Körper-ID.
     *
     * @return ID
     */
    public int id() {
        return id;
    }

    /**
     * Form des Körpers.
     *
     * @return Kreis oder Quader
     */
    public ShapeType shapeType() {
        return type;
    }

    /**
     * Prüft, ob der Körper statisch ist.
     *
     * @return {@code true} bei Masse 0
     */
    public boolean isStatic() {
        return invMass == 0.0;
    }

    /**
     * Masse.
     *
     * @return Masse in kg (0 = statisch)
     */
    public double mass() {
        return mass;
    }

    /**
     * Skalares Massenträgheitsmoment um die z-Achse {@code I_z}.
     *
     * @return {@code I_z} in kg·m² (0 = statisch)
     */
    public double inertia() {
        return inertia;
    }

    /**
     * Radius (Kreis) bzw. halbe Breite (Quader).
     *
     * @return halbe Ausdehnung in x
     */
    public double halfWidth() {
        return halfWidth;
    }

    /**
     * Halbe Höhe des Quaders (bei Kreisen gleich dem Radius).
     *
     * @return halbe Ausdehnung in y
     */
    public double halfHeight() {
        return halfHeight;
    }

    /**
     * X-Position des Schwerpunkts.
     *
     * @return x in Metern
     */
    public double x() {
        return x;
    }

    /**
     * Y-Position des Schwerpunkts.
     *
     * @return y in Metern
     */
    public double y() {
        return y;
    }

    /**
     * Drehwinkel gegen den Uhrzeigersinn.
     *
     * @return Winkel in Radiant
     */
    public double angle() {
        return angle;
    }

    /**
     * Lineare Geschwindigkeit in x.
     *
     * @return m/s
     */
    public double vx() {
        return vx;
    }

    /**
     * Lineare Geschwindigkeit in y.
     *
     * @return m/s
     */
    public double vy() {
        return vy;
    }

    /**
     * Winkelgeschwindigkeit.
     *
     * @return rad/s
     */
    public double omega() {
        return omega;
    }

    /**
     * Teleportiert den Körper.
     *
     * @param x     neue x-Position
     * @param y     neue y-Position
     * @param angle neuer Winkel in Radiant
     */
    public void setPose(double x, double y, double angle) {
        this.x = x;
        this.y = y;
        setAngle(angle);
    }

    /**
     * Setzt die Geschwindigkeiten (ignoriert für statische Körper).
     *
     * @param vx    lineare Geschwindigkeit in x
     * @param vy    lineare Geschwindigkeit in y
     * @param omega Winkelgeschwindigkeit
     */
    public void setVelocity(double vx, double vy, double omega) {
        if (!isStatic()) {
            this.vx = vx;
            this.vy = vy;
            this.omega = omega;
        }
    }

    /**
     * Reibungskoeffizient.
     *
     * @return Reibung
     */
    public double friction() {
        return friction;
    }

    /**
     * Setzt die Reibung (Kontakt: geometrisches Mittel beider Körper).
     *
     * @param friction Reibungskoeffizient (nicht negativ)
     */
    public void setFriction(double friction) {
        this.friction = friction;
    }

    /**
     * Restitution.
     *
     * @return Rückprallzahl
     */
    public double restitution() {
        return restitution;
    }

    /**
     * Setzt die Restitution (Kontakt: Maximum beider Körper).
     *
     * @param restitution Rückprallzahl {@code 0..1}
     */
    public void setRestitution(double restitution) {
        this.restitution = restitution;
    }

    /**
     * Kinetische Energie {@code ½·m·v² + ½·I_z·ω²}.
     *
     * @return Energie in Joule
     */
    public double kineticEnergy() {
        return 0.5 * mass * (vx * vx + vy * vy) + 0.5 * inertia * omega * omega;
    }
}

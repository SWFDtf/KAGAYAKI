package de.swfdtf.graphics;

import java.util.List;

/**
 * Räumlich begrenzte Kraftfelder: Förderbänder, Windtunnel, Drag- und Wirbelzonen ({@code #1094}).
 *
 * <p>Ein Feld wirkt, solange der Bezugspunkt eines Körpers in seinem Rechteck liegt.</p>
 *
 * @param kind  Art des Feldes
 * @param minX  linke Kante
 * @param minY  obere Kante
 * @param maxX  rechte Kante
 * @param maxY  untere Kante
 * @param x     Bandgeschwindigkeit bzw. Beschleunigung X; bei Drag der Beiwert je Sekunde; bei Wirbel die Stärke
 * @param y     Bandgeschwindigkeit bzw. Beschleunigung Y; sonst ungenutzt
 */
public record ForceField2D(Kind kind, double minX, double minY, double maxX, double maxY, double x, double y) {

    /** Art eines Feldes. */
    public enum Kind {
        /** Trägt den Körper mit fester Geschwindigkeit mit. */
        CONVEYOR,
        /** Konstante Beschleunigung (Wind). */
        ACCELERATION,
        /** Bremst proportional zur Geschwindigkeit. */
        DRAG,
        /** Tangentiale Beschleunigung um die Feldmitte. */
        VORTEX
    }

    /**
     * Wirkung aller Felder an einem Punkt.
     *
     * @param carryX mitführende Geschwindigkeit X
     * @param carryY mitführende Geschwindigkeit Y
     * @param ax     Beschleunigung X
     * @param ay     Beschleunigung Y
     */
    public record Effect(double carryX, double carryY, double ax, double ay) {
    }

    /**
     * Enthält das Feld den Punkt?
     *
     * @param px Punkt X
     * @param py Punkt Y
     * @return {@code true} innerhalb (Ränder inklusive)
     */
    public boolean contains(double px, double py) {
        return px >= minX && px <= maxX && py >= minY && py <= maxY;
    }

    /**
     * Summiert die Wirkung der Felder.
     *
     * @param fields Felder
     * @param px     Bezugspunkt X
     * @param py     Bezugspunkt Y
     * @param vx     Eigengeschwindigkeit X
     * @param vy     Eigengeschwindigkeit Y
     * @return Gesamtwirkung
     */
    public static Effect sample(List<ForceField2D> fields, double px, double py, double vx, double vy) {
        double cx = 0.0;
        double cy = 0.0;
        double ax = 0.0;
        double ay = 0.0;
        for (ForceField2D f : fields) {
            if (!f.contains(px, py)) {
                continue;
            }
            switch (f.kind) {
                case CONVEYOR -> {
                    cx += f.x;
                    cy += f.y;
                }
                case ACCELERATION -> {
                    ax += f.x;
                    ay += f.y;
                }
                case DRAG -> {
                    ax -= f.x * vx;
                    ay -= f.x * vy;
                }
                case VORTEX -> {
                    double dx = px - (f.minX + f.maxX) * 0.5;
                    double dy = py - (f.minY + f.maxY) * 0.5;
                    double d = Math.hypot(dx, dy);
                    if (d > 0.0) {
                        ax += -dy / d * f.x;
                        ay += dx / d * f.x;
                    }
                }
            }
        }
        return new Effect(cx, cy, ax, ay);
    }

    /**
     * Schritt eines {@link PlatformerMotor2D} durch die Felder. Bezugspunkt ist die Fußmitte; Bandbewegung wird mit
     * Kollision ausgeführt, ohne die Eigengeschwindigkeit zu verändern.
     *
     * @param motor       Motor
     * @param fields      Felder
     * @param dt          Schrittweite in s
     * @param moveX       horizontale Eingabe
     * @param jumpPressed Sprungtaste in diesem Tick
     */
    public static void step(PlatformerMotor2D motor, List<ForceField2D> fields, double dt, double moveX,
                            boolean jumpPressed) {
        Effect e = sample(fields, motor.x() + motor.width() * 0.5, motor.y() + motor.height(),
                motor.vx(), motor.vy());
        motor.setVelocity(motor.vx() + e.ax() * dt, motor.vy() + e.ay() * dt);
        motor.step(dt, moveX, jumpPressed);
        motor.carry(e.carryX() * dt, e.carryY() * dt);
    }
}

package de.swfdtf.graphics;

/**
 * Target-Lock-On mit tangentialer Strafe-Umkreisung (Ziel {@code #1191}).
 *
 * <p>Die Position liegt exakt auf dem Kreis um das Ziel: sie wird aus dem Winkel bestimmt und nicht durch
 * Euler-Schritte entlang der Tangente. Dadurch wächst der Abstand auch über viele Umläufe nicht. Die
 * Blickrichtung zeigt immer auf das Ziel.
 */
public final class TargetLockOrbit {

    private final double radius;
    private final double angularSpeed;
    private double angle;
    private double x;
    private double y;
    private double heading;

    /**
     * Erzeugt eine Umkreisung und setzt die Startposition auf das Ziel.
     *
     * @param radius Abstand zum Ziel, muss größer als 0 sein
     * @param angularSpeed Winkelgeschwindigkeit in rad/s; positiv gegen den Uhrzeigersinn
     * @param startAngle Startwinkel in rad
     * @param targetX Zielposition x
     * @param targetY Zielposition y
     * @throws IllegalArgumentException wenn {@code radius} nicht positiv ist
     */
    public TargetLockOrbit(double radius, double angularSpeed, double startAngle, double targetX, double targetY) {
        if (!(radius > 0)) {
            throw new IllegalArgumentException("radius muss größer als 0 sein");
        }
        this.radius = radius;
        this.angularSpeed = angularSpeed;
        this.angle = startAngle;
        place(targetX, targetY);
    }

    /**
     * Schreitet die Umkreisung um {@code dt} Sekunden fort und richtet sie auf das aktuelle Ziel aus.
     *
     * @param dt Zeitschritt in Sekunden
     * @param targetX aktuelle Zielposition x (kann sich bewegen)
     * @param targetY aktuelle Zielposition y
     */
    public void step(double dt, double targetX, double targetY) {
        angle += angularSpeed * dt;
        place(targetX, targetY);
    }

    private void place(double targetX, double targetY) {
        x = targetX + radius * Math.cos(angle);
        y = targetY + radius * Math.sin(angle);
        heading = Math.atan2(targetY - y, targetX - x);
    }

    /**
     * Liefert die x-Position des Agenten.
     *
     * @return x-Koordinate
     */
    public double x() {
        return x;
    }

    /**
     * Liefert die y-Position des Agenten.
     *
     * @return y-Koordinate
     */
    public double y() {
        return y;
    }

    /**
     * Liefert die Blickrichtung zum Ziel.
     *
     * @return Winkel in rad von der x-Achse aus
     */
    public double heading() {
        return heading;
    }

    /**
     * Liefert den Abstand zu einem Zielpunkt.
     *
     * @param targetX Zielposition x
     * @param targetY Zielposition y
     * @return euklidischer Abstand
     */
    public double distanceTo(double targetX, double targetY) {
        return Math.hypot(x - targetX, y - targetY);
    }
}

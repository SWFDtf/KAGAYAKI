package de.swfdtf.graphics;

/**
 * Top-Down-Fahrzeugphysik nach dem Einspurmodell mit Drift und Traktion ({@code #1092}).
 *
 * <p>Weltkoordinaten mit Winkeln im Bogenmaß, Längen in Metern. Vorder- und Hinterachse haben getrennten Seitengrip,
 * der an der Haftgrenze {@code mu · N} sättigt. Die Handbremse senkt den Grip hinten und bremst.</p>
 */
public final class BicycleVehicle2D {

    /**
     * Fahrzeugparameter.
     *
     * @param mass             Masse in kg
     * @param inertia          Gierträgheit in kg·m²
     * @param frontAxle        Abstand Schwerpunkt–Vorderachse in m
     * @param rearAxle         Abstand Schwerpunkt–Hinterachse in m
     * @param frontStiffness   Seitensteifigkeit vorn in N/rad
     * @param rearStiffness    Seitensteifigkeit hinten in N/rad
     * @param friction         Haftbeiwert
     * @param handbrakeGrip    Gripfaktor hinten bei Handbremse
     * @param engineForce      größte Antriebskraft in N
     * @param dragCoefficient  Luftwiderstand in N/(m/s)²
     */
    public record Config(double mass, double inertia, double frontAxle, double rearAxle, double frontStiffness,
                         double rearStiffness, double friction, double handbrakeGrip, double engineForce,
                         double dragCoefficient) {

        /**
         * Standardwerte eines Kompaktwagens.
         *
         * @return Konfiguration
         */
        public static Config defaults() {
            return new Config(1200.0, 1500.0, 1.2, 1.4, 80000.0, 80000.0, 1.0, 0.35, 6000.0, 0.8);
        }
    }

    private static final double GRAVITY = 9.81;
    private static final double MAX_SUBSTEP = 1.0 / 600.0;
    private static final double KINEMATIC_SPEED = 2.0;

    private final Config cfg;
    private double x;
    private double y;
    private double heading;
    private double forward;
    private double lateral;
    private double yawRate;

    /**
     * Erzeugt ein stehendes Fahrzeug im Ursprung.
     *
     * @param config Parameter
     */
    public BicycleVehicle2D(Config config) {
        this.cfg = config;
    }

    /**
     * Setzt die Längsgeschwindigkeit und löscht Quer- und Giergeschwindigkeit.
     *
     * @param speed m/s
     */
    public void setSpeed(double speed) {
        forward = speed;
        lateral = 0.0;
        yawRate = 0.0;
    }

    /**
     * Simuliert einen Zeitschritt.
     *
     * @param dt        Schrittweite in s
     * @param throttle  Gas in {@code [-1, 1]}
     * @param steer     Lenkwinkel in rad
     * @param handbrake Handbremse gezogen
     */
    public void step(double dt, double throttle, double steer, boolean handbrake) {
        int n = Math.max(1, (int) Math.ceil(dt / MAX_SUBSTEP));
        double h = dt / n;
        for (int i = 0; i < n; i++) {
            substep(h, Math.max(-1.0, Math.min(1.0, throttle)), steer, handbrake);
        }
    }

    private void substep(double h, double throttle, double steer, boolean handbrake) {
        double base = cfg.frontAxle() + cfg.rearAxle();
        double drive = throttle * cfg.engineForce() - cfg.dragCoefficient() * forward * Math.abs(forward);
        if (handbrake && forward != 0.0) {
            drive -= Math.signum(forward) * cfg.friction() * cfg.mass() * GRAVITY * 0.25;
        }
        if (Math.abs(forward) < KINEMATIC_SPEED) {
            // Bei Schritttempo ist das Reifenmodell steif und wird durch Kinematik ersetzt.
            forward += drive / cfg.mass() * h;
            yawRate = forward * Math.tan(steer) / base;
            lateral = yawRate * cfg.rearAxle();
        } else {
            double speed = Math.abs(forward);
            double slipFront = Math.atan2(lateral + cfg.frontAxle() * yawRate, speed) - steer * Math.signum(forward);
            double slipRear = Math.atan2(lateral - cfg.rearAxle() * yawRate, speed);
            double loadFront = cfg.mass() * GRAVITY * cfg.rearAxle() / base;
            double loadRear = cfg.mass() * GRAVITY * cfg.frontAxle() / base;
            double rearGrip = handbrake ? cfg.handbrakeGrip() : 1.0;
            double fyf = tyre(cfg.frontStiffness(), slipFront, cfg.friction() * loadFront);
            double fyr = tyre(cfg.rearStiffness() * rearGrip, slipRear, cfg.friction() * loadRear * rearGrip);
            double ax = (drive - fyf * Math.sin(steer)) / cfg.mass() + lateral * yawRate;
            double ay = (fyf * Math.cos(steer) + fyr) / cfg.mass() - forward * yawRate;
            double torque = cfg.frontAxle() * fyf * Math.cos(steer) - cfg.rearAxle() * fyr;
            forward += ax * h;
            lateral += ay * h;
            yawRate += torque / cfg.inertia() * h;
        }
        heading += yawRate * h;
        x += (forward * Math.cos(heading) - lateral * Math.sin(heading)) * h;
        y += (forward * Math.sin(heading) + lateral * Math.cos(heading)) * h;
    }

    private static double tyre(double stiffness, double slip, double limit) {
        return -Math.max(-limit, Math.min(limit, stiffness * slip));
    }

    /**
     * Schwimmwinkel zwischen Fahrzeuglängsachse und Fahrtrichtung.
     *
     * @return Winkel in rad
     */
    public double slipAngle() {
        return Math.atan2(lateral, Math.abs(forward));
    }

    /**
     * Position X.
     *
     * @return m
     */
    public double x() {
        return x;
    }

    /**
     * Position Y.
     *
     * @return m
     */
    public double y() {
        return y;
    }

    /**
     * Ausrichtung.
     *
     * @return rad
     */
    public double heading() {
        return heading;
    }

    /**
     * Längsgeschwindigkeit.
     *
     * @return m/s
     */
    public double forwardSpeed() {
        return forward;
    }

    /**
     * Giergeschwindigkeit.
     *
     * @return rad/s
     */
    public double yawRate() {
        return yawRate;
    }
}

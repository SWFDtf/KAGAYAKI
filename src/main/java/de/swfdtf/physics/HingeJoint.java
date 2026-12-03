package de.swfdtf.physics;

import de.swfdtf.math.Mat3;
import de.swfdtf.math.Vec3;

import java.nio.ByteBuffer;

/**
 * Scharniergelenk (Revolute) mit Winkel-Limits, Restitution und Motor ({@code #3639}).
 *
 * <p>Pivot und Achse sind im lokalen Raum beider Körper angegeben. Das Gelenk sperrt drei translatorische und zwei
 * rotatorische Freiheitsgrade; frei bleibt die Drehung um die gemeinsame Achse. Der Winkel ist die relative
 * Drehung von B gegenüber A um die Achse von A (rechte-Hand-Regel), gemessen ab der Anfangspose
 * ({@code angle() == 0} bei Erzeugung) und über {@code ±π} hinweg fortlaufend.</p>
 *
 * <p><b>Limit:</b> {@code [minAngle, maxAngle]} wird spekulativ auf Geschwindigkeitsebene durchgesetzt
 * (der Löser lässt höchstens den Rest bis zur Grenze pro Schritt zu) und anschließend auf Positionsebene
 * nachgeführt; dadurch gibt es auch bei hoher Winkelgeschwindigkeit praktisch kein Überschwingen. Eine
 * Restitution {@code e > 0} reflektiert die Aufprall-Winkelgeschwindigkeit (ab 1 rad/s) mit dem Faktor {@code e}.
 * <b>Motor:</b> treibt die relative Winkelgeschwindigkeit auf {@code targetVelocity} mit höchstens
 * {@code maxMotorTorque}.</p>
 */
public final class HingeJoint extends Joint {

    /** Mindest-Aufprallgeschwindigkeit (rad/s), ab der die Limit-Restitution greift. */
    private static final double RESTITUTION_THRESHOLD = 1.0;

    private final Vec3 localAxisA;
    private final Vec3 localAxisB;
    private final Vec3 referenceA;
    private final Vec3 referenceB;
    private boolean limitEnabled;
    private double lowerAngle;
    private double upperAngle;
    private double limitRestitution;
    private boolean motorEnabled;
    private double targetVelocity;
    private double maxMotorTorque;

    private double angle;
    private double lastRaw;
    private Vec3 axis = Vec3.UNIT_X;
    private Vec3 tangent1 = Vec3.UNIT_Y;
    private Vec3 tangent2 = Vec3.UNIT_Z;
    private double inv11;
    private double inv12;
    private double inv22;
    private double axialMass;
    private double lowerBias;
    private double upperBias;
    private boolean lowerBounce;
    private boolean upperBounce;
    private double angular1;
    private double angular2;
    private double lowerImpulse;
    private double upperImpulse;
    private double motorImpulse;

    /**
     * Erzeugt ein Scharnier.
     *
     * @param a          Körper A (z. B. Rahmen; statisch erlaubt)
     * @param b          Körper B (z. B. Tür/Pendel)
     * @param pivotA     Pivot im Körperraum von A
     * @param pivotB     Pivot im Körperraum von B
     * @param axisA      Drehachse im Körperraum von A (wird normiert)
     * @param axisB      Drehachse im Körperraum von B (wird normiert)
     */
    public HingeJoint(RigidBody a, RigidBody b, Vec3 pivotA, Vec3 pivotB, Vec3 axisA, Vec3 axisB) {
        super(a, b);
        this.localAxisA = axisA.normalize();
        this.localAxisB = axisB.normalize();
        if (localAxisA.lengthSquared() == 0.0 || localAxisB.lengthSquared() == 0.0) {
            throw new IllegalArgumentException("hinge axes must not be zero");
        }
        setAnchors(pivotA, pivotB);
        this.referenceA = localAxisA.anyPerpendicular();
        // B-Referenz: Welt-Referenz von A auf die Ebene senkrecht zur B-Achse projiziert → Anfangswinkel 0.
        Vec3 refWorld = a.orientation().rotate(referenceA);
        Vec3 axisBWorld = b.orientation().rotate(localAxisB);
        Vec3 projected = refWorld.sub(axisBWorld.scale(refWorld.dot(axisBWorld)));
        if (projected.lengthSquared() < 1e-12) {
            projected = axisBWorld.anyPerpendicular();
        }
        this.referenceB = b.orientation().inverseRotate(projected.normalize());
        this.lastRaw = rawAngle();
    }

    /**
     * Aktiviert das Winkel-Limit.
     *
     * @param minAngle untere Grenze in rad (relativ zur Anfangspose)
     * @param maxAngle obere Grenze in rad ({@code >= minAngle})
     */
    public void setLimits(double minAngle, double maxAngle) {
        if (!(maxAngle >= minAngle)) {
            throw new IllegalArgumentException("maxAngle must be >= minAngle");
        }
        this.lowerAngle = minAngle;
        this.upperAngle = maxAngle;
        this.limitEnabled = true;
        lowerImpulse = 0.0;
        upperImpulse = 0.0;
    }

    /** Deaktiviert das Winkel-Limit. */
    public void disableLimit() {
        limitEnabled = false;
        lowerImpulse = 0.0;
        upperImpulse = 0.0;
    }

    /**
     * Setzt die Restitution an den Limits (Standard 0).
     *
     * @param restitution Faktor {@code 0..1}
     */
    public void setLimitRestitution(double restitution) {
        if (!(restitution >= 0.0 && restitution <= 1.0)) {
            throw new IllegalArgumentException("restitution must be in [0, 1]");
        }
        this.limitRestitution = restitution;
    }

    /**
     * Aktiviert den Motor.
     *
     * @param targetVelocity  Ziel-Winkelgeschwindigkeit in rad/s (Vorzeichen = Drehsinn um die Achse von A)
     * @param maxMotorTorque  maximales Drehmoment in N·m (nicht negativ)
     */
    public void setMotor(double targetVelocity, double maxMotorTorque) {
        if (!(maxMotorTorque >= 0.0)) {
            throw new IllegalArgumentException("maxMotorTorque must be >= 0");
        }
        this.targetVelocity = targetVelocity;
        this.maxMotorTorque = maxMotorTorque;
        this.motorEnabled = true;
    }

    /** Deaktiviert den Motor. */
    public void disableMotor() {
        motorEnabled = false;
        motorImpulse = 0.0;
    }

    /**
     * Aktueller Gelenkwinkel.
     *
     * @return Winkel in rad relativ zur Anfangspose
     */
    public double angle() {
        return currentAngle();
    }

    /**
     * Relative Winkelgeschwindigkeit um die Gelenkachse.
     *
     * @return {@code (ωB − ωA)·achse} in rad/s
     */
    public double angularSpeed() {
        return relativeAngularVelocity().dot(rotate(a, localAxisA));
    }

    /**
     * Gibt an, ob ein Limit aktiv ist.
     *
     * @return {@code true} bei aktivem Limit
     */
    public boolean isLimitEnabled() {
        return limitEnabled;
    }

    private double rawAngle() {
        Vec3 axisWorld = rotate(a, localAxisA);
        Vec3 refA = rotate(a, referenceA);
        Vec3 refB = rotate(b, referenceB);
        return Math.atan2(axisWorld.dot(refA.cross(refB)), refA.dot(refB));
    }

    private double currentAngle() {
        return angle + wrap(rawAngle() - lastRaw);
    }

    @Override
    void prepare(double dt) {
        preparePoint();
        double raw = rawAngle();
        angle += wrap(raw - lastRaw);
        lastRaw = raw;
        axis = rotate(a, localAxisA);
        tangent1 = axis.anyPerpendicular();
        tangent2 = axis.cross(tangent1);
        Mat3 k = combinedInverseInertia();
        double k11 = tangent1.dot(k.transform(tangent1));
        double k12 = tangent1.dot(k.transform(tangent2));
        double k22 = tangent2.dot(k.transform(tangent2));
        double det = k11 * k22 - k12 * k12;
        if (det > 1e-300) {
            inv11 = k22 / det;
            inv12 = -k12 / det;
            inv22 = k11 / det;
        } else {
            inv11 = 0.0;
            inv12 = 0.0;
            inv22 = 0.0;
        }
        axialMass = inverseOrZero(axis.dot(k.transform(axis)));
        double speed = relativeAngularVelocity().dot(axis);
        lowerBounce = false;
        upperBounce = false;
        if (limitEnabled && limitRestitution > 0.0) {
            double toLower = angle - lowerAngle;
            double toUpper = upperAngle - angle;
            if (-speed > RESTITUTION_THRESHOLD && toLower <= -speed * dt) {
                lowerBounce = true;
                lowerBias = -limitRestitution * -speed;
            }
            if (speed > RESTITUTION_THRESHOLD && toUpper <= speed * dt) {
                upperBounce = true;
                upperBias = -limitRestitution * speed;
            }
        }
        // Warm-Start
        Vec3 warm = tangent1.scale(angular1).add(tangent2.scale(angular2))
                .add(axis.scale(lowerImpulse - upperImpulse + motorImpulse));
        applyAngular(warm);
    }

    @Override
    void solveVelocity(double dt) {
        double invDt = 1.0 / dt;
        if (motorEnabled) {
            double cdot = relativeAngularVelocity().dot(axis) - targetVelocity;
            double impulse = -axialMass * cdot;
            double max = maxMotorTorque * dt;
            double next = Math.max(-max, Math.min(max, motorImpulse + impulse));
            impulse = next - motorImpulse;
            motorImpulse = next;
            applyAngular(axis.scale(impulse));
        }
        if (limitEnabled) {
            double lowerC = angle - lowerAngle;
            double cdotLower = relativeAngularVelocity().dot(axis);
            double biasLower = lowerBounce ? lowerBias : Math.max(lowerC, 0.0) * invDt;
            double impulse = -axialMass * (cdotLower + biasLower);
            double next = Math.max(lowerImpulse + impulse, 0.0);
            impulse = next - lowerImpulse;
            lowerImpulse = next;
            applyAngular(axis.scale(impulse));

            double upperC = upperAngle - angle;
            double cdotUpper = -relativeAngularVelocity().dot(axis);
            double biasUpper = upperBounce ? upperBias : Math.max(upperC, 0.0) * invDt;
            impulse = -axialMass * (cdotUpper + biasUpper);
            next = Math.max(upperImpulse + impulse, 0.0);
            impulse = next - upperImpulse;
            upperImpulse = next;
            applyAngular(axis.scale(-impulse));
        }
        // Zwei Achsausrichtungs-Zeilen (senkrecht zur Achse): 2×2-Block.
        Vec3 w = relativeAngularVelocity();
        double c1 = w.dot(tangent1);
        double c2 = w.dot(tangent2);
        double l1 = -(inv11 * c1 + inv12 * c2);
        double l2 = -(inv12 * c1 + inv22 * c2);
        angular1 += l1;
        angular2 += l2;
        applyAngular(tangent1.scale(l1).add(tangent2.scale(l2)));
        solvePointVelocity();
    }

    @Override
    void solvePosition() {
        solvePointPosition();
        Mat3 k = combinedInverseInertia();
        Vec3 axisWorld = rotate(a, localAxisA);
        Vec3 axisB = rotate(b, localAxisB);
        Vec3 error = axisWorld.cross(axisB);
        double length = error.length();
        if (length > 1e-12) {
            if (length > MAX_ANGULAR_CORRECTION) {
                error = error.scale(MAX_ANGULAR_CORRECTION / length);
            }
            Vec3 t1 = axisWorld.anyPerpendicular();
            Vec3 t2 = axisWorld.cross(t1);
            double k11 = t1.dot(k.transform(t1));
            double k12 = t1.dot(k.transform(t2));
            double k22 = t2.dot(k.transform(t2));
            double det = k11 * k22 - k12 * k12;
            if (det > 1e-300) {
                double e1 = error.dot(t1);
                double e2 = error.dot(t2);
                double l1 = -(k22 * e1 - k12 * e2) / det;
                double l2 = -(-k12 * e1 + k11 * e2) / det;
                correctRotation(t1.scale(l1).add(t2.scale(l2)));
            }
        }
        if (limitEnabled) {
            axisWorld = rotate(a, localAxisA);
            double current = currentAngle();
            double delta = 0.0;
            if (current < lowerAngle) {
                delta = lowerAngle - current;
            } else if (current > upperAngle) {
                delta = upperAngle - current;
            }
            if (delta != 0.0) {
                delta = Math.max(-MAX_ANGULAR_CORRECTION, Math.min(MAX_ANGULAR_CORRECTION, delta));
                double mass = inverseOrZero(axisWorld.dot(combinedInverseInertia().transform(axisWorld)));
                correctRotation(axisWorld.scale(delta * mass));
            }
        }
    }

    @Override
    void writeState(ByteBuffer out) {
        super.writeState(out);
        out.putDouble(angle).putDouble(lastRaw).putDouble(lowerImpulse).putDouble(upperImpulse)
                .putDouble(motorImpulse).putDouble(angular1).putDouble(angular2);
    }

    @Override
    void readState(ByteBuffer in) {
        super.readState(in);
        angle = in.getDouble();
        lastRaw = in.getDouble();
        lowerImpulse = in.getDouble();
        upperImpulse = in.getDouble();
        motorImpulse = in.getDouble();
        angular1 = in.getDouble();
        angular2 = in.getDouble();
    }
}

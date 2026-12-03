package de.swfdtf.physics;

import de.swfdtf.math.Mat3;
import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.nio.ByteBuffer;

/**
 * Schubgelenk (Prismatic) mit Linear-Limits und Linear-Motor ({@code #3641}).
 *
 * <p>B gleitet entlang der lokalen Achse von A (Standard: lokale X-Achse). Gesperrt sind die komplette relative
 * Rotation (3 DOF, gegenüber der Anfangsorientierung) und die Translation senkrecht zur Achse (2 DOF); die Bewegung
 * entlang der Achse ist reibungsfrei, solange weder Limit noch Motor aktiv sind. Die Translation ist
 * {@code t = (ankerB − ankerA)·achse} in der Welt; das Limit {@code [minDistance, maxDistance]} und der Motor beziehen
 * sich auf {@code t}.</p>
 */
public final class SliderJoint extends Joint {

    private final Vec3 localAnchorA;
    private final Vec3 localAnchorB;
    private final Vec3 localAxis;
    private final Vec3 localPerp1;
    private final Vec3 localPerp2;
    private final Quat referenceRotation;
    private boolean limitEnabled;
    private double minDistance;
    private double maxDistance;
    private boolean motorEnabled;
    private double targetSpeed;
    private double maxMotorForce;

    private Vec3 axis = Vec3.UNIT_X;
    private Vec3 perp1 = Vec3.UNIT_Y;
    private Vec3 perp2 = Vec3.UNIT_Z;
    private Vec3 rA = Vec3.ZERO;
    private Vec3 rB = Vec3.ZERO;
    private Vec3 offsetA = Vec3.ZERO;
    private double translation;
    private double massAxis;
    private double massPerp1;
    private double massPerp2;
    private Mat3 rotationMass = Mat3.ZERO;
    private double impulsePerp1;
    private double impulsePerp2;
    private Vec3 rotationImpulse = Vec3.ZERO;
    private double lowerImpulse;
    private double upperImpulse;
    private double motorImpulse;

    /**
     * Erzeugt ein Schubgelenk entlang der lokalen X-Achse von A.
     *
     * @param a        Körper A (Schiene; statisch erlaubt)
     * @param b        Körper B (Schlitten)
     * @param anchorA  Ankerpunkt im Körperraum von A
     * @param anchorB  Ankerpunkt im Körperraum von B
     */
    public SliderJoint(RigidBody a, RigidBody b, Vec3 anchorA, Vec3 anchorB) {
        this(a, b, anchorA, anchorB, Vec3.UNIT_X);
    }

    /**
     * Erzeugt ein Schubgelenk entlang einer frei wählbaren lokalen Achse von A.
     *
     * @param a        Körper A (Schiene; statisch erlaubt)
     * @param b        Körper B (Schlitten)
     * @param anchorA  Ankerpunkt im Körperraum von A
     * @param anchorB  Ankerpunkt im Körperraum von B
     * @param axisA    Gleitachse im Körperraum von A (wird normiert)
     */
    public SliderJoint(RigidBody a, RigidBody b, Vec3 anchorA, Vec3 anchorB, Vec3 axisA) {
        super(a, b);
        if (axisA.lengthSquared() == 0.0) {
            throw new IllegalArgumentException("slider axis must not be zero");
        }
        this.localAnchorA = anchorA;
        this.localAnchorB = anchorB;
        this.localAxis = axisA.normalize();
        this.localPerp1 = localAxis.anyPerpendicular();
        this.localPerp2 = localAxis.cross(localPerp1);
        this.referenceRotation = a.orientation().conjugate().mul(b.orientation());
    }

    /**
     * Aktiviert das lineare Limit.
     *
     * @param minDistance untere Grenze der Translation in m
     * @param maxDistance obere Grenze in m ({@code >= minDistance})
     */
    public void setLimits(double minDistance, double maxDistance) {
        if (!(maxDistance >= minDistance)) {
            throw new IllegalArgumentException("maxDistance must be >= minDistance");
        }
        this.minDistance = minDistance;
        this.maxDistance = maxDistance;
        this.limitEnabled = true;
        lowerImpulse = 0.0;
        upperImpulse = 0.0;
    }

    /** Deaktiviert das lineare Limit. */
    public void disableLimit() {
        limitEnabled = false;
        lowerImpulse = 0.0;
        upperImpulse = 0.0;
    }

    /**
     * Aktiviert den Linear-Motor.
     *
     * @param targetSpeed   Zielgeschwindigkeit entlang der Achse in m/s
     * @param maxMotorForce maximale Kraft in N (nicht negativ)
     */
    public void setMotor(double targetSpeed, double maxMotorForce) {
        if (!(maxMotorForce >= 0.0)) {
            throw new IllegalArgumentException("maxMotorForce must be >= 0");
        }
        this.targetSpeed = targetSpeed;
        this.maxMotorForce = maxMotorForce;
        this.motorEnabled = true;
    }

    /** Deaktiviert den Linear-Motor. */
    public void disableMotor() {
        motorEnabled = false;
        motorImpulse = 0.0;
    }

    /**
     * Aktuelle Translation entlang der Achse.
     *
     * @return {@code (ankerB − ankerA)·achse} in m
     */
    public double translation() {
        Vec3 d = worldAnchorOnB().sub(worldAnchorOnA());
        return d.dot(rotate(a, localAxis));
    }

    /**
     * Abweichung senkrecht zur Achse (Soll: 0).
     *
     * @return Länge der Quer-Abweichung in m
     */
    public double lateralError() {
        Vec3 d = worldAnchorOnB().sub(worldAnchorOnA());
        Vec3 ax = rotate(a, localAxis);
        return d.sub(ax.scale(d.dot(ax))).length();
    }

    /**
     * Rotationsabweichung gegenüber der Anfangs-Relativorientierung (Soll: 0).
     *
     * @return Winkel in rad
     */
    public double rotationError() {
        return rotationErrorVector().length();
    }

    /**
     * Geschwindigkeit von B relativ zu A entlang der Achse.
     *
     * @return Geschwindigkeit in m/s
     */
    public double speed() {
        Vec3 ra = rotate(a, localAnchorA);
        Vec3 rb = rotate(b, localAnchorB);
        Vec3 relative = b.velocityAt(rb).sub(a.velocityAt(ra));
        return relative.dot(rotate(a, localAxis));
    }

    private Vec3 worldAnchorOnA() {
        return a.toWorld(localAnchorA);
    }

    private Vec3 worldAnchorOnB() {
        return b.toWorld(localAnchorB);
    }

    /** Kleine Drehung (Weltraum), die die Soll-Relativorientierung in die aktuelle von B überführt. */
    private Vec3 rotationErrorVector() {
        Quat target = a.orientation().mul(referenceRotation);
        Quat qe = b.orientation().mul(target.conjugate());
        double sign = qe.w() < 0.0 ? -2.0 : 2.0;
        return new Vec3(qe.x() * sign, qe.y() * sign, qe.z() * sign);
    }

    private void computeFrames() {
        rA = rotate(a, localAnchorA);
        rB = rotate(b, localAnchorB);
        Vec3 d = b.position().add(rB).sub(a.position().add(rA));
        offsetA = d.add(rA);
        axis = rotate(a, localAxis);
        perp1 = rotate(a, localPerp1);
        perp2 = rotate(a, localPerp2);
        translation = d.dot(axis);
    }

    private double rowMass(Vec3 n) {
        Vec3 s1 = offsetA.cross(n);
        Vec3 s2 = rB.cross(n);
        double m = a.inverseMass() + b.inverseMass()
                + s1.dot(a.inverseInertiaWorld().transform(s1)) + s2.dot(b.inverseInertiaWorld().transform(s2));
        return inverseOrZero(m);
    }

    private double rowVelocity(Vec3 n) {
        Vec3 s1 = offsetA.cross(n);
        Vec3 s2 = rB.cross(n);
        return n.dot(b.linearVelocity().sub(a.linearVelocity()))
                + s2.dot(b.angularVelocity()) - s1.dot(a.angularVelocity());
    }

    private void applyRow(Vec3 n, double lambda) {
        Vec3 s1 = offsetA.cross(n);
        Vec3 s2 = rB.cross(n);
        a.applyImpulse(n.scale(-lambda), Vec3.ZERO);
        a.applyAngularImpulse(s1.scale(-lambda));
        b.applyImpulse(n.scale(lambda), Vec3.ZERO);
        b.applyAngularImpulse(s2.scale(lambda));
    }

    private void correctRow(Vec3 n, double lambda) {
        Vec3 s1 = offsetA.cross(n);
        Vec3 s2 = rB.cross(n);
        a.correctPose(n.scale(-lambda * a.inverseMass()), a.inverseInertiaWorld().transform(s1).scale(-lambda));
        b.correctPose(n.scale(lambda * b.inverseMass()), b.inverseInertiaWorld().transform(s2).scale(lambda));
    }

    @Override
    void prepare(double dt) {
        computeFrames();
        massAxis = rowMass(axis);
        massPerp1 = rowMass(perp1);
        massPerp2 = rowMass(perp2);
        rotationMass = combinedInverseInertia().inverse();
        applyRow(perp1, impulsePerp1);
        applyRow(perp2, impulsePerp2);
        applyRow(axis, lowerImpulse - upperImpulse + motorImpulse);
        applyAngular(rotationImpulse);
    }

    @Override
    void solveVelocity(double dt) {
        if (motorEnabled) {
            double impulse = -massAxis * (rowVelocity(axis) - targetSpeed);
            double max = maxMotorForce * dt;
            double next = Math.max(-max, Math.min(max, motorImpulse + impulse));
            impulse = next - motorImpulse;
            motorImpulse = next;
            applyRow(axis, impulse);
        }
        if (limitEnabled) {
            double invDt = 1.0 / dt;
            double lowerC = translation - minDistance;
            double impulse = -massAxis * (rowVelocity(axis) + Math.max(lowerC, 0.0) * invDt);
            double next = Math.max(lowerImpulse + impulse, 0.0);
            impulse = next - lowerImpulse;
            lowerImpulse = next;
            applyRow(axis, impulse);

            double upperC = maxDistance - translation;
            impulse = -massAxis * (-rowVelocity(axis) + Math.max(upperC, 0.0) * invDt);
            next = Math.max(upperImpulse + impulse, 0.0);
            impulse = next - upperImpulse;
            upperImpulse = next;
            applyRow(axis, -impulse);
        }
        Vec3 lambda = rotationMass.transform(relativeAngularVelocity().negate());
        rotationImpulse = rotationImpulse.add(lambda);
        applyAngular(lambda);
        double l1 = -massPerp1 * rowVelocity(perp1);
        impulsePerp1 += l1;
        applyRow(perp1, l1);
        double l2 = -massPerp2 * rowVelocity(perp2);
        impulsePerp2 += l2;
        applyRow(perp2, l2);
    }

    @Override
    void solvePosition() {
        Vec3 error = rotationErrorVector();
        double length = error.length();
        if (length > 1e-12) {
            if (length > MAX_ANGULAR_CORRECTION) {
                error = error.scale(MAX_ANGULAR_CORRECTION / length);
            }
            correctRotation(combinedInverseInertia().inverse().transform(error.negate()));
        }
        computeFrames();
        if (limitEnabled) {
            double delta = 0.0;
            if (translation < minDistance) {
                delta = minDistance - translation;
            } else if (translation > maxDistance) {
                delta = maxDistance - translation;
            }
            if (delta != 0.0) {
                delta = Math.max(-MAX_LINEAR_CORRECTION, Math.min(MAX_LINEAR_CORRECTION, delta));
                correctRow(axis, delta * rowMass(axis));
                computeFrames();
            }
        }
        double c1 = b.position().add(rB).sub(a.position().add(rA)).dot(perp1);
        correctRow(perp1, -clampLinear(c1) * rowMass(perp1));
        computeFrames();
        double c2 = b.position().add(rB).sub(a.position().add(rA)).dot(perp2);
        correctRow(perp2, -clampLinear(c2) * rowMass(perp2));
    }

    private static double clampLinear(double value) {
        return Math.max(-MAX_LINEAR_CORRECTION, Math.min(MAX_LINEAR_CORRECTION, value));
    }

    @Override
    void writeState(ByteBuffer out) {
        super.writeState(out);
        out.putDouble(translation).putDouble(impulsePerp1).putDouble(impulsePerp2).putDouble(lowerImpulse)
                .putDouble(upperImpulse).putDouble(motorImpulse);
        PhysicsSnapshot.putVec(out, rotationImpulse);
    }

    @Override
    void readState(ByteBuffer in) {
        super.readState(in);
        translation = in.getDouble();
        impulsePerp1 = in.getDouble();
        impulsePerp2 = in.getDouble();
        lowerImpulse = in.getDouble();
        upperImpulse = in.getDouble();
        motorImpulse = in.getDouble();
        rotationImpulse = PhysicsSnapshot.getVec(in);
    }
}

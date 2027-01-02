package de.swfdtf.physics;

import de.swfdtf.math.Mat3;
import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.nio.ByteBuffer;

/**
 * Starres 6-DOF-Weld-Gelenk mit optionaler Compliance sowie {@code breakForce} und {@code breakTorque}
 * ({@code #3655}).
 *
 * <p>Sperrt alle drei translatorischen und drei rotatorischen Freiheitsgrade zwischen zwei Körpern. Optionale
 * Nachgiebigkeiten ({@link #setLinearCompliance(double)}, {@link #setAngularCompliance(double)}) machen die
 * Verbindung federnd weich (skaliert über {@code α / dt²}, wie bei XPBD). Überschreitet die gemessene Reaktionskraft
 * {@code |λ_lin| / dt} oder das Reaktionsmoment {@code |λ_ang| / dt} die konfigurierte Schwelle, wird das Gelenk
 * deterministisch am Ende der Geschwindigkeitsphase entfernt und löst {@link JointBreakListener#onJointBreak}
 * aus.</p>
 */
public final class FixedJoint extends Joint {

    private final Quat referenceRotation;
    private double linearCompliance;
    private double angularCompliance;
    private double breakForce = Double.POSITIVE_INFINITY;
    private double breakTorque = Double.POSITIVE_INFINITY;
    private boolean broken;
    private double lastForce;
    private double lastTorque;

    private Vec3 rA = Vec3.ZERO;
    private Vec3 rB = Vec3.ZERO;
    private Vec3 linearBias = Vec3.ZERO;
    private Vec3 angularBias = Vec3.ZERO;
    private double linearGamma;
    private double angularGamma;
    private Mat3 linearMassInverse = Mat3.ZERO;
    private Mat3 angularMassInverse = Mat3.ZERO;
    private Vec3 linearImpulse = Vec3.ZERO;
    private Vec3 angularImpulse = Vec3.ZERO;

    /**
     * Erzeugt ein starres Gelenk an einem gemeinsamen Weltanker.
     *
     * @param a           Körper A (statisch erlaubt)
     * @param b           Körper B
     * @param worldAnchor Verbindungspunkt im Weltraum
     */
    public FixedJoint(RigidBody a, RigidBody b, Vec3 worldAnchor) {
        this(a, b, a.toLocal(worldAnchor), b.toLocal(worldAnchor));
    }

    /**
     * Erzeugt ein starres Gelenk mit lokalen Ankerpunkten.
     *
     * @param a            Körper A (statisch erlaubt)
     * @param b            Körper B
     * @param localAnchorA Anker im Körperraum von A
     * @param localAnchorB Anker im Körperraum von B
     */
    public FixedJoint(RigidBody a, RigidBody b, Vec3 localAnchorA, Vec3 localAnchorB) {
        super(a, b);
        setAnchors(localAnchorA, localAnchorB);
        this.referenceRotation = a.orientation().conjugate().mul(b.orientation());
    }

    /**
     * Lineare Nachgiebigkeit {@code α} (m/N); {@code 0} = starr.
     *
     * @return Compliance in m/N
     */
    public double linearCompliance() {
        return linearCompliance;
    }

    /**
     * Setzt die lineare Nachgiebigkeit ({@code 0} = starr).
     *
     * @param compliance nicht negativer, endlicher Wert in m/N
     */
    public void setLinearCompliance(double compliance) {
        if (!(compliance >= 0.0) || Double.isInfinite(compliance)) {
            throw new IllegalArgumentException("linearCompliance must be finite and >= 0");
        }
        this.linearCompliance = compliance;
    }

    /**
     * Rotatorische Nachgiebigkeit {@code α} (rad/(N·m)); {@code 0} = starr.
     *
     * @return Compliance in rad/(N·m)
     */
    public double angularCompliance() {
        return angularCompliance;
    }

    /**
     * Setzt die rotatorische Nachgiebigkeit ({@code 0} = starr).
     *
     * @param compliance nicht negativer, endlicher Wert in rad/(N·m)
     */
    public void setAngularCompliance(double compliance) {
        if (!(compliance >= 0.0) || Double.isInfinite(compliance)) {
            throw new IllegalArgumentException("angularCompliance must be finite and >= 0");
        }
        this.angularCompliance = compliance;
    }

    /**
     * Konfigurierte Bruchkraft in Newton ({@link Double#POSITIVE_INFINITY} = unzerbrechlich).
     *
     * @return Bruchkraft in N
     */
    public double breakForce() {
        return breakForce;
    }

    /**
     * Setzt die Bruchkraft in Newton ({@link Double#POSITIVE_INFINITY} zum Deaktivieren).
     *
     * @param breakForce Schwelle {@code >= 0}
     */
    public void setBreakForce(double breakForce) {
        if (!(breakForce >= 0.0)) {
            throw new IllegalArgumentException("breakForce must be >= 0");
        }
        this.breakForce = breakForce;
    }

    /**
     * Konfiguriertes Bruchmoment in N·m ({@link Double#POSITIVE_INFINITY} = unzerbrechlich).
     *
     * @return Bruchmoment in N·m
     */
    public double breakTorque() {
        return breakTorque;
    }

    /**
     * Setzt das Bruchmoment in N·m ({@link Double#POSITIVE_INFINITY} zum Deaktivieren).
     *
     * @param breakTorque Schwelle {@code >= 0}
     */
    public void setBreakTorque(double breakTorque) {
        if (!(breakTorque >= 0.0)) {
            throw new IllegalArgumentException("breakTorque must be >= 0");
        }
        this.breakTorque = breakTorque;
    }

    /**
     * Gibt an, ob das Gelenk gebrochen ist.
     *
     * @return {@code true} nach Bruch
     */
    public boolean isBroken() {
        return broken;
    }

    /**
     * Reaktionskraft des letzten gelösten Schritts in Newton.
     *
     * @return Betrag der Kraft in N
     */
    public double lastForce() {
        return lastForce;
    }

    /**
     * Reaktionsmoment des letzten gelösten Schritts in N·m.
     *
     * @return Betrag des Moments in N·m
     */
    public double lastTorque() {
        return lastTorque;
    }

    /**
     * Aktueller Ankerabstand in Metern (Soll: 0).
     *
     * @return Positionsfehler in m
     */
    public double linearError() {
        return worldAnchorB().sub(worldAnchorA()).length();
    }

    /**
     * Aktueller Winkelfehler gegenüber der Anfangsorientierung in rad (Soll: 0).
     *
     * @return Rotationsfehler in rad
     */
    public double angularError() {
        return rotationErrorVector().length();
    }

    private Vec3 rotationErrorVector() {
        Quat target = a.orientation().mul(referenceRotation);
        Quat qe = b.orientation().mul(target.conjugate());
        double sign = qe.w() < 0.0 ? -2.0 : 2.0;
        return new Vec3(qe.x() * sign, qe.y() * sign, qe.z() * sign);
    }

    private Mat3 linearEffectiveMass(Vec3 anchorRA, Vec3 anchorRB) {
        double m = a.inverseMass() + b.inverseMass();
        Mat3 k = Mat3.diagonal(m, m, m);
        if (!a.isStatic()) {
            Mat3 s = Mat3.skew(anchorRA);
            k = k.add(s.mul(a.inverseInertiaWorld()).mul(s.transpose()));
        }
        if (!b.isStatic()) {
            Mat3 s = Mat3.skew(anchorRB);
            k = k.add(s.mul(b.inverseInertiaWorld()).mul(s.transpose()));
        }
        return k;
    }

    @Override
    void prepare(double dt) {
        rA = rotate(a, localAnchorA());
        rB = rotate(b, localAnchorB());
        double invDt2 = 1.0 / (dt * dt);
        linearGamma = linearCompliance > 0.0 ? linearCompliance * invDt2 : 0.0;
        angularGamma = angularCompliance > 0.0 ? angularCompliance * invDt2 : 0.0;
        Mat3 kLin = linearEffectiveMass(rA, rB);
        if (linearGamma > 0.0) {
            kLin = kLin.add(Mat3.diagonal(linearGamma, linearGamma, linearGamma));
            linearBias = b.position().add(rB).sub(a.position().add(rA)).scale(1.0 / dt);
        } else {
            linearBias = Vec3.ZERO;
        }
        linearMassInverse = kLin.inverse();
        Mat3 kAng = combinedInverseInertia();
        if (angularGamma > 0.0) {
            kAng = kAng.add(Mat3.diagonal(angularGamma, angularGamma, angularGamma));
            angularBias = rotationErrorVector().scale(1.0 / dt);
        } else {
            angularBias = Vec3.ZERO;
        }
        angularMassInverse = kAng.inverse();
        a.applyImpulse(linearImpulse.negate(), rA);
        b.applyImpulse(linearImpulse, rB);
        applyAngular(angularImpulse);
    }

    @Override
    void solveVelocity(double dt) {
        Vec3 cdotAng = relativeAngularVelocity().add(angularBias).addScaled(angularImpulse, angularGamma);
        Vec3 dAng = angularMassInverse.transform(cdotAng.negate());
        angularImpulse = angularImpulse.add(dAng);
        applyAngular(dAng);

        Vec3 cdotLin = b.velocityAt(rB).sub(a.velocityAt(rA)).add(linearBias).addScaled(linearImpulse, linearGamma);
        Vec3 dLin = linearMassInverse.transform(cdotLin.negate());
        linearImpulse = linearImpulse.add(dLin);
        a.applyImpulse(dLin.negate(), rA);
        b.applyImpulse(dLin, rB);
    }

    @Override
    void solvePosition() {
        if (linearCompliance == 0.0) {
            solvePointPosition();
        }
        if (angularCompliance == 0.0) {
            Vec3 error = rotationErrorVector();
            double length = error.length();
            if (length > 1e-12) {
                if (length > MAX_ANGULAR_CORRECTION) {
                    error = error.scale(MAX_ANGULAR_CORRECTION / length);
                }
                correctRotation(combinedInverseInertia().inverse().transform(error.negate()));
            }
        }
    }

    @Override
    boolean keepsBodiesAwake() {
        return super.keepsBodiesAwake() || linearCompliance > 0.0 || angularCompliance > 0.0;
    }

    @Override
    boolean checkBreak(double dt) {
        lastForce = linearImpulse.length() / dt;
        lastTorque = angularImpulse.length() / dt;
        if (!broken && (lastForce > breakForce || lastTorque > breakTorque)) {
            broken = true;
            return true;
        }
        return false;
    }

    @Override
    double reportedForce() {
        return lastForce;
    }

    @Override
    double reportedTorque() {
        return lastTorque;
    }

    @Override
    void writeState(ByteBuffer out) {
        super.writeState(out);
        PhysicsSnapshot.putVec(out, linearImpulse);
        PhysicsSnapshot.putVec(out, angularImpulse);
        out.putDouble(lastForce).putDouble(lastTorque).put((byte) (broken ? 1 : 0));
    }

    @Override
    void readState(ByteBuffer in) {
        super.readState(in);
        linearImpulse = PhysicsSnapshot.getVec(in);
        angularImpulse = PhysicsSnapshot.getVec(in);
        lastForce = in.getDouble();
        lastTorque = in.getDouble();
        broken = in.get() != 0;
    }
}

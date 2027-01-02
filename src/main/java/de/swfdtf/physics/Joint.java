package de.swfdtf.physics;

import de.swfdtf.math.Mat3;
import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.nio.ByteBuffer;

/**
 * Basis aller Gelenke ({@code #3639}–{@code #3641}): Sequential-Impulse-Gelenke zwischen zwei Körpern.
 *
 * <p>Der {@link PhysicsWorld}-Schritt bereitet jedes aktive Gelenk vor ({@link #prepare}: Jacobi-Daten, Warm-Start
 * mit den akkumulierten Impulsen), löst die Geschwindigkeitsbedingungen mit wechselnder Iterationsrichtung
 * (symmetrisches Gauss-Seidel, schnelle Ausbreitung entlang von Ketten) nach den Kontakten und korrigiert nach der
 * Positionsintegration verbliebene Positions-/Winkelfehler per nichtlinearem Gauss-Seidel
 * ({@link #solvePosition()}) direkt an der Pose, ohne Energie einzubringen. Gelenke zwischen zwei dynamischen
 * Körpern halten diese wach; verbundene Körper kollidieren standardmäßig nicht miteinander.</p>
 */
public abstract sealed class Joint permits HingeJoint, BallSocketJoint, SliderJoint, FixedJoint, DistanceJoint {

    /** Größte Positionskorrektur pro Iteration (m), verhindert Explosionen bei großen Anfangsfehlern. */
    static final double MAX_LINEAR_CORRECTION = 0.2;

    /** Größte Winkelkorrektur pro Iteration (rad). */
    static final double MAX_ANGULAR_CORRECTION = 0.2;

    final RigidBody a;
    final RigidBody b;
    private boolean collideConnected;

    // Punktbedingung (Hinge, Ball-Socket)
    private Vec3 localAnchorA = Vec3.ZERO;
    private Vec3 localAnchorB = Vec3.ZERO;
    private Vec3 pointImpulse = Vec3.ZERO;
    private Vec3 anchorRA = Vec3.ZERO;
    private Vec3 anchorRB = Vec3.ZERO;
    private Mat3 pointMassInverse = Mat3.ZERO;

    Joint(RigidBody a, RigidBody b) {
        if (a == null || b == null || a == b) {
            throw new IllegalArgumentException("a joint needs two distinct bodies");
        }
        this.a = a;
        this.b = b;
    }

    /**
     * Erster Körper.
     *
     * @return Körper A
     */
    public final RigidBody bodyA() {
        return a;
    }

    /**
     * Zweiter Körper.
     *
     * @return Körper B
     */
    public final RigidBody bodyB() {
        return b;
    }

    /**
     * Gibt an, ob die verbundenen Körper miteinander kollidieren (Standard {@code false}).
     *
     * @return {@code true}, wenn Kontakte zwischen A und B erzeugt werden
     */
    public final boolean isCollideConnected() {
        return collideConnected;
    }

    /**
     * Legt fest, ob die verbundenen Körper kollidieren. Muss vor {@link PhysicsWorld#addJoint(Joint)} gesetzt werden.
     *
     * @param collideConnected {@code true} = Kontakte zwischen A und B zulassen
     */
    public final void setCollideConnected(boolean collideConnected) {
        this.collideConnected = collideConnected;
    }

    /** Bereitet einen Schritt vor (Jacobi-Daten, Warm-Start). */
    abstract void prepare(double dt);

    /** Eine Geschwindigkeitsiteration. */
    abstract void solveVelocity(double dt);

    /** Eine Positionsiteration (direkte Posenkorrektur). */
    abstract void solvePosition();

    /** Gibt an, ob dieses Gelenk seine Körper vor dem Einschlafen schützt. */
    boolean keepsBodiesAwake() {
        return !a.isStatic() && !b.isStatic();
    }

    /** Prüft nach der Geschwindigkeitsphase, ob das Gelenk bricht ({@code #3655}). */
    boolean checkBreak(double dt) {
        return false;
    }

    /** Gemessene Reaktionskraft beim Bruch (N). */
    double reportedForce() {
        return 0.0;
    }

    /** Gemessenes Reaktionsmoment beim Bruch (N·m). */
    double reportedTorque() {
        return 0.0;
    }

    /** Schreibt die akkumulierten Impulse (Warm-Start-Zustand) in einen Snapshot ({@code #3648}). */
    void writeState(ByteBuffer out) {
        PhysicsSnapshot.putVec(out, pointImpulse);
    }

    /** Liest den von {@link #writeState(ByteBuffer)} geschriebenen Zustand. */
    void readState(ByteBuffer in) {
        pointImpulse = PhysicsSnapshot.getVec(in);
    }

    // ---------------------------------------------------------------------------------------------------------
    // Gemeinsame Punktbedingung: lokale Anker beider Körper fallen im Weltraum zusammen (3 DOF).
    // ---------------------------------------------------------------------------------------------------------

    final void setAnchors(Vec3 anchorA, Vec3 anchorB) {
        localAnchorA = anchorA;
        localAnchorB = anchorB;
    }

    /** Ankerpunkt auf A in Weltkoordinaten. */
    final Vec3 localAnchorA() {
        return localAnchorA;
    }

    final Vec3 localAnchorB() {
        return localAnchorB;
    }

    final Vec3 worldAnchorA() {
        return a.toWorld(localAnchorA);
    }

    /** Ankerpunkt auf B in Weltkoordinaten. */
    final Vec3 worldAnchorB() {
        return b.toWorld(localAnchorB);
    }

    final void preparePoint() {
        anchorRA = a.orientation().rotate(localAnchorA);
        anchorRB = b.orientation().rotate(localAnchorB);
        pointMassInverse = pointMass(anchorRA, anchorRB).inverse();
        a.applyImpulse(pointImpulse.negate(), anchorRA);
        b.applyImpulse(pointImpulse, anchorRB);
    }

    final void solvePointVelocity() {
        Vec3 cdot = b.velocityAt(anchorRB).sub(a.velocityAt(anchorRA));
        Vec3 lambda = pointMassInverse.transform(cdot.negate());
        pointImpulse = pointImpulse.add(lambda);
        a.applyImpulse(lambda.negate(), anchorRA);
        b.applyImpulse(lambda, anchorRB);
    }

    final void solvePointPosition() {
        Vec3 rA = a.orientation().rotate(localAnchorA);
        Vec3 rB = b.orientation().rotate(localAnchorB);
        Vec3 error = b.position().add(rB).sub(a.position().add(rA));
        double length = error.length();
        if (length < 1e-12) {
            return;
        }
        if (length > MAX_LINEAR_CORRECTION) {
            error = error.scale(MAX_LINEAR_CORRECTION / length);
        }
        Vec3 lambda = pointMass(rA, rB).inverse().transform(error.negate());
        a.correctPose(lambda.scale(-a.inverseMass()), a.inverseInertiaWorld().transform(rA.cross(lambda)).negate());
        b.correctPose(lambda.scale(b.inverseMass()), b.inverseInertiaWorld().transform(rB.cross(lambda)));
    }

    /** Effektive Massenmatrix {@code K = (mA⁻¹ + mB⁻¹)·I − [rA]×·IA⁻¹·[rA]× − [rB]×·IB⁻¹·[rB]×}. */
    private Mat3 pointMass(Vec3 rA, Vec3 rB) {
        double m = a.inverseMass() + b.inverseMass();
        Mat3 k = Mat3.diagonal(m, m, m);
        if (!a.isStatic()) {
            Mat3 s = Mat3.skew(rA);
            k = k.add(s.mul(a.inverseInertiaWorld()).mul(s.transpose()));
        }
        if (!b.isStatic()) {
            Mat3 s = Mat3.skew(rB);
            k = k.add(s.mul(b.inverseInertiaWorld()).mul(s.transpose()));
        }
        return k;
    }

    // ---------------------------------------------------------------------------------------------------------
    // Hilfen
    // ---------------------------------------------------------------------------------------------------------

    /** Summe der inversen Welt-Trägheitstensoren beider Körper. */
    final Mat3 combinedInverseInertia() {
        return a.inverseInertiaWorld().add(b.inverseInertiaWorld());
    }

    /** Reiner Drehimpuls {@code L}: positiv auf B, negativ auf A. */
    final void applyAngular(Vec3 impulse) {
        b.applyAngularImpulse(impulse);
        a.applyAngularImpulse(impulse.negate());
    }

    /** Direkte Drehkorrektur: {@code +IB⁻¹·L} auf B, {@code −IA⁻¹·L} auf A. */
    final void correctRotation(Vec3 impulse) {
        b.correctPose(Vec3.ZERO, b.inverseInertiaWorld().transform(impulse));
        a.correctPose(Vec3.ZERO, a.inverseInertiaWorld().transform(impulse).negate());
    }

    /** Relative Winkelgeschwindigkeit {@code ωB − ωA}. */
    final Vec3 relativeAngularVelocity() {
        return b.angularVelocity().sub(a.angularVelocity());
    }

    /** Dreht {@code v} in Weltkoordinaten mit der Orientierung von {@code body}. */
    static Vec3 rotate(RigidBody body, Vec3 v) {
        Quat q = body.orientation();
        return q.rotate(v);
    }

    /** Auf {@code [-π, π]} gewickelter Winkel. */
    static double wrap(double angle) {
        double w = angle;
        while (w > Math.PI) {
            w -= 2.0 * Math.PI;
        }
        while (w < -Math.PI) {
            w += 2.0 * Math.PI;
        }
        return w;
    }

    /** Kehrwert oder 0 für nicht positive Werte (statische Paare). */
    static double inverseOrZero(double value) {
        return value > 1e-300 ? 1.0 / value : 0.0;
    }
}

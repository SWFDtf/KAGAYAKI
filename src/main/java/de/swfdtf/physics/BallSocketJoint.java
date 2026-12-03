package de.swfdtf.physics;

import de.swfdtf.math.Mat3;
import de.swfdtf.math.Vec3;

import java.nio.ByteBuffer;

/**
 * Kugelgelenk (Spherical) mit optionalem Swing-Kegel-Limit ({@code #3640}).
 *
 * <p>Sperrt die drei translatorischen Freiheitsgrade: die Ankerpunkte beider Körper fallen zusammen; die
 * Rotation ist frei. Optional begrenzt {@link #setConeLimit(Vec3, Vec3, double)} den Winkel zwischen einer Achse
 * in A und einer Achse in B auf höchstens {@code maxAngle} (Schulter, Kette). Der Kegel wird wie die Hinge-Limits
 * spekulativ auf Geschwindigkeitsebene und danach auf Positionsebene durchgesetzt.</p>
 */
public final class BallSocketJoint extends Joint {

    private boolean coneEnabled;
    private Vec3 coneAxisA = Vec3.UNIT_Y;
    private Vec3 coneAxisB = Vec3.UNIT_Y;
    private double maxAngle;
    private double coneImpulse;
    private boolean coneActive;
    private Vec3 coneNormal = Vec3.ZERO;
    private double coneMass;
    private double coneAngle;
    private double compliance;

    /**
     * Erzeugt ein Kugelgelenk.
     *
     * @param a      Körper A (statisch erlaubt)
     * @param b      Körper B
     * @param pivotA Pivot im Körperraum von A
     * @param pivotB Pivot im Körperraum von B
     */
    public BallSocketJoint(RigidBody a, RigidBody b, Vec3 pivotA, Vec3 pivotB) {
        super(a, b);
        setAnchors(pivotA, pivotB);
    }

    /**
     * Setzt die Nachgiebigkeit {@code alpha} (m/N) der Punktbedingung. Wirkt nur im
     * {@link SolverMode#XPBD}-Modus: {@code 0} = hart, größere Werte machen das Gelenk weicher (physikalisch
     * skaliert über {@code alpha / dt²}, unabhängig von Substep-Zahl und Zeitschritt).
     *
     * @param compliance Nachgiebigkeit, nicht negativ
     */
    public void setCompliance(double compliance) {
        if (!(compliance >= 0.0) || Double.isInfinite(compliance)) {
            throw new IllegalArgumentException("compliance must be finite and >= 0");
        }
        this.compliance = compliance;
    }

    /**
     * Nachgiebigkeit der Punktbedingung (nur XPBD).
     *
     * @return {@code alpha} in m/N
     */
    public double compliance() {
        return compliance;
    }

    /**
     * Aktiviert das Swing-Kegel-Limit.
     *
     * @param axisA    Kegelachse im Körperraum von A (wird normiert)
     * @param axisB    Referenzachse im Körperraum von B (wird normiert); zeigt in Ruhe entlang der Kegelachse
     * @param maxAngle größter erlaubter Winkel zwischen den Achsen in rad ({@code 0 < maxAngle < π})
     */
    public void setConeLimit(Vec3 axisA, Vec3 axisB, double maxAngle) {
        if (!(maxAngle > 0.0 && maxAngle < Math.PI)) {
            throw new IllegalArgumentException("maxAngle must be in (0, pi)");
        }
        if (axisA.lengthSquared() == 0.0 || axisB.lengthSquared() == 0.0) {
            throw new IllegalArgumentException("cone axes must not be zero");
        }
        this.coneAxisA = axisA.normalize();
        this.coneAxisB = axisB.normalize();
        this.maxAngle = maxAngle;
        this.coneEnabled = true;
        this.coneImpulse = 0.0;
    }

    /** Deaktiviert das Kegel-Limit. */
    public void disableConeLimit() {
        coneEnabled = false;
        coneImpulse = 0.0;
    }

    /**
     * Abstand der beiden Pivot-Punkte in der Welt (Soll: 0).
     *
     * @return Pivot-Abweichung in Metern
     */
    public double pivotError() {
        return worldAnchorA().sub(worldAnchorB()).length();
    }

    /**
     * Aktueller Winkel zwischen den Kegelachsen.
     *
     * @return Winkel in rad ({@code 0} ohne Kegel-Limit)
     */
    public double coneAngle() {
        if (!coneEnabled) {
            return 0.0;
        }
        Vec3 aw = rotate(a, coneAxisA);
        Vec3 bw = rotate(b, coneAxisB);
        return Math.atan2(aw.cross(bw).length(), aw.dot(bw));
    }

    @Override
    void prepare(double dt) {
        preparePoint();
        coneActive = false;
        if (coneEnabled) {
            Vec3 aw = rotate(a, coneAxisA);
            Vec3 bw = rotate(b, coneAxisB);
            Vec3 cross = aw.cross(bw);
            double sin = cross.length();
            coneAngle = Math.atan2(sin, aw.dot(bw));
            if (sin > 1e-9) {
                coneNormal = cross.scale(1.0 / sin);
                Mat3 k = combinedInverseInertia();
                coneMass = inverseOrZero(coneNormal.dot(k.transform(coneNormal)));
                coneActive = true;
                applyAngular(coneNormal.scale(-coneImpulse));
                return;
            }
        }
        coneImpulse = 0.0;
    }

    @Override
    void solveVelocity(double dt) {
        if (coneActive) {
            double c = maxAngle - coneAngle;
            double rate = relativeAngularVelocity().dot(coneNormal);
            double bias = Math.max(c, 0.0) / dt;
            double impulse = coneMass * (rate - bias);
            double next = Math.max(coneImpulse + impulse, 0.0);
            impulse = next - coneImpulse;
            coneImpulse = next;
            applyAngular(coneNormal.scale(-impulse));
        }
        solvePointVelocity();
    }

    @Override
    void solvePosition() {
        solvePointPosition();
        if (coneEnabled) {
            Vec3 aw = rotate(a, coneAxisA);
            Vec3 bw = rotate(b, coneAxisB);
            Vec3 cross = aw.cross(bw);
            double sin = cross.length();
            double angle = Math.atan2(sin, aw.dot(bw));
            if (angle > maxAngle && sin > 1e-9) {
                Vec3 n = cross.scale(1.0 / sin);
                double delta = Math.max(-MAX_ANGULAR_CORRECTION, maxAngle - angle);
                double mass = inverseOrZero(n.dot(combinedInverseInertia().transform(n)));
                correctRotation(n.scale(delta * mass));
            }
        }
    }

    @Override
    void writeState(ByteBuffer out) {
        super.writeState(out);
        out.putDouble(coneImpulse).putDouble(coneMass).putDouble(coneAngle).put((byte) (coneActive ? 1 : 0));
        PhysicsSnapshot.putVec(out, coneNormal);
    }

    @Override
    void readState(ByteBuffer in) {
        super.readState(in);
        coneImpulse = in.getDouble();
        coneMass = in.getDouble();
        coneAngle = in.getDouble();
        coneActive = in.get() != 0;
        coneNormal = PhysicsSnapshot.getVec(in);
    }
}

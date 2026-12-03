package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * XPBD-Löser für Starrkörper ({@code #3642}) nach Müller et al., „Detailed Rigid Body Simulation with Extended
 * Position Based Dynamics“ (2020).
 *
 * <p>Ein Schritt wird in {@code n} Substeps der Länge {@code h = dt / n} zerlegt. Je Substep: Pose vorhersagen,
 * Kontakte neu erzeugen und in einigen Gauss-Seidel-Runden positionsbasiert lösen (Normalbedingung
 * {@code Δλ = -C / (w_A + w_B)}, Kugelgelenke mit Nachgiebigkeit {@code Δλ = (-C - α/h²·λ) / (w_A + w_B + α/h²)}),
 * Geschwindigkeiten aus der Positionsänderung ableiten und anschließend Coulomb-Reibung sowie Restitution auf
 * Geschwindigkeitsebene anwenden. Die Reihenfolge ist deterministisch (Körper-ID, Paare nach
 * {@code (idA, idB)}).</p>
 */
final class XpbdSolver {

    /** Standard-Löserrunden je Substep. */
    static final int DEFAULT_ITERATIONS = 4;

    /** Standard-Substepzahl. */
    static final int DEFAULT_SUBSTEPS = 10;

    /** Erkennungsabstand (m): Kontakte vor der Berührung werden mitgeführt, aber erst bei {@code d < 0} gelöst. */
    private static final double DETECTION_MARGIN = 0.02;

    /** Geschwindigkeit, unterhalb derer keine Restitution angewandt wird (m/s). */
    private static final double RESTITUTION_THRESHOLD = 0.5;

    private int substeps = DEFAULT_SUBSTEPS;
    private int iterations = DEFAULT_ITERATIONS;

    private static final class Contact {
        final ContactPoint point;
        final RigidBody a;
        final RigidBody b;
        double lambda;
        double approach;

        Contact(ContactPoint point, RigidBody a, RigidBody b) {
            this.point = point;
            this.a = a;
            this.b = b;
        }
    }

    int substeps() {
        return substeps;
    }

    void setIterations(int iterations) {
        if (iterations < 1) {
            throw new IllegalArgumentException("iterations must be >= 1");
        }
        this.iterations = iterations;
    }

    void setSubsteps(int substeps) {
        if (substeps < 1) {
            throw new IllegalArgumentException("substeps must be >= 1");
        }
        this.substeps = substeps;
    }

    /**
     * Führt einen Schritt aus.
     *
     * @param bodies  alle Körper (aufsteigende ID)
     * @param pairs   Broadphase-Paare, sortiert nach {@code (idA, idB)}, ohne statisch/statisch und Trigger
     * @param joints  Gelenke
     * @param gravity Schwerkraft
     * @param dt      Schrittweite
     */
    void step(List<RigidBody> bodies, List<RigidBody[]> pairs, List<Joint> joints, Vec3 gravity, double dt) {
        double h = dt / substeps;
        int maxId = bodies.isEmpty() ? 0 : bodies.get(bodies.size() - 1).id() + 1;
        Vec3[] prevPosition = new Vec3[maxId];
        Quat[] prevOrientation = new Quat[maxId];
        for (int s = 0; s < substeps; s++) {
            for (RigidBody b : bodies) {
                if (b.isStatic()) {
                    continue;
                }
                prevPosition[b.id()] = b.position();
                prevOrientation[b.id()] = b.orientation();
                b.integrateVelocity(gravity, h);
                b.integratePosition(h);
            }
            List<Contact> contacts = new ArrayList<>();
            for (RigidBody[] pair : pairs) {
                for (ContactPoint p : ContactGenerator.generate(pair[0], pair[1], DETECTION_MARGIN).points()) {
                    Contact c = new Contact(p, pair[0], pair[1]);
                    contacts.add(c);
                }
            }
            // Annäherungsgeschwindigkeit vor dem Lösen (für die Restitution).
            for (Contact c : contacts) {
                Vec3 n = c.point.normal();
                Vec3 rA = c.point.worldA().sub(c.a.position());
                Vec3 rB = c.point.worldB().sub(c.b.position());
                c.approach = c.b.velocityAt(rB).sub(c.a.velocityAt(rA)).dot(n);
            }
            double[] jointLambda = new double[joints.size()];
            for (int it = 0; it < iterations; it++) {
                for (int j = 0; j < jointLambda.length; j++) {
                    jointLambda[j] += solveJoint(joints.get(j), h, jointLambda[j]);
                }
                for (Contact c : contacts) {
                    solveContact(c);
                }
            }
            for (RigidBody b : bodies) {
                if (b.isStatic()) {
                    continue;
                }
                updateVelocity(b, prevPosition[b.id()], prevOrientation[b.id()], h);
            }
            for (Contact c : contacts) {
                if (c.lambda > 0.0) {
                    solveContactFriction(c, h);
                }
            }
            for (Contact c : contacts) {
                if (c.lambda > 0.0) {
                    solveContactNormalVelocity(c, h, gravity);
                }
            }
        }
    }

    private static void updateVelocity(RigidBody b, Vec3 prevPosition, Quat prevOrientation, double h) {
        b.setLinearVelocity(b.position().sub(prevPosition).scale(1.0 / h));
        Quat dq = b.orientation().mul(prevOrientation.conjugate());
        double sign = dq.w() >= 0.0 ? 1.0 : -1.0;
        b.setAngularVelocity(new Vec3(dq.x(), dq.y(), dq.z()).scale(2.0 * sign / h));
    }

    /** Verallgemeinerte inverse Masse einer Richtung {@code n} am Hebelarm {@code r}. */
    private static double generalizedInverseMass(RigidBody body, Vec3 r, Vec3 n) {
        if (body.isStatic()) {
            return 0.0;
        }
        Vec3 rn = r.cross(n);
        return body.inverseMass() + rn.dot(body.inverseInertiaWorld().transform(rn));
    }

    /** Wendet einen Positionsimpuls {@code p} an Körper A negativ, an Körper B positiv an. */
    private static void applyPositional(RigidBody a, RigidBody b, Vec3 rA, Vec3 rB, Vec3 p) {
        a.correctPose(p.scale(-a.inverseMass()), a.inverseInertiaWorld().transform(rA.cross(p)).negate());
        b.correctPose(p.scale(b.inverseMass()), b.inverseInertiaWorld().transform(rB.cross(p)));
    }

    /**
     * Löst ein Gelenk einmal.
     *
     * @param lambda in diesem Substep bereits akkumuliertes {@code λ} (nur Kugelgelenke)
     * @return Zuwachs {@code Δλ}
     */
    private double solveJoint(Joint joint, double h, double lambda) {
        if (!(joint instanceof BallSocketJoint ball)) {
            joint.solvePosition();
            return 0.0;
        }
        RigidBody a = joint.bodyA();
        RigidBody b = joint.bodyB();
        if (a.isStatic() && b.isStatic()) {
            return 0.0;
        }
        Vec3 rA = a.orientation().rotate(joint.localAnchorA());
        Vec3 rB = b.orientation().rotate(joint.localAnchorB());
        Vec3 error = b.position().add(rB).sub(a.position().add(rA));
        double length = error.length();
        if (length < 1e-12 && lambda == 0.0) {
            return 0.0;
        }
        Vec3 n = length < 1e-12 ? Vec3.UNIT_Y : error.scale(1.0 / length);
        double alpha = ball.compliance() / (h * h);
        double w = generalizedInverseMass(a, rA, n) + generalizedInverseMass(b, rB, n);
        if (w + alpha <= 0.0) {
            return 0.0;
        }
        double dLambda = (-length - alpha * lambda) / (w + alpha);
        applyPositional(a, b, rA, rB, n.scale(dLambda));
        return dLambda;
    }

    private void solveContact(Contact c) {
        ContactPoint p = c.point;
        RigidBody a = c.a;
        RigidBody b = c.b;
        p.refresh(a, b);
        double d = p.separation();
        if (d >= 0.0) {
            return;
        }
        Vec3 n = p.normal();
        Vec3 rA = p.worldA().sub(a.position());
        Vec3 rB = p.worldB().sub(b.position());
        double w = generalizedInverseMass(a, rA, n) + generalizedInverseMass(b, rB, n);
        if (w <= 0.0) {
            return;
        }
        double dLambda = -d / w;
        c.lambda += dLambda;
        applyPositional(a, b, rA, rB, n.scale(dLambda));
    }

    private void solveContactFriction(Contact c, double h) {
        ContactPoint p = c.point;
        RigidBody a = c.a;
        RigidBody b = c.b;
        p.refresh(a, b);
        Vec3 n = p.normal();
        Vec3 rA = p.worldA().sub(a.position());
        Vec3 rB = p.worldB().sub(b.position());
        Vec3 relative = b.velocityAt(rB).sub(a.velocityAt(rA));
        double vn = relative.dot(n);
        Vec3 vt = relative.sub(n.scale(vn));
        double wn = generalizedInverseMass(a, rA, n) + generalizedInverseMass(b, rB, n);
        double mu = Math.sqrt(a.friction() * b.friction());
        double speed = vt.length();
        if (speed > 1e-12 && wn > 0.0) {
            Vec3 t = vt.scale(1.0 / speed);
            double wt = generalizedInverseMass(a, rA, t) + generalizedInverseMass(b, rB, t);
            // Normale Relativgeschwindigkeitsänderung dieses Substeps ≈ w·λ/h begrenzt die Reibung (Coulomb).
            double limit = mu * wn * c.lambda / h;
            double change = Math.min(limit, speed);
            if (wt > 0.0) {
                Vec3 impulse = t.scale(-change / wt);
                b.applyImpulse(impulse, rB);
                a.applyImpulse(impulse.negate(), rA);
            }
        }
    }

    private void solveContactNormalVelocity(Contact c, double h, Vec3 gravity) {
        ContactPoint p = c.point;
        RigidBody a = c.a;
        RigidBody b = c.b;
        p.refresh(a, b);
        Vec3 n = p.normal();
        Vec3 rA = p.worldA().sub(a.position());
        Vec3 rB = p.worldB().sub(b.position());
        double wn = generalizedInverseMass(a, rA, n) + generalizedInverseMass(b, rB, n);
        // Restitution nur bei ausreichender Annäherungsgeschwindigkeit (verhindert Jitter im Ruhekontakt).
        double threshold = Math.max(RESTITUTION_THRESHOLD, 2.0 * gravity.length() * h);
        double e = Math.max(a.restitution(), b.restitution());
        if (e > 0.0 && c.approach < -threshold && wn > 0.0) {
            double target = -e * c.approach;
            double current = b.velocityAt(rB).sub(a.velocityAt(rA)).dot(n);
            if (target > current) {
                Vec3 impulse = n.scale((target - current) / wn);
                b.applyImpulse(impulse, rB);
                a.applyImpulse(impulse.negate(), rA);
            }
        }
    }
}

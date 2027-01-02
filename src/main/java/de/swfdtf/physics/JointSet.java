package de.swfdtf.physics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Verwaltung und Löser aller Gelenke einer {@link PhysicsWorld} ({@code #3639}–{@code #3641}).
 *
 * <p>Hält die Gelenke in Einfügereihenfolge, die Menge der kollisionsfreien Körperpaare und die Iterationszahlen.
 * Die Geschwindigkeitsiterationen laufen abwechselnd vorwärts und rückwärts über die Gelenke.</p>
 */
final class JointSet {

    private final List<Joint> joints = new ArrayList<>();
    private final List<Joint> activeJoints = new ArrayList<>();
    private final Map<Long, Integer> noCollide = new HashMap<>();
    private int velocityIterations = 30;
    private int positionIterations = 10;
    private JointBreakListener breakListener;

    void setBreakListener(JointBreakListener listener) {
        this.breakListener = listener;
    }

    boolean isEmpty() {
        return joints.isEmpty();
    }

    void setIterations(int velocity, int position) {
        if (velocity < 1 || position < 0) {
            throw new IllegalArgumentException("iterations must be >= 1 (velocity) and >= 0 (position)");
        }
        velocityIterations = velocity;
        positionIterations = position;
    }

    void add(Joint joint) {
        joints.add(joint);
        if (!joint.isCollideConnected()) {
            noCollide.merge(key(joint.a, joint.b), 1, Integer::sum);
        }
    }

    void remove(Joint joint) {
        if (joints.remove(joint) && !joint.isCollideConnected()) {
            noCollide.computeIfPresent(key(joint.a, joint.b), (k, n) -> n == 1 ? null : n - 1);
        }
    }

    void removeBody(RigidBody body) {
        for (Joint joint : new ArrayList<>(joints)) {
            if (joint.a == body || joint.b == body) {
                remove(joint);
            }
        }
    }

    List<Joint> list() {
        return Collections.unmodifiableList(joints);
    }

    boolean suppressesContact(RigidBody x, RigidBody y) {
        return !noCollide.isEmpty() && noCollide.containsKey(key(x, y));
    }

    /** Verhindert, dass Körper dynamisch verbundener oder nachgiebiger Gelenke einschlafen. */
    void keepAwake() {
        for (Joint joint : joints) {
            if (joint.keepsBodiesAwake()) {
                joint.a.resetSleepTimer();
                joint.b.resetSleepTimer();
            }
        }
    }

    void solveVelocities(double dt) {
        activeJoints.clear();
        for (Joint joint : joints) {
            if (joint.a.isActive() || joint.b.isActive()) {
                joint.a.wakeUp();
                joint.b.wakeUp();
                activeJoints.add(joint);
            }
        }
        int n = activeJoints.size();
        if (n == 0) {
            return;
        }
        for (int i = 0; i < n; i++) {
            activeJoints.get(i).prepare(dt);
        }
        solveVelocityIterations(dt);
    }

    /** Zusätzliche Geschwindigkeitsiterationen ohne erneutes Prepare (für gekoppelte Spekulativ-Pässe). */
    void solveCoupledVelocities(double dt) {
        solveVelocityIterations(dt);
    }

    private void solveVelocityIterations(double dt) {
        int n = activeJoints.size();
        for (int iteration = 0; iteration < velocityIterations; iteration++) {
            if ((iteration & 1) == 0) {
                for (int i = 0; i < n; i++) {
                    activeJoints.get(i).solveVelocity(dt);
                }
            } else {
                for (int i = n - 1; i >= 0; i--) {
                    activeJoints.get(i).solveVelocity(dt);
                }
            }
        }
    }

    /** Entfernt alle in diesem Schritt gebrochenen Gelenke und benachrichtigt den Listener deterministisch. */
    void checkBreaks(double dt) {
        int n = activeJoints.size();
        if (n == 0) {
            return;
        }
        List<Joint> broken = null;
        for (int i = 0; i < n; i++) {
            Joint joint = activeJoints.get(i);
            if (joint.checkBreak(dt)) {
                if (broken == null) {
                    broken = new ArrayList<>();
                }
                broken.add(joint);
            }
        }
        if (broken == null) {
            return;
        }
        for (Joint joint : broken) {
            activeJoints.remove(joint);
            remove(joint);
            joint.a.wakeUp();
            joint.b.wakeUp();
            joint.a.resetSleepTimer();
            joint.b.resetSleepTimer();
            if (breakListener != null) {
                breakListener.onJointBreak(joint, joint.reportedForce(), joint.reportedTorque());
            }
        }
    }

    void solvePositions() {
        int n = activeJoints.size();
        for (int iteration = 0; iteration < positionIterations; iteration++) {
            if ((iteration & 1) == 0) {
                for (int i = 0; i < n; i++) {
                    activeJoints.get(i).solvePosition();
                }
            } else {
                for (int i = n - 1; i >= 0; i--) {
                    activeJoints.get(i).solvePosition();
                }
            }
        }
    }

    private static long key(RigidBody x, RigidBody y) {
        int lo = Math.min(x.id(), y.id());
        int hi = Math.max(x.id(), y.id());
        return ((long) lo << 32) | (hi & 0xFFFF_FFFFL);
    }
}

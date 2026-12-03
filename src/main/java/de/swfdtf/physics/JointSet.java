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

    /** Verhindert, dass Körper dynamisch verbundener Gelenke einschlafen. */
    void keepAwake() {
        for (Joint joint : joints) {
            if (!joint.a.isStatic() && !joint.b.isStatic()) {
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

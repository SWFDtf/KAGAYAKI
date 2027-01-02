package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;

import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Binäres Snapshot-Format des {@link PhysicsWorld}-Zustands für Rollback und Speichern ({@code #3648}).
 *
 * <p>Layout (Big-Endian, {@code double} als Rohbits, damit auch {@code -0.0} und NaN-Muster erhalten bleiben):
 * Kopf ({@code MAGIC}, {@code VERSION}, Anzahl Körper/Manifolds/Gelenke, Schrittzähler, Warm-Start-Zähler), dann je
 * Körper (ID, Pose samt Vorgänger-Pose, Geschwindigkeiten, Pseudo-Geschwindigkeiten, Schlafzustand samt
 * Island-Anführer, Ruhe-Zeitgeber), je Manifold (Körper-IDs, Punkte mit lokalen Ankern, Normale, Impulsen,
 * Warm-Start-Flag) und je Gelenk (Typ, Körper-IDs, akkumulierte Impulse und Winkelverfolgung).</p>
 *
 * <p>Nicht gesichert wird die <em>Konfiguration</em> (Formen, Massen, Material, Gelenk-Grenzen, Iterationszahlen,
 * Schwerkraft): Eine Wiederherstellung setzt eine Welt voraus, die mit denselben Körpern (gleiche IDs) und Gelenken
 * aufgebaut wurde. Die Broadphase ist abgeleiteter Zustand und wird beim Wiederherstellen neu aufgebaut.</p>
 */
final class PhysicsSnapshot {

    private static final int MAGIC = 0x4B50534E; // "KPSN"
    private static final int VERSION = 1;
    private static final int HEADER_BYTES = 4 * 5 + 8 * 3;
    private static final int BODY_BYTES = 4 + RigidBody.STATE_BYTES;
    private static final int POINT_BYTES = 4 + 8 * 19 + 1;
    private static final int MANIFOLD_BYTES = 4 + 4 + 8 + 1 + 1 + ContactManifold.MAX_POINTS * POINT_BYTES;
    private static final int JOINT_BYTES = 1 + 4 + 4 + 8 * 32;

    private PhysicsSnapshot() {
    }

    static ByteBuffer write(PhysicsWorld world, long warmHits, long warmCandidates) {
        List<RigidBody> bodies = world.bodies();
        List<ContactManifold> manifolds = world.manifolds();
        List<Joint> joints = world.joints();
        ByteBuffer out = ByteBuffer.allocate(HEADER_BYTES + bodies.size() * BODY_BYTES
                + manifolds.size() * MANIFOLD_BYTES + joints.size() * JOINT_BYTES);
        out.putInt(MAGIC).putInt(VERSION).putInt(bodies.size()).putInt(manifolds.size()).putInt(joints.size());
        out.putLong(world.stepCount()).putLong(warmHits).putLong(warmCandidates);
        for (RigidBody b : bodies) {
            out.putInt(b.id());
            b.writeState(out);
        }
        for (ContactManifold m : manifolds) {
            out.putInt(m.bodyA().id()).putInt(m.bodyB().id()).putDouble(m.breakingThreshold());
            out.put((byte) m.pointCount()).put((byte) (m.sliding ? 1 : 0));
            for (int i = 0; i < m.pointCount(); i++) {
                ContactPoint p = m.point(i);
                out.putInt(p.featureId());
                putVec(out, p.localA());
                putVec(out, p.localB());
                putVec(out, p.worldA());
                putVec(out, p.worldB());
                putVec(out, p.normal());
                out.putDouble(p.separation()).putDouble(p.normalImpulse).putDouble(p.tangentImpulse1)
                        .putDouble(p.tangentImpulse2);
                out.put((byte) (p.warmStarted() ? 1 : 0));
            }
        }
        for (Joint j : joints) {
            out.put(jointType(j)).putInt(j.bodyA().id()).putInt(j.bodyB().id());
            j.writeState(out);
        }
        return ByteBuffer.wrap(Arrays.copyOf(out.array(), out.position()));
    }

    /** Liest einen Snapshot und wendet ihn auf die Welt an. */
    static void read(PhysicsWorld world, ByteBuffer in) {
        try {
            readUnchecked(world, in);
        } catch (BufferUnderflowException e) {
            throw new IllegalArgumentException("snapshot is truncated", e);
        }
    }

    private static void readUnchecked(PhysicsWorld world, ByteBuffer in) {
        if (in.getInt() != MAGIC) {
            throw new IllegalArgumentException("not a physics snapshot");
        }
        if (in.getInt() != VERSION) {
            throw new IllegalArgumentException("unsupported snapshot version");
        }
        List<RigidBody> bodies = world.bodies();
        List<Joint> joints = world.joints();
        int bodyCount = in.getInt();
        int manifoldCount = in.getInt();
        int jointCount = in.getInt();
        if (bodyCount != bodies.size() || jointCount != joints.size()) {
            throw new IllegalArgumentException("snapshot does not match the world structure (bodies "
                    + bodyCount + "/" + bodies.size() + ", joints " + jointCount + "/" + joints.size() + ")");
        }
        long stepCount = in.getLong();
        long warmHits = in.getLong();
        long warmCandidates = in.getLong();
        Map<Integer, RigidBody> byId = new HashMap<>();
        Map<Integer, List<RigidBody>> groups = new HashMap<>();
        for (RigidBody b : bodies) {
            if (in.getInt() != b.id()) {
                throw new IllegalArgumentException("snapshot body ids do not match the world");
            }
            byId.put(b.id(), b);
            int leader = b.readState(in);
            if (leader >= 0) {
                groups.computeIfAbsent(leader, k -> new ArrayList<>()).add(b);
            }
        }
        for (List<RigidBody> group : groups.values()) {
            for (RigidBody b : group) {
                b.setSleepGroup(group);
            }
        }
        List<ContactManifold> manifolds = new ArrayList<>(manifoldCount);
        for (int i = 0; i < manifoldCount; i++) {
            RigidBody a = byId.get(in.getInt());
            RigidBody b = byId.get(in.getInt());
            if (a == null || b == null) {
                throw new IllegalArgumentException("snapshot manifold references an unknown body");
            }
            ContactManifold m = new ContactManifold(a, b, in.getDouble());
            int count = in.get();
            m.sliding = in.get() != 0;
            List<ContactPoint> points = new ArrayList<>(count);
            for (int k = 0; k < count; k++) {
                int feature = in.getInt();
                Vec3 localA = getVec(in);
                Vec3 localB = getVec(in);
                Vec3 worldA = getVec(in);
                Vec3 worldB = getVec(in);
                Vec3 normal = getVec(in);
                double separation = in.getDouble();
                double normalImpulse = in.getDouble();
                double tangent1 = in.getDouble();
                double tangent2 = in.getDouble();
                points.add(new ContactPoint(feature, localA, localB, worldA, worldB, normal, separation,
                        normalImpulse, tangent1, tangent2, in.get() != 0));
            }
            m.restorePoints(points);
            manifolds.add(m);
        }
        for (Joint j : joints) {
            if (in.get() != jointType(j) || in.getInt() != j.bodyA().id() || in.getInt() != j.bodyB().id()) {
                throw new IllegalArgumentException("snapshot joints do not match the world");
            }
            j.readState(in);
        }
        world.restoreState(stepCount, warmHits, warmCandidates, manifolds);
    }

    private static byte jointType(Joint joint) {
        if (joint instanceof HingeJoint) {
            return 0;
        }
        if (joint instanceof BallSocketJoint) {
            return 1;
        }
        if (joint instanceof SliderJoint) {
            return 2;
        }
        return (byte) (joint instanceof FixedJoint ? 3 : 4);
    }

    static void putVec(ByteBuffer out, Vec3 v) {
        out.putDouble(v.x()).putDouble(v.y()).putDouble(v.z());
    }

    static Vec3 getVec(ByteBuffer in) {
        return new Vec3(in.getDouble(), in.getDouble(), in.getDouble());
    }

    static void putQuat(ByteBuffer out, Quat q) {
        out.putDouble(q.x()).putDouble(q.y()).putDouble(q.z()).putDouble(q.w());
    }

    static Quat getQuat(ByteBuffer in) {
        return new Quat(in.getDouble(), in.getDouble(), in.getDouble(), in.getDouble());
    }
}

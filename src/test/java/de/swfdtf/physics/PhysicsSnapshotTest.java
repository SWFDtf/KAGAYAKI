package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #3648}: Round-Trip (Simulate 100 Ticks, Snapshot, Simulate 100 Ticks, Restore, Simulate 100
 * Ticks) liefert bitidentische Endzustände – mit Stapel-Kontakten, schlafenden Islands, Wecken durch einen Aufprall
 * sowie Scharnier-, Kugel- und Schubgelenk (Limits, Motor).
 */
class PhysicsSnapshotTest {

    private static final double DT = 1.0 / 60.0;

    /** Baut dieselbe Szene deterministisch; Konfiguration gehört nicht zum Snapshot. */
    private static PhysicsWorld buildScene() {
        PhysicsWorld world = new PhysicsWorld();
        world.setSleepThresholds(0.05, 0.05, 0.3);
        world.createBody(new BoxShape(new Vec3(40, 0.5, 40)), 0, new Vec3(0, -0.5, 0), Quat.IDENTITY);
        // Stapel, der zur Ruhe kommt und einschläft.
        for (int i = 0; i < 3; i++) {
            world.createBody(new BoxShape(new Vec3(0.5, 0.5, 0.5)), 1.0, new Vec3(0, 0.5 + i * 1.0, 0),
                    Quat.IDENTITY);
        }
        // Ruhende Kiste, die später von einer Kugel aus großer Höhe geweckt wird.
        world.createBody(new BoxShape(new Vec3(0.5, 0.5, 0.5)), 1.0, new Vec3(-5, 0.5, 0), Quat.IDENTITY);
        RigidBody sphere = world.createBody(new SphereShape(0.3), 0.5, new Vec3(-5.1, 45, 0), Quat.IDENTITY);
        sphere.setRestitution(0.3);
        // Springende Kiste.
        RigidBody bouncy = world.createBody(new BoxShape(new Vec3(0.4, 0.4, 0.4)), 2.0, new Vec3(5, 4, 0.3),
                Quat.fromAxisAngle(new Vec3(1, 1, 0).normalize(), 0.5));
        bouncy.setRestitution(0.6);
        // Scharnier mit Limits.
        RigidBody hingeAnchor = world.createBody(new BoxShape(new Vec3(0.1, 0.1, 0.1)), 0, new Vec3(10, 3, 0),
                Quat.IDENTITY);
        RigidBody swing = world.createBody(new BoxShape(new Vec3(0.5, 0.1, 0.1)), 1.0, new Vec3(10.5, 3, 0),
                Quat.IDENTITY);
        HingeJoint hinge = new HingeJoint(hingeAnchor, swing, Vec3.ZERO, new Vec3(-0.5, 0, 0), new Vec3(0, 0, 1),
                new Vec3(0, 0, 1));
        hinge.setLimits(-0.8, 0.8);
        world.addJoint(hinge);
        // Kugelgelenk-Pendel mit Kegel.
        RigidBody ballAnchor = world.createBody(new BoxShape(new Vec3(0.1, 0.1, 0.1)), 0, new Vec3(14, 4, 0),
                Quat.IDENTITY);
        RigidBody pendulum = world.createBody(new BoxShape(new Vec3(0.1, 0.5, 0.1)), 1.0, new Vec3(14, 3.5, 0),
                Quat.IDENTITY);
        pendulum.setLinearVelocity(new Vec3(2, 0, 0));
        BallSocketJoint ball = new BallSocketJoint(ballAnchor, pendulum, Vec3.ZERO, new Vec3(0, 0.5, 0));
        ball.setConeLimit(new Vec3(0, -1, 0), new Vec3(0, -1, 0), 0.7);
        world.addJoint(ball);
        // Schubgelenk mit Limits und Motor.
        RigidBody sliderAnchor = world.createBody(new BoxShape(new Vec3(0.1, 0.1, 0.1)), 0, new Vec3(18, 2, 0),
                Quat.IDENTITY);
        RigidBody mover = world.createBody(new BoxShape(new Vec3(0.2, 0.2, 0.2)), 1.0, new Vec3(18.5, 2, 0),
                Quat.IDENTITY);
        SliderJoint slider = new SliderJoint(sliderAnchor, mover, Vec3.ZERO, new Vec3(-0.5, 0, 0), new Vec3(1, 0, 0));
        slider.setLimits(0.0, 1.0);
        slider.setMotor(0.8, 40.0);
        world.addJoint(slider);
        return world;
    }

    private static void simulate(PhysicsWorld world, int ticks) {
        for (int i = 0; i < ticks; i++) {
            world.step(DT);
        }
    }

    /** Roh-Bits aller Körperzustände und Kontaktimpulse – unabhängig vom Snapshot-Format verglichen. */
    private static long[] fingerprint(PhysicsWorld world) {
        ArrayList<Long> bits = new ArrayList<>();
        for (RigidBody b : world.bodies()) {
            for (double d : new double[] {b.position().x(), b.position().y(), b.position().z(),
                b.orientation().x(), b.orientation().y(), b.orientation().z(), b.orientation().w(),
                b.linearVelocity().x(), b.linearVelocity().y(), b.linearVelocity().z(),
                b.angularVelocity().x(), b.angularVelocity().y(), b.angularVelocity().z()}) {
                bits.add(Double.doubleToRawLongBits(d));
            }
            bits.add(b.isSleeping() ? 1L : 0L);
        }
        for (ContactManifold m : world.manifolds()) {
            bits.add((long) m.bodyA().id() << 32 | m.bodyB().id());
            for (int i = 0; i < m.pointCount(); i++) {
                bits.add(Double.doubleToRawLongBits(m.point(i).normalImpulse()));
                bits.add(Double.doubleToRawLongBits(m.point(i).separation()));
            }
        }
        bits.add(world.stepCount());
        return bits.stream().mapToLong(Long::longValue).toArray();
    }

    private static byte[] bytes(ByteBuffer buffer) {
        byte[] out = new byte[buffer.remaining()];
        buffer.duplicate().get(out);
        return out;
    }

    @Test
    void simulateSnapshotSimulateRestoreSimulateYieldsBitIdenticalEndStates() {
        PhysicsWorld world = buildScene();
        simulate(world, 100);
        ByteBuffer snapshot = world.snapshot();
        long[] atSnapshot = fingerprint(world);
        int sleepingAtSnapshot = world.sleepingBodyCount();
        assertTrue(sleepingAtSnapshot > 0 && sleepingAtSnapshot < world.bodies().size(),
                "Szene muss schlafende und aktive Körper enthalten: " + sleepingAtSnapshot);
        assertFalse(world.manifolds().isEmpty());

        simulate(world, 100);
        long[] first = fingerprint(world);
        byte[] firstBytes = bytes(world.snapshot());
        assertFalse(Arrays.equals(atSnapshot, first), "die zweite Phase muss den Zustand verändern");

        world.restore(snapshot.duplicate());
        assertArrayEquals(atSnapshot, fingerprint(world), "Restore stellt den Snapshot-Zustand exakt her");
        simulate(world, 100);
        assertArrayEquals(first, fingerprint(world), "Endzustand nach Restore und 100 Ticks");
        assertArrayEquals(firstBytes, bytes(world.snapshot()), "inklusive Manifolds und Gelenk-Lambdas");
    }

    @Test
    void restoreIntoAFreshWorldReproducesTheContinuation() {
        PhysicsWorld original = buildScene();
        simulate(original, 100);
        ByteBuffer snapshot = original.snapshot();
        simulate(original, 100);

        PhysicsWorld fresh = buildScene();
        fresh.restore(snapshot.duplicate());
        simulate(fresh, 100);
        assertArrayEquals(fingerprint(original), fingerprint(fresh));
        assertArrayEquals(bytes(original.snapshot()), bytes(fresh.snapshot()));
    }

    @Test
    void sleepingIslandsStayAsleepAndAreWokenByTheImpactAfterRestore() {
        PhysicsWorld world = buildScene();
        simulate(world, 100);
        ByteBuffer snapshot = world.snapshot();
        List<RigidBody> bodies = world.bodies();
        RigidBody restingBox = bodies.get(4);
        assertTrue(restingBox.isSleeping());
        assertTrue(wakesWithin(world, restingBox, 140), "Aufprall der Kugel weckt die Kiste");
        world.restore(snapshot.duplicate());
        assertTrue(restingBox.isSleeping());
        assertTrue(wakesWithin(world, restingBox, 140), "auch nach dem Restore");
    }

    private static boolean wakesWithin(PhysicsWorld world, RigidBody body, int ticks) {
        boolean woke = false;
        for (int i = 0; i < ticks; i++) {
            world.step(DT);
            woke |= !body.isSleeping();
        }
        return woke;
    }

    @Test
    void snapshotIsCompactAndRepeatable() {
        PhysicsWorld world = buildScene();
        simulate(world, 30);
        byte[] a = bytes(world.snapshot());
        byte[] b = bytes(world.snapshot());
        assertArrayEquals(a, b);
        assertTrue(a.length < 12 * 1024, "kompakter Snapshot, Bytes: " + a.length);
        assertNotEquals(0, a.length);
    }

    @Test
    void invalidSnapshotsAreRejected() {
        PhysicsWorld world = buildScene();
        simulate(world, 20);
        byte[] good = bytes(world.snapshot());
        assertThrows(IllegalArgumentException.class, () -> world.restore(ByteBuffer.wrap(new byte[64])));
        assertThrows(IllegalArgumentException.class,
                () -> world.restore(ByteBuffer.wrap(Arrays.copyOf(good, 20))));
        PhysicsWorld other = new PhysicsWorld();
        other.createBody(new SphereShape(1), 1, Vec3.ZERO, Quat.IDENTITY);
        assertThrows(IllegalArgumentException.class, () -> other.restore(ByteBuffer.wrap(good)));
    }
}

package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Deterministischer Fixed-Timestep-Accumulator-Loop ({@code #3622}).
 */
class FixedStepLoopTest {

    private static final int TICKS = 10_000;

    /**
     * Akzeptanz {@code #3622}: bitidentische Körperposen nach 10.000 Ticks bei variablen Frame-Deltas
     * (16 ms / 33 ms / 7 ms sowie gemischt).
     */
    @Test
    void posesAreBitIdenticalAfter10000TicksForVariableFrameDeltas() {
        long[] reference = simulate(new double[] {0.016});
        long[] at33 = simulate(new double[] {0.033});
        long[] at7 = simulate(new double[] {0.007});
        long[] mixed = simulate(new double[] {0.016, 0.033, 0.007});
        assertArrayEquals(reference, at33, "33 ms frames");
        assertArrayEquals(reference, at7, "7 ms frames");
        assertArrayEquals(reference, mixed, "mixed frames");
        assertTrue(Arrays.stream(reference).anyMatch(bits -> bits != 0L));
    }

    /**
     * Akzeptanz {@code #3622}: lineare Render-Alpha-Interpolation zwischen vorherigem und aktuellem Tick.
     */
    @Test
    void renderAlphaInterpolatesLinearlyBetweenTicks() {
        PhysicsWorld world = new PhysicsWorld();
        world.setGravity(Vec3.ZERO);
        RigidBody body = world.createBody(new BoxShape(new Vec3(0.5, 0.5, 0.5)), 1.0, Vec3.ZERO, Quat.IDENTITY);
        body.setLinearVelocity(new Vec3(6.0, -3.0, 1.5));
        body.setAngularVelocity(new Vec3(0.0, 2.0, 0.0));
        FixedStepLoop loop = new FixedStepLoop(world);
        assertEquals(1, loop.advance(0.025));
        double alpha = loop.alpha();
        assertEquals((25_000_000L - 16_666_667L) / 16_666_667.0, alpha, 1e-12);
        Vec3 prev = body.previousPosition();
        Vec3 cur = body.position();
        assertEquals(0.1, cur.x() - prev.x(), 1e-12);
        for (double a : new double[] {0.0, 0.25, 0.5, alpha, 1.0}) {
            Vec3 p = body.interpolatedPosition(a);
            assertEquals(prev.x() + (cur.x() - prev.x()) * a, p.x(), 1e-15);
            assertEquals(prev.y() + (cur.y() - prev.y()) * a, p.y(), 1e-15);
            assertEquals(prev.z() + (cur.z() - prev.z()) * a, p.z(), 1e-15);
        }
        // Linearität: gleiche Alpha-Schritte ergeben gleiche Positionsschritte.
        Vec3 d1 = body.interpolatedPosition(0.5).sub(body.interpolatedPosition(0.25));
        Vec3 d2 = body.interpolatedPosition(0.75).sub(body.interpolatedPosition(0.5));
        assertEquals(d1.x(), d2.x(), 1e-12);
        assertEquals(body.previousOrientation(), body.interpolatedOrientation(0.0));
        assertEquals(body.orientation().w(), body.interpolatedOrientation(1.0).w(), 1e-15);
    }

    @Test
    void substepCapPreventsSpiralOfDeath() {
        int[] steps = {0};
        FixedStepLoop loop = new FixedStepLoop(dt -> steps[0]++, 1.0 / 60.0, 4);
        assertEquals(4, loop.advance(1.0));
        assertEquals(4, steps[0]);
        assertTrue(loop.droppedNanos() > 900_000_000L);
        assertTrue(loop.alpha() >= 0.0 && loop.alpha() < 1.0);
        assertEquals(0, loop.advance(-1.0));
        assertEquals(0, loop.advance(Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> new FixedStepLoop(dt -> { }, 0.0, 4));
        assertThrows(IllegalArgumentException.class, () -> new FixedStepLoop(dt -> { }, 1.0 / 60.0, 0));
    }

    @Test
    void bodyIdsAreStableAndAscending() {
        PhysicsWorld world = new PhysicsWorld();
        RigidBody a = world.createBody(new BoxShape(new Vec3(1, 1, 1)), 1.0, Vec3.ZERO, Quat.IDENTITY);
        RigidBody b = world.createBody(new BoxShape(new Vec3(1, 1, 1)), 1.0, new Vec3(5, 0, 0), Quat.IDENTITY);
        RigidBody c = world.createBody(new BoxShape(new Vec3(1, 1, 1)), 1.0, new Vec3(10, 0, 0), Quat.IDENTITY);
        world.removeBody(b);
        RigidBody d = world.createBody(new BoxShape(new Vec3(1, 1, 1)), 1.0, new Vec3(15, 0, 0), Quat.IDENTITY);
        assertEquals(java.util.List.of(a, c, d), world.bodies());
        assertTrue(a.id() < c.id() && c.id() < d.id());
    }

    /** Simuliert eine Szene mit Kollisionen und liefert die Rohbits aller Posen exakt nach Tick 10.000. */
    private static long[] simulate(double[] frameDeltas) {
        PhysicsWorld world = new PhysicsWorld();
        world.createBody(new BoxShape(new Vec3(30, 0.5, 30)), 0.0, new Vec3(0, -0.5, 0), Quat.IDENTITY);
        for (int i = 0; i < 6; i++) {
            Quat q = Quat.fromAxisAngle(new Vec3(1, i, 2), 0.3 * i);
            RigidBody b = world.createBody(new BoxShape(new Vec3(0.5, 0.4 + 0.05 * i, 0.6)), 1.0 + i,
                    new Vec3(0.3 * i, 1.0 + 1.3 * i, -0.2 * i), q);
            b.setLinearVelocity(new Vec3(0.5 - 0.2 * i, 0, 0.1 * i));
        }
        world.createBody(new ConvexHullShape(java.util.List.of(new Vec3(0, 0.6, 0), new Vec3(0.5, -0.3, 0.2),
                new Vec3(-0.4, -0.3, 0.4), new Vec3(0.1, -0.3, -0.5))), 2.0, new Vec3(3, 2, 1), Quat.IDENTITY);
        long[][] snapshot = new long[1][];
        FixedStepLoop loop = new FixedStepLoop(dt -> {
            world.step(dt);
            if (world.stepCount() == TICKS) {
                snapshot[0] = poseBits(world);
            }
        });
        int frame = 0;
        while (loop.tickCount() < TICKS) {
            loop.advance(frameDeltas[frame++ % frameDeltas.length]);
        }
        return snapshot[0];
    }

    private static long[] poseBits(PhysicsWorld world) {
        long[] bits = new long[world.bodies().size() * 7];
        int k = 0;
        for (RigidBody b : world.bodies()) {
            bits[k++] = Double.doubleToRawLongBits(b.position().x());
            bits[k++] = Double.doubleToRawLongBits(b.position().y());
            bits[k++] = Double.doubleToRawLongBits(b.position().z());
            bits[k++] = Double.doubleToRawLongBits(b.orientation().x());
            bits[k++] = Double.doubleToRawLongBits(b.orientation().y());
            bits[k++] = Double.doubleToRawLongBits(b.orientation().z());
            bits[k++] = Double.doubleToRawLongBits(b.orientation().w());
        }
        return bits;
    }
}

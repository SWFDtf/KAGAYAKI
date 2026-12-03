package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #3630}: 2.000 ruhende Kisten schlafen innerhalb von 1,5 s vollständig ein und senken die
 * CPU-Step-Zeit um mehr als 90 %. Dazu Island-Bildung (Union-Find) und Aufwecken.
 */
class IslandSleepingTest {

    private static final double DT = 1.0 / 60.0;
    private static final Vec3 HALF = new Vec3(0.5, 0.5, 0.5);

    private static PhysicsWorld ground() {
        PhysicsWorld world = new PhysicsWorld();
        world.createBody(new BoxShape(new Vec3(200, 1, 200)), 0.0, new Vec3(0, -1, 0), Quat.IDENTITY);
        return world;
    }

    private static long median(long[] values) {
        long[] copy = values.clone();
        Arrays.sort(copy);
        return copy[copy.length / 2];
    }

    @Test
    void twoThousandRestingBoxesSleepWithin1500msAndCutStepTimeByOver90Percent() {
        PhysicsWorld world = ground();
        int perRow = 50;
        for (int i = 0; i < 2000; i++) {
            world.createBody(new BoxShape(HALF), 1.0,
                    new Vec3((i % perRow) * 2.0 - perRow, 0.5, (i / perRow) * 2.0 - 40), Quat.IDENTITY);
        }
        long[] awake = new long[20];
        int fallAsleepTick = -1;
        for (int tick = 1; tick <= 90 && fallAsleepTick < 0; tick++) { // 90 Ticks = 1,5 s
            long t0 = System.nanoTime();
            world.step(DT);
            long elapsed = System.nanoTime() - t0;
            if (tick >= 3 && tick < 3 + awake.length) {
                awake[tick - 3] = elapsed;
            }
            if (world.sleepingBodyCount() == 2000) {
                fallAsleepTick = tick;
            }
        }
        assertTrue(fallAsleepTick > 0, "nicht alle Kisten schlafen nach 1,5 s: " + world.sleepingBodyCount());
        assertEquals(2000, world.sleepingBodyCount());
        long[] asleep = new long[200];
        for (int i = 0; i < asleep.length; i++) {
            long t0 = System.nanoTime();
            world.step(DT);
            asleep[i] = System.nanoTime() - t0;
        }
        long awakeMedian = median(awake);
        long asleepMedian = median(asleep);
        double reduction = 1.0 - (double) asleepMedian / awakeMedian;
        System.out.printf("#3630: schlafend nach Tick %d (%.2f s), Step wach %.1f us, schlafend %.1f us, "
                + "Reduktion %.2f %%%n", fallAsleepTick, fallAsleepTick * DT, awakeMedian / 1000.0,
                asleepMedian / 1000.0, reduction * 100.0);
        assertTrue(reduction > 0.90, "Step-Zeit-Reduktion " + reduction);
        for (RigidBody b : world.bodies()) {
            if (!b.isStatic()) {
                assertEquals(0.5, b.position().y(), 0.01, "Kiste ist nicht eingesunken/abgehoben");
            }
        }
    }

    @Test
    void islandBuilderGroupsConnectedBodiesAndIgnoresStaticContacts() {
        PhysicsWorld world = ground();
        RigidBody[] stack = new RigidBody[3];
        for (int i = 0; i < stack.length; i++) {
            stack[i] = world.createBody(new BoxShape(HALF), 1.0, new Vec3(0, 0.5 + i, 0), Quat.IDENTITY);
        }
        RigidBody single = world.createBody(new BoxShape(HALF), 1.0, new Vec3(10, 0.5, 0), Quat.IDENTITY);
        RigidBody other = world.createBody(new BoxShape(HALF), 1.0, new Vec3(-10, 0.5, 0), Quat.IDENTITY);
        world.setSleepingEnabled(false);
        for (int i = 0; i < 30; i++) {
            world.step(DT);
        }
        List<RigidBody> dynamic = new ArrayList<>(world.bodies());
        dynamic.remove(0);
        List<IslandBuilder.Island> islands = new IslandBuilder().build(world.bodies(), world.manifolds());
        assertEquals(3, islands.size(), "Stapel, Einzelkiste, Einzelkiste");
        IslandBuilder.Island stackIsland = islands.get(0);
        assertEquals(List.of(stack[0], stack[1], stack[2]), stackIsland.bodies());
        assertEquals(islands.get(1).bodies(), List.of(single));
        assertEquals(islands.get(2).bodies(), List.of(other));
        // 2 Stapel-Kontakte + 1 Boden-Kontakt am Stapel
        assertEquals(3, stackIsland.manifolds().size());
        assertEquals(1, islands.get(1).manifolds().size(), "Boden-Kontakt gehört zum dynamischen Partner");
    }

    @Test
    void stackSleepsAsOneIslandAndWakesAsOneWhenHit() {
        PhysicsWorld world = ground();
        RigidBody[] stack = new RigidBody[4];
        for (int i = 0; i < stack.length; i++) {
            stack[i] = world.createBody(new BoxShape(HALF), 1.0, new Vec3(0, 0.5 + i, 0), Quat.IDENTITY);
        }
        RigidBody far = world.createBody(new BoxShape(HALF), 1.0, new Vec3(20, 0.5, 0), Quat.IDENTITY);
        for (int i = 0; i < 90; i++) {
            world.step(DT);
        }
        for (RigidBody b : stack) {
            assertTrue(b.isSleeping());
        }
        assertTrue(far.isSleeping());

        // Ein fallender Körper trifft die Spitze: der ganze Stapel wacht auf, die ferne Kiste nicht.
        RigidBody hammer = world.createBody(new BoxShape(HALF), 1.0, new Vec3(0, 6.0, 0), Quat.IDENTITY);
        for (int i = 0; i < 60 && stack[0].isSleeping(); i++) {
            world.step(DT);
        }
        for (RigidBody b : stack) {
            assertFalse(b.isSleeping(), "gesamter Island wacht auf");
        }
        assertTrue(far.isSleeping(), "unbeteiligter Island schläft weiter");
        assertFalse(hammer.isSleeping());
    }

    @Test
    void removingTheSupportWakesTheNeighbour() {
        PhysicsWorld world = ground();
        RigidBody lower = world.createBody(new BoxShape(HALF), 1.0, new Vec3(0, 0.5, 0), Quat.IDENTITY);
        RigidBody upper = world.createBody(new BoxShape(HALF), 1.0, new Vec3(0, 1.5, 0), Quat.IDENTITY);
        for (int i = 0; i < 90; i++) {
            world.step(DT);
        }
        assertTrue(upper.isSleeping());
        world.removeBody(lower);
        assertFalse(upper.isSleeping());
        for (int i = 0; i < 30; i++) {
            world.step(DT);
        }
        assertTrue(upper.position().y() < 1.0, "fällt nach dem Entfernen der Auflage");
    }

    @Test
    void sleepingCanBeDisabled() {
        PhysicsWorld world = ground();
        world.setSleepingEnabled(false);
        RigidBody box = world.createBody(new BoxShape(HALF), 1.0, new Vec3(0, 0.5, 0), Quat.IDENTITY);
        for (int i = 0; i < 120; i++) {
            world.step(DT);
        }
        assertFalse(box.isSleeping());
    }
}

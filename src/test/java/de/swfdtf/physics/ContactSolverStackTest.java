package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Sequential-Impulse-Solver mit Warm-Starting ({@code #3625}).
 */
class ContactSolverStackTest {

    private static final int BOXES = 20;
    private static final double HALF = 0.5;
    private static final int SETTLE_TICKS = 240;

    /**
     * Akzeptanz {@code #3625}: 20 gestapelte 1-m-Boxen bleiben bei 8 Velocity-Iterationen über 600 Ticks stabil
     * (Drift &lt; 2 mm, kein Durchsacken, kein Jitter).
     *
     * <p>Gemessen werden 600 Ticks gegen die Pose nach einer Einschwingphase von 240 Ticks; die strengere Messung ab
     * Spawn-Pose (seit P0-Welle 9b dank Kontakt-Warmstart beim Spawn) steht in
     * {@link #twentyBoxTowerDoesNotSagFromSpawnPose()}.</p>
     */
    @Test
    void twentyBoxTowerStaysStableFor600Ticks() {
        PhysicsWorld world = new PhysicsWorld();
        assertEquals(8, ContactSolver.DEFAULT_VELOCITY_ITERATIONS);
        List<RigidBody> tower = buildTower(world);
        double coldStartSag = 0;
        for (int tick = 0; tick < SETTLE_TICKS; tick++) {
            world.step(1.0 / 60.0);
            coldStartSag = Math.max(coldStartSag, initialY(BOXES - 1) - tower.get(BOXES - 1).position().y());
        }
        Vec3[] settled = new Vec3[BOXES];
        for (int i = 0; i < BOXES; i++) {
            settled[i] = tower.get(i).position();
        }
        world.resetStatistics();
        double maxDrift = 0;
        double maxLateral = 0;
        double maxTilt = 0;
        double maxSpeed = 0;
        for (int tick = 0; tick < 600; tick++) {
            world.step(1.0 / 60.0);
            for (int i = 0; i < BOXES; i++) {
                RigidBody b = tower.get(i);
                maxDrift = Math.max(maxDrift, b.position().sub(settled[i]).length());
                maxLateral = Math.max(maxLateral, Math.hypot(b.position().x(), b.position().z()));
                maxTilt = Math.max(maxTilt, 1.0 - Math.abs(b.orientation().w()));
                maxSpeed = Math.max(maxSpeed, b.linearVelocity().length());
            }
        }
        double totalSag = initialY(BOXES - 1) - tower.get(BOXES - 1).position().y();
        System.out.printf("[#3625] Turm 20 Boxen, 8 Iterationen: Drift über 600 Ticks %.4f mm, lateral %.6f mm, "
                        + "max. Geschwindigkeit %.6f m/s, Rest-Einsinken ggü. Spawn %.3f mm "
                        + "(Kaltstart-Transiente max. %.1f mm), Warm-Start-Trefferrate %.4f%n",
                maxDrift * 1000, maxLateral * 1000, maxSpeed, totalSag * 1000, coldStartSag * 1000,
                world.warmStartHitRate());
        assertTrue(maxDrift < 0.002, "drift " + maxDrift);
        assertTrue(maxLateral < 0.002, "lateral drift " + maxLateral);
        assertTrue(maxTilt < 1e-6, "tilt " + maxTilt);
        assertTrue(maxSpeed < 0.005, "jitter speed " + maxSpeed);
        assertTrue(totalSag < BOXES * 0.0002 + 0.001, "sag " + totalSag);
        for (int i = 0; i + 1 < BOXES; i++) {
            ContactManifold m = world.manifold(tower.get(i), tower.get(i + 1));
            assertEquals(4, m.pointCount());
            for (int k = 0; k < 4; k++) {
                assertTrue(m.point(k).normalImpulse() >= 0.0, "accumulated impulse clamp lambda >= 0");
            }
        }
    }

    /**
     * Akzeptanz {@code #3625} ab Spawn (P0-Welle 9b): 20 gestapelte 1-m-Boxen, 8 Velocity-Iterationen, 600 Ticks;
     * gemessen wird ab dem ersten Tick gegen die Spawn-Pose (keine Einschwingphase). Dank Kontakt-Warmstart beim
     * Spawn (Impulse aus dem getragenen Gewicht) bleibt jede Box &lt; 2 mm von ihrer Spawn-Position entfernt, ohne
     * Kippen und ohne Jitter.
     */
    @Test
    void twentyBoxTowerDoesNotSagFromSpawnPose() {
        PhysicsWorld world = new PhysicsWorld();
        List<RigidBody> tower = buildTower(world);
        double maxDrift = 0;
        double maxTilt = 0;
        double maxSpeed = 0;
        double maxSpeedLate = 0;
        for (int tick = 0; tick < 600; tick++) {
            world.step(1.0 / 60.0);
            for (int i = 0; i < BOXES; i++) {
                RigidBody b = tower.get(i);
                maxDrift = Math.max(maxDrift, b.position().sub(new Vec3(0, initialY(i), 0)).length());
                maxTilt = Math.max(maxTilt, 1.0 - Math.abs(b.orientation().w()));
                maxSpeed = Math.max(maxSpeed, b.linearVelocity().length());
                if (tick >= 60) {
                    maxSpeedLate = Math.max(maxSpeedLate, b.linearVelocity().length());
                }
            }
        }
        System.out.printf("[#3625] Turm ab Spawn: max. Drift %.4f mm, max. Geschwindigkeit %.6f m/s "
                + "(ab Tick 60: %.6f m/s), Kippen %.2e%n", maxDrift * 1000, maxSpeed, maxSpeedLate, maxTilt);
        assertTrue(maxDrift < 0.002, "drift from spawn pose " + maxDrift);
        assertTrue(maxTilt < 1e-6, "tilt " + maxTilt);
        assertTrue(maxSpeed < 0.01, "no sag transient, max speed " + maxSpeed);
        assertTrue(maxSpeedLate < 0.005, "jitter speed " + maxSpeedLate);
    }

    private static double initialY(int index) {
        return HALF + 2 * HALF * index;
    }

    private static List<RigidBody> buildTower(PhysicsWorld world) {
        world.createBody(new BoxShape(new Vec3(20, 0.5, 20)), 0.0, new Vec3(0, -0.5, 0), Quat.IDENTITY);
        List<RigidBody> tower = new ArrayList<>();
        for (int i = 0; i < BOXES; i++) {
            tower.add(world.createBody(new BoxShape(new Vec3(HALF, HALF, HALF)), 1.0,
                    new Vec3(0, initialY(i), 0), Quat.IDENTITY));
        }
        return tower;
    }

    @Test
    void warmStartingReducesSagComparedToColdStart() {
        double warm = sagAfter(new ContactSolver(8, 0.5, 0.0002), true);
        double cold = sagAfter(new ContactSolver(8, 0.5, 0.0002), false);
        assertTrue(warm < cold, "warm " + warm + " cold " + cold);
    }

    @Test
    void rejectsInvalidIterationCount() {
        assertThrows(IllegalArgumentException.class, () -> new ContactSolver(0, 0.2, 0.005));
    }

    private static double sagAfter(ContactSolver solver, boolean warmStart) {
        PhysicsWorld world = new PhysicsWorld(solver);
        List<RigidBody> tower = buildTower(world);
        for (int tick = 0; tick < 120; tick++) {
            if (!warmStart) {
                for (ContactManifold m : world.manifolds()) {
                    for (int k = 0; k < m.pointCount(); k++) {
                        m.point(k).normalImpulse = 0;
                        m.point(k).tangentImpulse1 = 0;
                        m.point(k).tangentImpulse2 = 0;
                    }
                }
            }
            world.step(1.0 / 60.0);
        }
        RigidBody top = tower.get(BOXES - 1);
        return Math.abs(top.position().y() - initialY(BOXES - 1));
    }
}

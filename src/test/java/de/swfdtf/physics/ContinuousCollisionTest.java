package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #3634}: Ein 0,2 m großes Projektil (Kugel, Radius 0,1 m) mit 500 m/s durchdringt eine
 * 0,05 m dünne Wand in 100 von 100 Testfällen nicht, wenn {@code ccdMode = SWEPT} gesetzt ist.
 */
class ContinuousCollisionTest {

    private static final double DT = 1.0 / 60.0;
    private static final double SPEED = 500.0;

    /** Läuft einen Fall; liefert die größte erreichte x-Koordinate des Projektilmittelpunkts (Wand bei x = 0). */
    private static double maxX(int seed, CcdMode mode, boolean boxProjectile) {
        Random random = new Random(seed);
        PhysicsWorld world = new PhysicsWorld();
        world.setGravity(Vec3.ZERO);
        world.createBody(new BoxShape(new Vec3(0.025, 5.0, 5.0)), 0.0, Vec3.ZERO, Quat.IDENTITY);
        ConvexShape shape = boxProjectile ? new BoxShape(new Vec3(0.1, 0.1, 0.1)) : new SphereShape(0.1);
        double startX = -(0.2 + random.nextDouble() * 8.0);
        Vec3 start = new Vec3(startX, random.nextDouble() * 4.0 - 2.0, random.nextDouble() * 4.0 - 2.0);
        RigidBody bullet = world.createBody(shape, 0.05, start, Quat.IDENTITY);
        bullet.setCcdMode(mode);
        double vy = (random.nextDouble() - 0.5) * 60.0;
        double vz = (random.nextDouble() - 0.5) * 60.0;
        bullet.setLinearVelocity(new Vec3(SPEED, vy, vz));
        double max = start.x();
        for (int i = 0; i < 4; i++) {
            world.step(DT);
            max = Math.max(max, bullet.position().x());
        }
        return max;
    }

    @Test
    void sweptProjectileNeverTunnelsInHundredOfHundredCases() {
        int blocked = 0;
        for (int seed = 0; seed < 100; seed++) {
            double max = maxX(seed, CcdMode.SWEPT, seed % 4 == 3);
            if (max < 0.0) {
                blocked++;
            }
        }
        assertEquals(100, blocked, "CCD hält alle 100 Projektile vor der Wand");
    }

    @Test
    void withoutCcdTheSameScenarioTunnels() {
        int tunneled = 0;
        for (int seed = 0; seed < 100; seed++) {
            if (maxX(seed, CcdMode.NONE, seed % 4 == 3) > 0.0) {
                tunneled++;
            }
        }
        assertTrue(tunneled >= 50, "Szenario ist nur dann aussagekräftig, wenn es ohne CCD tunnelt: " + tunneled);
    }

    @Test
    void timeOfImpactIsExactForHeadOnSphere() {
        PhysicsWorld world = new PhysicsWorld();
        world.setGravity(Vec3.ZERO);
        RigidBody wall = world.createBody(new BoxShape(new Vec3(0.025, 5, 5)), 0.0, Vec3.ZERO, Quat.IDENTITY);
        RigidBody bullet = world.createBody(new SphereShape(0.1), 1.0, new Vec3(-5.0, 0, 0), Quat.IDENTITY);
        bullet.setLinearVelocity(new Vec3(SPEED, 0, 0));
        double toi = ContinuousCollision.timeOfImpact(bullet, wall, DT);
        // freier Weg bis zum Zielabstand: 5 - 0,1 - 0,025 - Zielabstand
        double expected = (5.0 - 0.1 - 0.025 - ContinuousCollision.TARGET_DISTANCE) / (SPEED * DT);
        assertEquals(expected, toi, 0.002 / (SPEED * DT) + 1.0e-9);
        // Bewegt sich vom Hindernis weg: kein Treffer
        bullet.setLinearVelocity(new Vec3(-SPEED, 0, 0));
        assertEquals(1.0, ContinuousCollision.timeOfImpact(bullet, wall, DT), 0.0);
    }

    @Test
    void restingSweptBodyStillSettlesOnGround() {
        PhysicsWorld world = new PhysicsWorld();
        world.createBody(new BoxShape(new Vec3(10, 0.5, 10)), 0.0, new Vec3(0, -0.5, 0), Quat.IDENTITY);
        RigidBody ball = world.createBody(new SphereShape(0.25), 1.0, new Vec3(0, 1.0, 0), Quat.IDENTITY);
        ball.setCcdMode(CcdMode.SWEPT);
        for (int i = 0; i < 240; i++) {
            world.step(DT);
        }
        assertEquals(0.25, ball.position().y(), 0.01);
    }
}

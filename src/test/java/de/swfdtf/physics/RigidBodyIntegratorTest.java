package de.swfdtf.physics;

import de.swfdtf.math.Mat3;
import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #3628}: Semi-impliziter Euler mit Damping, Gravity-Scale und gyroskopischer Korrektur;
 * bei Restitution 1,0 und Damping 0,0 bleibt die Gesamtenergie eines springenden Balls über 1.000 Ticks konstant
 * (&lt; 0,1 % Abweichung).
 *
 * <p>Energiebuchführung: Der semi-implizite Euler ist ein Leapfrog-Verfahren; die Geschwindigkeit, mit der die Position
 * fortgeschrieben wird, gehört zum halben Schritt. Die erhaltene Größe ist daher {@code ½·m·(v + g·dt/2)² + m·g·h}.
 * Die naive Energie {@code ½·m·v² + m·g·h} weicht verfahrensbedingt um O(dt) ab (hier ≈ 0,3 %).</p>
 */
class RigidBodyIntegratorTest {

    private static final double MASS = 2.0;
    private static final double RADIUS = 0.1;
    private static final double G = -PhysicsWorld.DEFAULT_GRAVITY.y();

    private static PhysicsWorld bounceWorld(double drop, double restitution) {
        PhysicsWorld world = new PhysicsWorld();
        world.createBody(new BoxShape(new Vec3(10, 1, 10)), 0.0, new Vec3(0, -1, 0), Quat.IDENTITY);
        RigidBody ball = world.createBody(new SphereShape(RADIUS), MASS, new Vec3(0, RADIUS + drop, 0), Quat.IDENTITY);
        ball.setRestitution(restitution);
        return world;
    }

    private static double staggeredEnergy(RigidBody ball, double dt) {
        double u = ball.linearVelocity().y() - 0.5 * G * dt;
        return 0.5 * MASS * (u * u + ball.linearVelocity().x() * ball.linearVelocity().x()
                + ball.linearVelocity().z() * ball.linearVelocity().z())
                + MASS * G * (ball.position().y() - RADIUS);
    }

    @Test
    void bouncingBallConservesTotalEnergyOver1000Ticks() {
        double dt = 1.0 / 1000.0;
        PhysicsWorld world = bounceWorld(0.5, 1.0);
        RigidBody ball = world.bodies().get(1);
        double e0 = MASS * G * 0.5;
        double maxStaggered = 0.0;
        double maxNaive = 0.0;
        int bounces = 0;
        double previousVy = 0.0;
        for (int tick = 0; tick < 1000; tick++) {
            world.step(dt);
            double vy = ball.linearVelocity().y();
            if (previousVy < 0 && vy > 0) {
                bounces++;
            }
            previousVy = vy;
            maxStaggered = Math.max(maxStaggered, Math.abs(staggeredEnergy(ball, dt) - e0) / e0);
            double naive = ball.kineticEnergy() + MASS * G * (ball.position().y() - RADIUS);
            maxNaive = Math.max(maxNaive, Math.abs(naive - e0) / e0);
        }
        System.out.printf("#3628 Energie: Sprünge=%d, max Abweichung Leapfrog-Energie %.5f %%, naive Energie %.3f %%%n",
                bounces, maxStaggered * 100, maxNaive * 100);
        assertTrue(bounces >= 2, "der Ball muss mehrfach springen: " + bounces);
        assertTrue(maxStaggered < 0.001, "Energieabweichung " + maxStaggered);
        assertEquals(0.0, ball.linearVelocity().x(), 1e-5, "kein seitlicher Drift");
    }

    @Test
    void inelasticBallComesToRestInsteadOfBouncing() {
        PhysicsWorld world = bounceWorld(0.5, 0.0);
        RigidBody ball = world.bodies().get(1);
        for (int tick = 0; tick < 600; tick++) {
            world.step(1.0 / 240.0);
        }
        assertTrue(Math.abs(ball.linearVelocity().y()) < 0.05);
        assertEquals(RADIUS, ball.position().y(), 2e-3);
    }

    @Test
    void linearAndAngularDampingFollowTheImplicitDecayLaw() {
        PhysicsWorld world = new PhysicsWorld();
        world.setGravity(Vec3.ZERO);
        RigidBody body = world.createBody(new BoxShape(new Vec3(0.5, 0.5, 0.5)), 1.0, Vec3.ZERO, Quat.IDENTITY);
        body.setLinearVelocity(new Vec3(10, 0, 0));
        body.setAngularVelocity(new Vec3(0, 4, 0));
        body.setLinearDamping(0.5);
        body.setAngularDamping(2.0);
        double dt = 1.0 / 60.0;
        for (int i = 0; i < 120; i++) {
            world.step(dt);
        }
        assertEquals(10.0 / Math.pow(1.0 + dt * 0.5, 120), body.linearVelocity().x(), 1e-9);
        assertEquals(4.0 / Math.pow(1.0 + dt * 2.0, 120), body.angularVelocity().y(), 1e-9);
        assertThrows(IllegalArgumentException.class, () -> body.setLinearDamping(-1.0));
    }

    @Test
    void gravityScaleScalesTheFallAcceleration() {
        PhysicsWorld world = new PhysicsWorld();
        RigidBody normal = world.createBody(new SphereShape(0.1), 1.0, new Vec3(-5, 100, 0), Quat.IDENTITY);
        RigidBody light = world.createBody(new SphereShape(0.1), 1.0, new Vec3(0, 100, 0), Quat.IDENTITY);
        RigidBody floating = world.createBody(new SphereShape(0.1), 1.0, new Vec3(5, 100, 0), Quat.IDENTITY);
        light.setGravityScale(0.25);
        floating.setGravityScale(0.0);
        for (int i = 0; i < 60; i++) {
            world.step(1.0 / 60.0);
        }
        assertEquals(-G, normal.linearVelocity().y(), 1e-9);
        assertEquals(-G * 0.25, light.linearVelocity().y(), 1e-9);
        assertEquals(0.0, floating.linearVelocity().y(), 0.0);
    }

    @Test
    void gyroscopicCorrectionPreservesAngularMomentumOfTumblingBody() {
        Vec3 half = new Vec3(0.5, 0.3, 0.15);
        double offAxisDrift = tumbleDrift(half, false);
        double gyroDrift = tumbleDrift(half, true);
        System.out.printf("#3628 Drehimpuls-Drift (1000 Ticks): ohne Korrektur %.4f, mit Korrektur %.6f%n",
                offAxisDrift, gyroDrift);
        assertTrue(offAxisDrift > 0.02, "ohne Korrektur ändert sich L deutlich: " + offAxisDrift);
        assertTrue(gyroDrift < 0.01, "mit Korrektur bleibt L erhalten: " + gyroDrift);
        assertTrue(gyroDrift * 5.0 < offAxisDrift, "Korrektur verbessert L-Erhaltung um mindestens 5x");
    }

    /** Relative Abweichung des Welt-Drehimpulses (Betrag und Richtung) nach 1000 Ticks eines freien Körpers. */
    private static double tumbleDrift(Vec3 half, boolean gyroscopic) {
        PhysicsWorld world = new PhysicsWorld();
        world.setGravity(Vec3.ZERO);
        RigidBody body = world.createBody(new BoxShape(half), 3.0, Vec3.ZERO, Quat.IDENTITY);
        body.setGyroscopic(gyroscopic);
        body.setAngularVelocity(new Vec3(3.0, 5.0, 2.0));
        Mat3 inertia = new BoxShape(half).localInertia(3.0);
        Vec3 l0 = Mat3.worldTensor(body.orientation(), inertia).transform(body.angularVelocity());
        for (int i = 0; i < 1000; i++) {
            world.step(1.0 / 1000.0);
        }
        Vec3 l1 = Mat3.worldTensor(body.orientation(), inertia).transform(body.angularVelocity());
        return l1.sub(l0).length() / l0.length();
    }

    @Test
    void settersWakeSleepingBodies() {
        PhysicsWorld world = new PhysicsWorld();
        RigidBody body = world.createBody(new BoxShape(new Vec3(0.5, 0.5, 0.5)), 1.0, new Vec3(0, 5, 0),
                Quat.IDENTITY);
        world.setGravity(Vec3.ZERO);
        for (int i = 0; i < 120; i++) {
            world.step(1.0 / 60.0);
        }
        assertTrue(body.isSleeping());
        body.setLinearVelocity(new Vec3(1, 0, 0));
        assertFalse(body.isSleeping());
    }
}

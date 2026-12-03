package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #3641}: reibungsfreie Bewegung entlang der lokalen X-Achse bei gleichzeitiger Sperrung von
 * Rotation und Y/Z-Translation; Linear-Limits und Linear-Motor.
 */
class SliderJointTest {

    private static final double DT = 1.0 / 60.0;

    private static RigidBody rail(PhysicsWorld world) {
        return world.createBody(new BoxShape(new Vec3(5, 0.1, 0.1)), 0, Vec3.ZERO, Quat.IDENTITY);
    }

    @Test
    void movesFrictionlessAlongLocalXWhileRotationAndLateralAreLocked() {
        PhysicsWorld world = new PhysicsWorld();
        world.setGravity(Vec3.ZERO);
        RigidBody rail = rail(world);
        RigidBody carriage = world.createBody(new BoxShape(new Vec3(0.3, 0.2, 0.1)), 2.0, Vec3.ZERO, Quat.IDENTITY);
        SliderJoint slider = new SliderJoint(rail, carriage, Vec3.ZERO, Vec3.ZERO);
        world.addJoint(slider);
        carriage.setLinearVelocity(new Vec3(3, 0, 0));
        int steps = 120;
        for (int i = 0; i < steps; i++) {
            world.step(DT);
        }
        // Reibungsfrei: konstante Geschwindigkeit, exakter Weg v·t.
        assertEquals(3.0, carriage.linearVelocity().x(), 1e-9);
        assertEquals(3.0 * steps * DT, carriage.position().x(), 1e-9);
        assertEquals(0.0, carriage.position().y(), 1e-12);
        assertEquals(0.0, carriage.position().z(), 1e-12);
        assertEquals(0.0, slider.rotationError(), 1e-12);
    }

    @Test
    void lateralAndAngularKicksAreRemovedWhileTheAxialMotionIsUntouched() {
        PhysicsWorld world = new PhysicsWorld();
        // Beschleunigung entlang der Achse 3 m/s², seitlich Schwerkraft und Querkomponente.
        world.setGravity(new Vec3(3.0, -9.81, 2.0));
        RigidBody rail = rail(world);
        RigidBody carriage = world.createBody(new BoxShape(new Vec3(0.3, 0.2, 0.1)), 2.0, new Vec3(0.3, 0.2, 0.0),
                Quat.IDENTITY);
        // Außermittiger Anker auf dem Schlitten: Querkräfte erzeugen Drehmomente.
        SliderJoint slider = new SliderJoint(rail, carriage, Vec3.ZERO, new Vec3(-0.3, -0.2, 0));
        world.addJoint(slider);
        carriage.setAngularVelocity(new Vec3(1.0, 2.0, 3.0));
        carriage.setLinearVelocity(new Vec3(0, 1.0, 1.0));
        int steps = 60;
        double worstLateral = 0;
        double worstRotation = 0;
        for (int i = 0; i < steps; i++) {
            world.step(DT);
            worstLateral = Math.max(worstLateral, slider.lateralError());
            worstRotation = Math.max(worstRotation, slider.rotationError());
        }
        System.out.printf("#3641 Schieber: Quer-Abweichung max %.3e m, Rotationsfehler max %.3e rad, x=%.9f%n",
                worstLateral, worstRotation, slider.translation());
        assertTrue(worstLateral < 1e-4, "Quer-Abweichung " + worstLateral);
        assertTrue(worstRotation < 1e-3, "Rotation " + worstRotation);
        assertEquals(0.0, carriage.angularVelocity().length(), 1e-6);
        // Axial: ungestörte Beschleunigung a = 3 m/s² (semi-implizit: x = a·dt²·n(n+1)/2).
        double expected = 3.0 * DT * DT * steps * (steps + 1) / 2.0;
        assertEquals(expected, slider.translation(), 1e-6);
        assertEquals(3.0 * steps * DT, slider.speed(), 1e-6);
    }

    @Test
    void linearLimitsStopTheCarriageAndTheMotorDrivesAgainstLoad() {
        PhysicsWorld world = new PhysicsWorld();
        world.setGravity(Vec3.ZERO);
        RigidBody rail = rail(world);
        RigidBody carriage = world.createBody(new BoxShape(new Vec3(0.3, 0.2, 0.1)), 2.0, Vec3.ZERO, Quat.IDENTITY);
        SliderJoint slider = new SliderJoint(rail, carriage, Vec3.ZERO, Vec3.ZERO);
        slider.setLimits(-1.0, 2.0);
        world.addJoint(slider);
        carriage.setLinearVelocity(new Vec3(8, 0, 0));
        double max = -10;
        for (int i = 0; i < 120; i++) {
            world.step(DT);
            max = Math.max(max, slider.translation());
        }
        assertTrue(max <= 2.0 + 1e-3, "Limit überschritten: " + max);
        assertEquals(2.0, slider.translation(), 1e-3);

        // Motor gegen eine Last von 2·4 = 8 N (Beschleunigung −4 m/s² entlang der Achse).
        PhysicsWorld loaded = new PhysicsWorld();
        loaded.setGravity(new Vec3(-4, 0, 0));
        RigidBody rail2 = rail(loaded);
        RigidBody carriage2 = loaded.createBody(new BoxShape(new Vec3(0.3, 0.2, 0.1)), 2.0, Vec3.ZERO,
                Quat.IDENTITY);
        SliderJoint driven = new SliderJoint(rail2, carriage2, Vec3.ZERO, Vec3.ZERO);
        driven.setMotor(1.0, 100.0);
        loaded.addJoint(driven);
        for (int i = 0; i < 60; i++) {
            loaded.step(DT);
        }
        assertEquals(1.0, driven.speed(), 0.01);
        assertTrue(driven.translation() > 0.5);
        assertTrue(driven.lateralError() < 1e-6);
    }
}

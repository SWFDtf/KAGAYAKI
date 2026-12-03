package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #3639}: Pendel- und Tür-Tests zeigen das exakte Einhalten der Winkelgrenzen
 * (weniger als 0,5° Überschwingen) und das Erreichen der Zielwinkelgeschwindigkeit unter Last.
 */
class HingeJointTest {

    private static final double DT = 1.0 / 60.0;
    private static final double OVERSHOOT = Math.toRadians(0.5);

    /** Pendelstab (Länge 1, Masse 1), oberes Ende am statischen Aufhängepunkt im Ursprung, Achse Z. */
    private static HingeJoint pendulum(PhysicsWorld world, RigidBody[] bodyOut) {
        RigidBody frame = world.createBody(new BoxShape(new Vec3(0.1, 0.1, 0.1)), 0, Vec3.ZERO, Quat.IDENTITY);
        RigidBody rod = world.createBody(new BoxShape(new Vec3(0.05, 0.5, 0.05)), 1.0, new Vec3(0, -0.5, 0),
                Quat.IDENTITY);
        HingeJoint joint = new HingeJoint(frame, rod, Vec3.ZERO, new Vec3(0, 0.5, 0), Vec3.UNIT_Z, Vec3.UNIT_Z);
        world.addJoint(joint);
        bodyOut[0] = rod;
        return joint;
    }

    @Test
    void pendulumPeriodMatchesRodTheory() {
        PhysicsWorld world = new PhysicsWorld();
        RigidBody[] rod = new RigidBody[1];
        pendulum(world, rod);
        // Startauslenkung 0,1 rad um den Aufhängepunkt (Pose vor dem Gelenk wäre Anfangswinkel 0; hier danach).
        rod[0].setPosition(new Vec3(0.5 * Math.sin(0.1), -0.5 * Math.cos(0.1), 0));
        rod[0].setOrientation(Quat.fromAxisAngle(Vec3.UNIT_Z, 0.1));
        double lastX = rod[0].position().x();
        double firstCrossing = Double.NaN;
        double secondCrossing = Double.NaN;
        int steps = 400;
        for (int i = 1; i <= steps; i++) {
            world.step(DT);
            double x = rod[0].position().x();
            if (lastX > 0 && x <= 0) {
                double t = (i - 1 + lastX / (lastX - x)) * DT;
                if (Double.isNaN(firstCrossing)) {
                    firstCrossing = t;
                } else if (Double.isNaN(secondCrossing)) {
                    secondCrossing = t;
                }
            }
            lastX = x;
        }
        // Zwei Nulldurchgänge in gleicher Richtung liegen eine Periode auseinander; hier: x fällt auf < 0 und kehrt
        // zurück → Differenz zweier gleichsinniger Durchgänge ist eine volle Periode (Stab: T = 2π·√(2L/(3g))).
        double expected = 2.0 * Math.PI * Math.sqrt(2.0 * 1.0 / (3.0 * 9.81));
        assertTrue(!Double.isNaN(secondCrossing), "zweiter Durchgang fehlt");
        assertEquals(expected, secondCrossing - firstCrossing, expected * 0.03);
    }

    @Test
    void pendulumNeverExceedsAngleLimitsWithinHalfADegree() {
        for (double restitution : new double[] {0.0, 0.5}) {
            PhysicsWorld world = new PhysicsWorld();
            RigidBody[] rod = new RigidBody[1];
            HingeJoint joint = pendulum(world, rod);
            double limit = 0.5;
            joint.setLimits(-limit, limit);
            joint.setLimitRestitution(restitution);
            // Starre Drehung um den Aufhängepunkt mit 8 rad/s: ω um die Achse plus passende Schwerpunktgeschwindigkeit.
            rod[0].setAngularVelocity(new Vec3(0, 0, 8.0));
            rod[0].setLinearVelocity(new Vec3(4.0, 0, 0));
            double maxAngle = -10;
            double minAngle = 10;
            double speedBeforeImpact = 0;
            double speedAfterImpact = 0;
            for (int i = 0; i < 240; i++) {
                double before = joint.angularSpeed();
                world.step(DT);
                double angle = joint.angle();
                maxAngle = Math.max(maxAngle, angle);
                minAngle = Math.min(minAngle, angle);
                if (restitution > 0 && speedBeforeImpact == 0 && before > 2.0 && joint.angularSpeed() < 0) {
                    speedBeforeImpact = before;
                    speedAfterImpact = joint.angularSpeed();
                }
            }
            System.out.printf("#3639 Pendel e=%.1f: Winkel [%.4f, %.4f] rad, Grenze ±%.1f%n", restitution, minAngle,
                    maxAngle, limit);
            assertTrue(maxAngle <= limit + OVERSHOOT, "Überschwingen oben: " + Math.toDegrees(maxAngle - limit));
            assertTrue(minAngle >= -limit - OVERSHOOT, "Überschwingen unten: " + Math.toDegrees(-limit - minAngle));
            assertTrue(maxAngle > limit - 0.05, "Grenze wurde nicht erreicht: " + maxAngle);
            if (restitution > 0) {
                // Der Rückprall ist deutlich vorhanden (Gravitation und Diskretisierung verfälschen den Faktor leicht).
                assertTrue(speedBeforeImpact > 0 && -speedAfterImpact > 0.25 * speedBeforeImpact,
                        "Rückprall " + speedBeforeImpact + " → " + speedAfterImpact);
            }
        }
    }

    @Test
    void doorDrivenByMotorStopsAtTheLimitWithoutOvershoot() {
        PhysicsWorld world = new PhysicsWorld();
        world.setGravity(new Vec3(0, -9.81, 0));
        RigidBody frame = world.createBody(new BoxShape(new Vec3(0.1, 1, 0.1)), 0, Vec3.ZERO, Quat.IDENTITY);
        RigidBody door = world.createBody(new BoxShape(new Vec3(0.5, 1, 0.025)), 10.0, new Vec3(0.5, 0, 0),
                Quat.IDENTITY);
        HingeJoint hinge = new HingeJoint(frame, door, Vec3.ZERO, new Vec3(-0.5, 0, 0), Vec3.UNIT_Y, Vec3.UNIT_Y);
        double limit = Math.PI / 2;
        hinge.setLimits(0.0, limit);
        hinge.setMotor(3.0, 500.0);
        world.addJoint(hinge);
        double maxAngle = 0;
        double midSpeed = Double.NaN;
        for (int i = 0; i < 180; i++) {
            world.step(DT);
            maxAngle = Math.max(maxAngle, hinge.angle());
            if (hinge.angle() > 0.5 && hinge.angle() < 1.2) {
                midSpeed = hinge.angularSpeed();
            }
            assertTrue(hinge.angle() >= -OVERSHOOT, "Unterschwingen: " + hinge.angle());
        }
        System.out.printf("#3639 Tür: max %.5f rad (Grenze %.5f), Zwischengeschwindigkeit %.4f rad/s%n", maxAngle,
                limit, midSpeed);
        assertTrue(maxAngle <= limit + OVERSHOOT, "Überschwingen: " + Math.toDegrees(maxAngle - limit));
        assertEquals(limit, hinge.angle(), Math.toRadians(0.2));
        assertEquals(3.0, midSpeed, 0.03);
        // Tür bleibt am Anschlag: keine Restgeschwindigkeit.
        assertEquals(0.0, hinge.angularSpeed(), 1e-3);
        // Die Tür bleibt am Scharnier: Pivot-Abweichung < 1 mm.
        assertTrue(door.toWorld(new Vec3(-0.5, 0, 0)).length() < 1e-3);
    }

    @Test
    void motorReachesTargetVelocityUnderGravityLoadAndRespectsTorqueCap() {
        for (double maxTorque : new double[] {200.0, 20.0}) {
            PhysicsWorld world = new PhysicsWorld();
            // Waagerechter Arm (Länge 2, Masse 5): Lastmoment der Schwerkraft m·g·L/2 ≈ 49 N·m.
            RigidBody frame = world.createBody(new BoxShape(new Vec3(0.1, 0.1, 0.1)), 0, Vec3.ZERO, Quat.IDENTITY);
            RigidBody arm = world.createBody(new BoxShape(new Vec3(1, 0.05, 0.05)), 5.0, new Vec3(1, 0, 0),
                    Quat.IDENTITY);
            HingeJoint hinge = new HingeJoint(frame, arm, Vec3.ZERO, new Vec3(-1, 0, 0), Vec3.UNIT_Z, Vec3.UNIT_Z);
            hinge.setMotor(1.0, maxTorque);
            world.addJoint(hinge);
            double speedAfterRamp = Double.NaN;
            for (int i = 0; i < 60; i++) {
                world.step(DT);
                if (i == 40) {
                    speedAfterRamp = hinge.angularSpeed();
                }
            }
            System.out.printf("#3639 Motor maxTorque=%.0f: Geschwindigkeit %.4f rad/s, Winkel %.3f%n", maxTorque,
                    speedAfterRamp, hinge.angle());
            if (maxTorque > 100) {
                assertEquals(1.0, speedAfterRamp, 0.01);
                assertTrue(hinge.angle() > 0.5);
            } else {
                // Moment reicht nicht gegen die Last: der Arm sinkt trotz Motor.
                assertTrue(speedAfterRamp < 0.0, "Arm hätte sinken müssen: " + speedAfterRamp);
            }
        }
    }
}

package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link SpeculativeContacts} ({@code #3654}): Ein mit 120 rad/s rotierender Propeller durchdringt
 * einen 5 cm dicken Stab bei {@code dt = 1/60 s} ohne Substepping nicht.
 */
class SpeculativeContactsTest {

    private static final double DT = 1.0 / 60.0;
    private static final double OMEGA = 120.0;

    private static double bladeAngle(RigidBody blade) {
        Vec3 dir = blade.orientation().rotate(Vec3.UNIT_X);
        return Math.atan2(dir.y(), dir.x());
    }

    /**
     * Baut eine Propeller-Szene (Klinge 1 m lang, 4 cm dick, um Z bei 120 rad/s drehend) mit einem statischen
     * 5-cm-Stab bei {@code rodAngle}. Gibt den größten erreichten Klingenwinkel in den ersten 10 Ticks zurück.
     */
    private static double runPropeller(double rodAngle, boolean speculative, boolean rodCreatedFirst, boolean hinged) {
        PhysicsWorld world = new PhysicsWorld();
        world.setGravity(Vec3.ZERO);
        world.setSpeculativeContactsEnabled(speculative);
        double rodRadius = 0.025;
        double rodDist = 0.42;
        Vec3 rodPos = new Vec3(rodDist * Math.cos(rodAngle), rodDist * Math.sin(rodAngle), 0.0);
        RigidBody rod = null;
        if (rodCreatedFirst) {
            rod = world.createBody(new BoxShape(new Vec3(rodRadius, rodRadius, 0.3)), 0.0, rodPos, Quat.IDENTITY);
        }
        RigidBody blade = world.createBody(new BoxShape(new Vec3(0.5, 0.02, 0.02)), 1.0, Vec3.ZERO, Quat.IDENTITY);
        if (!rodCreatedFirst) {
            rod = world.createBody(new BoxShape(new Vec3(rodRadius, rodRadius, 0.3)), 0.0, rodPos, Quat.IDENTITY);
        }
        if (hinged) {
            RigidBody pivot = world.createBody(new BoxShape(new Vec3(0.05, 0.05, 0.05)), 0.0, Vec3.ZERO, Quat.IDENTITY);
            HingeJoint hinge = new HingeJoint(pivot, blade, Vec3.ZERO, Vec3.ZERO, Vec3.UNIT_Z, Vec3.UNIT_Z);
            world.addJoint(hinge);
        }
        blade.setAngularVelocity(new Vec3(0.0, 0.0, OMEGA));
        double maxAngle = 0.0;
        for (int i = 0; i < 10; i++) {
            world.step(DT);
            maxAngle = Math.max(maxAngle, bladeAngle(blade));
            if (speculative && !hinged) {
                assertFalse(GjkEpa.collide(blade.support(), rod.support()).intersecting(),
                        "free blade penetrated rod at tick " + i);
            }
        }
        assertTrue(rod != null);
        return maxAngle;
    }

    @Test
    void fastRotatingPropellerStopsBeforeFiveCentimeterRodWithoutSubstepping() {
        double[] rodAngles = {0.55, 1.15};
        for (double rodAngle : rodAngles) {
            double maxBladeFirst = runPropeller(rodAngle, true, false, true);
            double maxRodFirst = runPropeller(rodAngle, true, true, true);
            runPropeller(rodAngle, true, false, false); // freie Klinge: prallt ohne Durchdringung ab
            assertTrue(maxBladeFirst < rodAngle,
                    "hinged blade tunneled at rodAngle=" + rodAngle + ", reached=" + maxBladeFirst);
            assertTrue(maxRodFirst < rodAngle,
                    "rod-first blade tunneled at rodAngle=" + rodAngle + ", reached=" + maxRodFirst);

            double withoutSpeculative = runPropeller(rodAngle, false, false, true);
            assertTrue(withoutSpeculative > rodAngle,
                    "control case without speculative contacts should tunnel at rodAngle=" + rodAngle
                            + ", reached=" + withoutSpeculative);
        }
    }

    @Test
    void fastTranslatingBodyStopsBeforeThinWallWithSpeculativeContacts() {
        PhysicsWorld world = new PhysicsWorld();
        world.setGravity(Vec3.ZERO);
        world.setSpeculativeContactsEnabled(true);
        world.createBody(new BoxShape(new Vec3(0.025, 2.0, 2.0)), 0.0, Vec3.ZERO, Quat.IDENTITY);
        RigidBody bullet = world.createBody(new SphereShape(0.1), 1.0, new Vec3(-2.0, 0.0, 0.0), Quat.IDENTITY);
        bullet.setLinearVelocity(new Vec3(300.0, 0.0, 0.0));
        for (int i = 0; i < 6; i++) {
            world.step(DT);
            assertTrue(bullet.position().x() < 0.0,
                    "bullet penetrated wall at tick " + i + ", x=" + bullet.position().x());
        }
    }

    @Test
    void marginScalesWithVelocityAndRotation() {
        PhysicsWorld world = new PhysicsWorld();
        RigidBody slow = world.createBody(new BoxShape(new Vec3(0.5, 0.02, 0.02)), 1.0, Vec3.ZERO, Quat.IDENTITY);
        RigidBody rod = world.createBody(new BoxShape(new Vec3(0.025, 0.025, 0.3)), 0.0,
                new Vec3(0.4, 0.3, 0.0), Quat.IDENTITY);
        assertEquals(PhysicsWorld.SPECULATIVE_MARGIN,
                SpeculativeContacts.pairMargin(slow, rod, DT, PhysicsWorld.SPECULATIVE_MARGIN), 0.0);
        slow.setAngularVelocity(new Vec3(0.0, 0.0, OMEGA));
        double fastMargin = SpeculativeContacts.pairMargin(slow, rod, DT, PhysicsWorld.SPECULATIVE_MARGIN);
        assertTrue(fastMargin > 0.9, "expected swept margin > 0.9 m, was " + fastMargin);
        assertFalse(world.isSpeculativeContactsEnabled(), "default must stay disabled for backward compatibility");
    }
}

package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #3640}: Eine Kette aus 10 Ball-Socket-Gliedern hält unter 10 g Schwerkraft die
 * Pivot-Distanz auf weniger als 1 mm Abweichung und respektiert den Kegelwinkel.
 */
class BallSocketJointTest {

    private static final int LINKS = 10;
    private static final double LINK_HALF_LENGTH = 0.2;

    /** Baut eine Kette; Glieder liegen anfangs waagerecht entlang +X und fallen unter Schwerkraft nach unten. */
    private static List<BallSocketJoint> buildChain(PhysicsWorld world) {
        RigidBody anchor = world.createBody(new BoxShape(new Vec3(0.1, 0.1, 0.1)), 0, Vec3.ZERO, Quat.IDENTITY);
        List<BallSocketJoint> joints = new ArrayList<>();
        RigidBody previous = anchor;
        Vec3 previousPivot = Vec3.ZERO;
        for (int i = 0; i < LINKS; i++) {
            Vec3 center = new Vec3((2 * i + 1) * LINK_HALF_LENGTH, 0, 0);
            RigidBody link = world.createBody(new BoxShape(new Vec3(LINK_HALF_LENGTH, 0.05, 0.05)), 1.0, center,
                    Quat.IDENTITY);
            BallSocketJoint joint = new BallSocketJoint(previous, link, previousPivot,
                    new Vec3(-LINK_HALF_LENGTH, 0, 0));
            world.addJoint(joint);
            joints.add(joint);
            previous = link;
            previousPivot = new Vec3(LINK_HALF_LENGTH, 0, 0);
        }
        return joints;
    }

    private static void configure(PhysicsWorld world) {
        world.setGravity(new Vec3(0, -98.1, 0));
        world.setJointIterations(60, 30);
    }

    @Test
    void tenLinkChainUnderTenGKeepsPivotsWithinOneMillimetre() {
        PhysicsWorld world = new PhysicsWorld();
        configure(world);
        List<BallSocketJoint> joints = buildChain(world);
        double worst = 0;
        double worstAfterSettling = 0;
        int steps = 720;
        for (int i = 0; i < steps; i++) {
            world.step(1.0 / 480.0);
            double error = 0;
            for (BallSocketJoint joint : joints) {
                error = Math.max(error, joint.pivotError());
            }
            worst = Math.max(worst, error);
            if (i > 480) {
                worstAfterSettling = Math.max(worstAfterSettling, error);
            }
        }
        System.out.printf("#3640 Kette 10 Glieder @10g: max Pivot-Abweichung %.4f mm (nach 1 s: %.4f mm)%n",
                worst * 1000.0, worstAfterSettling * 1000.0);
        assertTrue(worst < 1e-3, "Pivot-Abweichung " + worst * 1000.0 + " mm");
    }

    @Test
    void hangingChainHoldsAtRestUnderTenG() {
        PhysicsWorld world = new PhysicsWorld();
        configure(world);
        RigidBody anchor = world.createBody(new BoxShape(new Vec3(0.1, 0.1, 0.1)), 0, Vec3.ZERO, Quat.IDENTITY);
        List<BallSocketJoint> joints = new ArrayList<>();
        RigidBody previous = anchor;
        Vec3 previousPivot = Vec3.ZERO;
        for (int i = 0; i < LINKS; i++) {
            Vec3 center = new Vec3(0, -(2 * i + 1) * LINK_HALF_LENGTH, 0);
            RigidBody link = world.createBody(new BoxShape(new Vec3(0.05, LINK_HALF_LENGTH, 0.05)), 1.0, center,
                    Quat.IDENTITY);
            BallSocketJoint joint = new BallSocketJoint(previous, link, previousPivot,
                    new Vec3(0, LINK_HALF_LENGTH, 0));
            world.addJoint(joint);
            joints.add(joint);
            previous = link;
            previousPivot = new Vec3(0, -LINK_HALF_LENGTH, 0);
        }
        double worst = 0;
        for (int i = 0; i < 480; i++) {
            world.step(1.0 / 240.0);
            for (BallSocketJoint joint : joints) {
                worst = Math.max(worst, joint.pivotError());
            }
        }
        System.out.printf("#3640 hängende Kette @10g: max Pivot-Abweichung %.5f mm, Spitze y=%.5f%n", worst * 1000.0,
                previous.position().y());
        assertTrue(worst < 1e-3, "Pivot-Abweichung " + worst * 1000.0 + " mm");
        // Ruhelage: Kette hängt senkrecht, Länge unverändert.
        assertEquals(-(2 * LINKS - 1) * LINK_HALF_LENGTH, previous.position().y(), 1e-3);
        assertEquals(0.0, previous.position().x(), 1e-3);
    }

    @Test
    void coneLimitIsRespectedWhileTheKickedChainSwings() {
        PhysicsWorld world = new PhysicsWorld();
        configure(world);
        double cone = Math.toRadians(15.0);
        RigidBody previous = world.createBody(new BoxShape(new Vec3(0.1, 0.1, 0.1)), 0, Vec3.ZERO, Quat.IDENTITY);
        List<BallSocketJoint> joints = new ArrayList<>();
        Vec3 previousPivot = Vec3.ZERO;
        for (int i = 0; i < LINKS; i++) {
            RigidBody link = world.createBody(new BoxShape(new Vec3(0.05, LINK_HALF_LENGTH, 0.05)), 1.0,
                    new Vec3(0, -(2 * i + 1) * LINK_HALF_LENGTH, 0), Quat.IDENTITY);
            link.setLinearVelocity(new Vec3(4, 0, 0));
            BallSocketJoint joint = new BallSocketJoint(previous, link, previousPivot,
                    new Vec3(0, LINK_HALF_LENGTH, 0));
            joint.setConeLimit(Vec3.UNIT_Y, Vec3.UNIT_Y, cone);
            world.addJoint(joint);
            joints.add(joint);
            previous = link;
            previousPivot = new Vec3(0, -LINK_HALF_LENGTH, 0);
        }
        double worstCone = 0;
        double worstPivot = 0;
        for (int i = 0; i < 480; i++) {
            world.step(1.0 / 240.0);
            for (BallSocketJoint joint : joints) {
                worstCone = Math.max(worstCone, joint.coneAngle());
                worstPivot = Math.max(worstPivot, joint.pivotError());
            }
        }
        System.out.printf("#3640 Kegel %.1f°: max Winkel %.4f°, Pivot-Abweichung %.4f mm%n", Math.toDegrees(cone),
                Math.toDegrees(worstCone), worstPivot * 1000.0);
        assertTrue(worstCone <= cone + Math.toRadians(0.1), "Kegel überschritten: " + Math.toDegrees(worstCone));
        assertTrue(worstCone > cone - Math.toRadians(1.0), "Kegel wurde nie erreicht: " + Math.toDegrees(worstCone));
        assertTrue(worstPivot < 1e-3, "Pivot-Abweichung " + worstPivot * 1000.0 + " mm");
    }

    @Test
    void shoulderSwingsFreelyWithoutConeLimit() {
        PhysicsWorld world = new PhysicsWorld();
        RigidBody frame = world.createBody(new BoxShape(new Vec3(0.1, 0.1, 0.1)), 0, Vec3.ZERO, Quat.IDENTITY);
        RigidBody arm = world.createBody(new BoxShape(new Vec3(0.5, 0.05, 0.05)), 2.0, new Vec3(0.5, 0, 0),
                Quat.IDENTITY);
        BallSocketJoint joint = new BallSocketJoint(frame, arm, Vec3.ZERO, new Vec3(-0.5, 0, 0));
        world.addJoint(joint);
        arm.setAngularVelocity(new Vec3(3, 2, 1));
        double maxAngleFromStart = 0;
        for (int i = 0; i < 120; i++) {
            world.step(1.0 / 60.0);
            assertTrue(joint.pivotError() < 1e-3);
            maxAngleFromStart = Math.max(maxAngleFromStart,
                    Math.acos(Math.max(-1, Math.min(1, arm.orientation().rotate(Vec3.UNIT_X).dot(Vec3.UNIT_X)))));
        }
        assertTrue(maxAngleFromStart > 1.5, "Der Arm sollte frei schwingen: " + maxAngleFromStart);
    }
}

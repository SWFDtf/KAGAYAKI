package de.swfdtf.physics;

import de.swfdtf.math.Quat;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link FixedJoint} ({@code #3655}): 6-DOF-Weld mit Compliance, deterministischem Bruch bei
 * {@code breakForce}/{@code breakTorque} und {@link JointBreakListener#onJointBreak}.
 */
class FixedJointTest {

    private static final double DT = 1.0 / 60.0;

    @Test
    void weldHoldsCantileverBeamRigidlyUnderGravity() {
        PhysicsWorld world = new PhysicsWorld();
        RigidBody wall = world.createBody(new BoxShape(new Vec3(0.2, 1.0, 0.5)), 0.0, new Vec3(-1.2, 0.0, 0.0),
                Quat.IDENTITY);
        RigidBody beam = world.createBody(new BoxShape(new Vec3(1.0, 0.1, 0.1)), 10.0, new Vec3(0.0, 0.0, 0.0),
                Quat.IDENTITY);
        FixedJoint weld = new FixedJoint(wall, beam, new Vec3(-1.0, 0.0, 0.0));
        world.addJoint(weld);
        for (int i = 0; i < 120; i++) {
            world.step(DT);
        }
        assertTrue(weld.linearError() < 1e-4, "linear error " + weld.linearError());
        assertTrue(weld.angularError() < 1e-4, "angular error " + weld.angularError());
        assertEquals(98.1, weld.lastForce(), 1.0);
        assertEquals(98.1, weld.lastTorque(), 1.0);
        assertFalse(weld.isBroken());
    }

    @Test
    void beamBreaksDeterministicallyWhenBreakForceIsExceededAndFiresEvent() {
        PhysicsWorld world = new PhysicsWorld();
        List<String> events = new ArrayList<>();
        world.setJointBreakListener((joint, force, torque) ->
                events.add(String.format("step=%d force=%.2f", world.stepCount(), force)));

        RigidBody ceiling = world.createBody(new BoxShape(new Vec3(1.0, 0.2, 1.0)), 0.0, new Vec3(0.0, 5.0, 0.0),
                Quat.IDENTITY);
        RigidBody beam = world.createBody(new BoxShape(new Vec3(0.2, 0.5, 0.2)), 10.0, new Vec3(0.0, 4.3, 0.0),
                Quat.IDENTITY);
        FixedJoint weld = new FixedJoint(ceiling, beam, new Vec3(0.0, 4.8, 0.0));
        weld.setBreakForce(100.0);
        world.addJoint(weld);

        // Unter 100 N (m*g = 98,1 N): Gelenk hält.
        for (int i = 0; i < 30; i++) {
            world.step(DT);
        }
        assertFalse(weld.isBroken());
        assertTrue(events.isEmpty());
        assertEquals(1, world.joints().size());

        // Erhöhe Schwerkraft so, dass m*g = 105 N > 100 N: bricht exakt im nächsten Schritt.
        world.setGravity(new Vec3(0.0, -10.5, 0.0));
        world.step(DT);
        assertTrue(weld.isBroken());
        assertEquals(0, world.joints().size());
        assertEquals(1, events.size());
        assertEquals(105.0, weld.lastForce(), 1.0);

        double yAtBreak = beam.position().y();
        for (int i = 0; i < 30; i++) {
            world.step(DT);
        }
        assertTrue(beam.position().y() < yAtBreak - 1.0, "broken beam must fall freely");
        assertEquals(1, events.size(), "break event must fire exactly once");
    }

    @Test
    void cantileverBreaksOnBreakTorqueThreshold() {
        PhysicsWorld world = new PhysicsWorld();
        List<Joint> broken = new ArrayList<>();
        world.setJointBreakListener((joint, force, torque) -> broken.add(joint));
        RigidBody wall = world.createBody(new BoxShape(new Vec3(0.2, 1.0, 0.5)), 0.0, new Vec3(-1.2, 0.0, 0.0),
                Quat.IDENTITY);
        RigidBody beam = world.createBody(new BoxShape(new Vec3(1.0, 0.1, 0.1)), 10.0, new Vec3(0.0, 0.0, 0.0),
                Quat.IDENTITY);
        FixedJoint weld = new FixedJoint(wall, beam, new Vec3(-1.0, 0.0, 0.0));
        weld.setBreakTorque(90.0);
        world.addJoint(weld);
        world.step(DT);
        assertTrue(weld.isBroken());
        assertEquals(List.of(weld), broken);
        assertEquals(98.1, weld.lastTorque(), 1.0);
    }

    @Test
    void complianceAllowsElasticSagMatchingHookesLaw() {
        PhysicsWorld world = new PhysicsWorld();
        double compliance = 0.002; // m/N -> bei 98,1 N ca. 0,196 m Absenkung
        RigidBody ceiling = world.createBody(new BoxShape(new Vec3(0.5, 0.1, 0.5)), 0.0, new Vec3(0.0, 5.0, 0.0),
                Quat.IDENTITY);
        RigidBody mass = world.createBody(new BoxShape(new Vec3(0.2, 0.2, 0.2)), 10.0, new Vec3(0.0, 4.7, 0.0),
                Quat.IDENTITY);
        mass.setLinearDamping(2.0);
        FixedJoint soft = new FixedJoint(ceiling, mass, new Vec3(0.0, 4.9, 0.0));
        soft.setLinearCompliance(compliance);
        world.addJoint(soft);
        for (int i = 0; i < 300; i++) {
            world.step(DT);
        }
        double expectedSag = 10.0 * 9.81 * compliance;
        assertEquals(expectedSag, soft.linearError(), expectedSag * 0.05);
    }

    @Test
    void snapshotAndRestorePreserveFixedJointState() {
        PhysicsWorld world = new PhysicsWorld();
        RigidBody wall = world.createBody(new BoxShape(new Vec3(0.2, 0.5, 0.2)), 0.0, new Vec3(-1.0, 0.0, 0.0),
                Quat.IDENTITY);
        RigidBody beam = world.createBody(new BoxShape(new Vec3(0.5, 0.1, 0.1)), 5.0, new Vec3(0.0, 0.0, 0.0),
                Quat.IDENTITY);
        FixedJoint weld = new FixedJoint(wall, beam, new Vec3(-0.5, 0.0, 0.0));
        world.addJoint(weld);
        for (int i = 0; i < 20; i++) {
            world.step(DT);
        }
        ByteBuffer snap = world.snapshot();
        for (int i = 0; i < 40; i++) {
            world.step(DT);
        }
        Vec3 expectedPos = beam.position();
        world.restore(snap);
        for (int i = 0; i < 40; i++) {
            world.step(DT);
        }
        assertEquals(Double.doubleToRawLongBits(expectedPos.x()), Double.doubleToRawLongBits(beam.position().x()));
        assertEquals(Double.doubleToRawLongBits(expectedPos.y()), Double.doubleToRawLongBits(beam.position().y()));
        assertEquals(Double.doubleToRawLongBits(expectedPos.z()), Double.doubleToRawLongBits(beam.position().z()));
    }
}

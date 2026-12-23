package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Ragdoll2DTest {

    private static Ragdoll2D arm(double breakForce, Ragdoll2D.Limb[] out) {
        Ragdoll2D doll = new Ragdoll2D();
        out[0] = doll.addLimb(0.5, 0, 0, 1, 2);
        out[1] = doll.addLimb(1.5, 0, 0, 1, 1);
        doll.connect(out[0], out[1], 1, 0).breakForce(breakForce).limits(-1, 1);
        return doll;
    }

    private static double[] momentum(Ragdoll2D.Limb[] limbs) {
        double[] p = new double[3];
        for (Ragdoll2D.Limb l : limbs) {
            p[0] += l.mass() * l.vx();
            p[1] += l.mass() * l.vy();
            p[2] += l.mass() * (l.x() * l.vy() - l.y() * l.vx()) + l.inertia() * l.omega();
        }
        return p;
    }

    private static double[] run(double impulse, double breakForce, boolean expectBreak) {
        Ragdoll2D.Limb[] limbs = new Ragdoll2D.Limb[2];
        Ragdoll2D doll = arm(breakForce, limbs);
        limbs[1].applyImpulse(impulse, impulse, 2, 0);
        double[] before = momentum(limbs);
        for (int i = 0; i < 120; i++) {
            doll.step(1.0 / 60);
        }
        assertArrayEquals(before, momentum(limbs), 1e-6);
        assertEquals(expectBreak, doll.joints().get(0).isBroken());
        return new double[] {limbs[0].x(), limbs[0].y(), limbs[1].x(), limbs[1].y(), limbs[1].angle()};
    }

    @Test
    void impulseAboveBreakForceBreaksDeterministicallyAndConservesMomentum() {
        assertArrayEquals(run(20, 100, true), run(20, 100, true), 0.0);
        double[] held = run(0.5, 100, false);
        assertEquals(1.0, Math.hypot(held[2] - held[0], held[3] - held[1]), 0.1);
    }

    @Test
    void limitsAndMotorTorque() {
        Ragdoll2D.Limb[] limbs = new Ragdoll2D.Limb[2];
        Ragdoll2D doll = arm(Double.POSITIVE_INFINITY, limbs);
        doll.joints().get(0).motor(3, 5);
        for (int i = 0; i < 240; i++) {
            doll.step(1.0 / 60);
        }
        assertEquals(1.0, doll.joints().get(0).relativeAngle(), 0.05);
        assertFalse(doll.joints().get(0).isBroken());
    }

    @Test
    void activationKeepsPoseAndVelocityAndBlendsBack() {
        Skeleton2D before = skeleton(0.0);
        Skeleton2D now = skeleton(0.02);
        Ragdoll2D doll = Ragdoll2D.activate(before, now, 1.0 / 60, 1.0);
        BoneNode2D lower = now.bone("lower");
        assertTrue(doll.limbOf(lower).omega() > 1.0);
        doll.setGravity(9.81);
        double start = lower.rotation();
        doll.step(1.0 / 60);
        doll.applyTo(now, 1.0);
        assertEquals(start, lower.rotation(), 0.01);
        for (int i = 0; i < 60; i++) {
            doll.step(1.0 / 60);
        }
        doll.applyTo(now, 0.5);
        assertEquals(doll.limbOf(lower).x(), (lower.worldX() + lower.tipX()) / 2, 0.1);
    }

    private static Skeleton2D skeleton(double bend) {
        Skeleton2D sk = new Skeleton2D();
        BoneNode2D upper = sk.addBone("upper", null, 1);
        sk.addBone("lower", upper, 1).setLocal(1, 0, bend, 1, 1);
        sk.update();
        return sk;
    }
}

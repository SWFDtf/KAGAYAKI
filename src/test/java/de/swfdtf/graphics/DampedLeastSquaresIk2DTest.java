package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DampedLeastSquaresIk2DTest {

    @Test
    void stretchedArmOverreachIsSmoothWithoutNanOrJitter() {
        Skeleton2D sk = new Skeleton2D();
        BoneNode2D upper = sk.addBone("upper", null, 1);
        BoneNode2D lower = sk.addBone("lower", upper, 1);
        lower.setLocal(1, 0, 0, 1, 1);
        DampedLeastSquaresIk2D ik = new DampedLeastSquaresIk2D(sk, 0.3, 0.2, 0.1);
        double prevX = 2;
        double prevY = 0;
        double prevElbow = 0;
        double prevChange = 0;
        for (int frame = 0; frame <= 600; frame++) {
            // Ziel wandert von innen (1,2) bis weit außerhalb (3,6) und zurück.
            double r = 1.2 + 2.4 * Math.sin(Math.PI * frame / 600.0);
            ik.setTarget(lower, r * Math.cos(0.5), r * Math.sin(0.5));
            ik.solve(4);
            assertTrue(Double.isFinite(lower.tipX()) && Double.isFinite(lower.tipY()));
            if (frame > 60) {
                assertTrue(Math.hypot(lower.tipX() - prevX, lower.tipY() - prevY) < 0.08, "Sprung " + frame);
            }
            double change = lower.rotation() - prevElbow;
            if (frame > 60) {
                assertTrue(change * prevChange >= 0 || Math.min(Math.abs(change), Math.abs(prevChange)) < 0.005,
                        "Zucken bei Frame " + frame + ": " + prevChange + " / " + change);
            }
            prevChange = change;
            prevElbow = lower.rotation();
            prevX = lower.tipX();
            prevY = lower.tipY();
        }
        ik.setTarget(lower, 5, 0);
        ik.solve(500);
        double a = upper.rotation();
        double b = lower.rotation();
        for (int i = 0; i < 50; i++) {
            ik.solve(1);
            assertEquals(a, upper.rotation(), 1e-3);
            assertEquals(b, lower.rotation(), 1e-3);
        }
        assertEquals(2.0, lower.tipX(), 1e-3);
    }

    @Test
    void collinearTargetInsideReachBendsInsteadOfFreezing() {
        Skeleton2D sk = new Skeleton2D();
        BoneNode2D upper = sk.addBone("upper", null, 1);
        BoneNode2D lower = sk.addBone("lower", upper, 1);
        lower.setLocal(1, 0, 0, 1, 1);
        DampedLeastSquaresIk2D ik = new DampedLeastSquaresIk2D(sk, 0.2, 0.2, 0.1);
        ik.setTarget(lower, 1, 0);
        assertTrue(ik.solve(400) < 0.02);
    }

    @Test
    void branchedRigReachesHandFootAndHeadTogether() {
        Skeleton2D sk = new Skeleton2D();
        BoneNode2D spine = sk.addBone("spine", null, 2);
        spine.setLocal(0, 0, -Math.PI / 2, 1, 1);
        BoneNode2D head = sk.addBone("head", spine, 0.6);
        head.setLocal(2, 0, 0.1, 1, 1);
        BoneNode2D arm = sk.addBone("arm", spine, 1);
        arm.setLocal(1.8, 0, 1.2, 1, 1);
        BoneNode2D hand = sk.addBone("fore", arm, 1);
        hand.setLocal(1, 0, 0.3, 1, 1);
        BoneNode2D leg = sk.addBone("leg", null, 1);
        leg.setLocal(0, 0, 1.4, 1, 1);
        BoneNode2D foot = sk.addBone("shin", leg, 1);
        foot.setLocal(1, 0, 0.3, 1, 1);
        DampedLeastSquaresIk2D ik = new DampedLeastSquaresIk2D(sk, 0.2, 0.3, 0.1);
        ik.setTarget(head, 0.3, -2.5);
        ik.setTarget(hand, 1.5, -1.5);
        ik.setTarget(foot, 0.6, 1.7);
        assertTrue(ik.solve(500) < 0.02);
    }
}

package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4858}: nach einem Trefferimpuls kehrt {@link PoweredRagdoll} innerhalb von 1 s
 * ohne Pose-Sprung zur Animationspose zurück.
 */
class PoweredRagdollTest {

    @Test
    void returnsToAnimationWithinOneSecondWithoutPoseJump() {
        SkeletonAsset skeleton = AnimationTestData.humanoid(false);
        PoseBuffer target = new PoseBuffer(skeleton, 1);
        PoseBuffer output = new PoseBuffer(skeleton, 1);
        PoweredRagdoll ragdoll = new PoweredRagdoll(skeleton);
        ragdoll.resetToPose(target, 0);

        int spine = skeleton.indexOf("spine2");
        int upperArm = skeleton.indexOf("upperArmL");

        // Kräftiger Treffer auf Wirbelsäule und Arm
        ragdoll.applyHitImpulse(spine, 10f, 0f, -6f, 0.15f, 0.35f);
        ragdoll.applyHitImpulse(upperArm, -12f, 4f, 0f, 0.10f, 0.35f);

        float dt = 1f / 60f;
        float peakError = 0f;
        float prevError = ragdoll.maxAngleError(target, 0);
        float maxFrameJump = 0f;

        for (int frame = 0; frame < 60; frame++) {
            ragdoll.step(target, 0, dt);
            float err = ragdoll.maxAngleError(target, 0);
            peakError = Math.max(peakError, err);
            maxFrameJump = Math.max(maxFrameJump, Math.abs(err - prevError));
            prevError = err;
        }

        ragdoll.writePose(target, 0, output, 0);
        float finalError = ragdoll.maxAngleError(target, 0);
        System.out.printf("PoweredRagdoll: peak=%.3f rad, maxFrameJump=%.3f rad, final(1s)=%.4f rad%n",
                peakError, maxFrameJump, finalError);

        assertTrue(peakError > 0.15f, "Treffer muss sichtbare Auslenkung erzeugen");
        assertTrue(maxFrameJump < 0.25f, "Kein Pose-Sprung pro Frame erlaubt (war " + maxFrameJump + " rad)");
        assertTrue(finalError < Math.toRadians(2.0), "Nach 1 s muss Animation erreicht sein (war " + finalError + ")");
        assertTrue(ragdoll.motorWeight(spine) > 0.999f, "Motorgewicht muss wieder auf 1 sein");
    }
}

package de.swfdtf.graphics;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4855}: bei 30 % höherer Laufgeschwindigkeit als im Clip hält {@link StrideWarper}
 * das Fußrutschen während der Standphase unter 2 cm und unterstützt Orientierungs-Warping.
 */
class StrideWarperTest {

    private static void poseWithFeet(PoseBuffer pose, int index, RigPose rig, int hips,
                                     int upL, int legL, int footL, Vector3f targetL,
                                     int upR, int legR, int footR, Vector3f targetR) {
        pose.setBindPose(index);
        pose.set(PoseBuffer.TY, index, hips, 0.85f);
        rig.load(pose, index);
        Vector3f poleL = new Vector3f(-0.1f, 0.45f, 1.0f);
        Vector3f poleR = new Vector3f(0.1f, 0.45f, 1.0f);
        rig.solveTwoBone(upL, legL, footL, targetL, poleL);
        rig.solveTwoBone(upR, legR, footR, targetR, poleR);
        rig.storeRotations(pose, index);
    }

    @Test
    void footSlideStaysBelowTwoCentimetersAtThirtyPercentHigherSpeed() {
        SkeletonAsset skeleton = AnimationTestData.humanoid(false);
        RigPose rig = new RigPose(skeleton);
        int hips = skeleton.indexOf("hips");
        int upL = skeleton.indexOf("upLegL");
        int legL = skeleton.indexOf("legL");
        int footL = skeleton.indexOf("footL");
        int upR = skeleton.indexOf("upLegR");
        int legR = skeleton.indexOf("legR");
        int footR = skeleton.indexOf("footR");

        StrideWarper warper = new StrideWarper(skeleton, "hips", "upLegL", "legL", "footL",
                "upLegR", "legR", "footR");
        PoseBuffer pose = new PoseBuffer(skeleton, 1);

        float clipSpeed = 1.0f;
        float actualSpeed = 1.3f;
        float stanceDuration = 0.4f;
        int steps = 25;
        float minWorldZ = Float.POSITIVE_INFINITY;
        float maxWorldZ = Float.NEGATIVE_INFINITY;

        for (int i = 0; i <= steps; i++) {
            float t = stanceDuration * i / steps;
            // Im Clip bewegt sich der linke Standfuß lokal mit -clipSpeed rückwärts
            float leftLocalZ = 0.2f - clipSpeed * t;
            float rightLocalZ = -0.2f + clipSpeed * t;
            float rightY = 0.08f + 0.05f * (float) Math.sin(Math.PI * i / steps);
            poseWithFeet(pose, 0, rig, hips,
                    upL, legL, footL, new Vector3f(-0.1f, 0.0f, leftLocalZ),
                    upR, legR, footR, new Vector3f(0.1f, rightY, rightLocalZ));

            float scale = warper.warp(pose, 0, clipSpeed, actualSpeed, 0f, 1f, 0f, 1f, 0f);
            assertEquals(1.3f, scale, 1e-5f);

            rig.load(pose, 0);
            float rootWorldZ = actualSpeed * t;
            float footWorldZ = rootWorldZ + rig.position[footL].z;
            minWorldZ = Math.min(minWorldZ, footWorldZ);
            maxWorldZ = Math.max(maxWorldZ, footWorldZ);
            assertEquals(0f, rig.position[footL].y, 0.005f, "Standfuß muss Bodenkontakt halten");
        }

        float footSlide = maxWorldZ - minWorldZ;
        System.out.printf("StrideWarper +30%% speed: foot slide = %.4f m%n", footSlide);
        assertTrue(footSlide < 0.02f, "Fußrutschen war " + footSlide + " m (Limit 0.02 m)");
    }

    @Test
    void orientationWarpingRotatesStrideAxisIntoMoveDirection() {
        SkeletonAsset skeleton = AnimationTestData.humanoid(false);
        RigPose rig = new RigPose(skeleton);
        int hips = skeleton.indexOf("hips");
        int upL = skeleton.indexOf("upLegL");
        int legL = skeleton.indexOf("legL");
        int footL = skeleton.indexOf("footL");
        int upR = skeleton.indexOf("upLegR");
        int legR = skeleton.indexOf("legR");
        int footR = skeleton.indexOf("footR");

        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        poseWithFeet(pose, 0, rig, hips,
                upL, legL, footL, new Vector3f(-0.1f, 0.0f, 0.25f),
                upR, legR, footR, new Vector3f(0.1f, 0.0f, -0.25f));

        StrideWarper warper = new StrideWarper(skeleton, "hips", "upLegL", "legL", "footL",
                "upLegR", "legR", "footR");
        // Schritt im Clip entlang +Z, tatsächliche Laufrichtung entlang +X
        warper.warp(pose, 0, 1.0f, 1.0f, 0f, 1f, 1f, 0f, 0f);
        rig.load(pose, 0);
        assertTrue(rig.position[footL].x > 0.2f, "Linker Fuß muss nach +X gedreht sein");
        assertTrue(rig.position[footR].x < -0.2f, "Rechter Fuß muss nach -X gedreht sein");
    }
}

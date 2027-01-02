package de.swfdtf.graphics;

import org.joml.Quaternionf;
import org.junit.jupiter.api.Test;

import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4859}: {@link GetUpPoseMatcher} erkennt in 100 Zufallsstürzen stets korrekt
 * Bauch- oder Rückenlage und blendet die passende Aufsteh-Animation sprungsicher ein.
 */
class GetUpPoseMatcherTest {

    private static ClipAsset constantPoseClip(SkeletonAsset skeleton, String name, float hipsY) {
        int bones = skeleton.boneCount();
        int f10 = PoseBuffer.FLOATS_PER_BONE;
        float[] bind = skeleton.bindLocalPose();
        float[] samples = new float[2 * bones * f10];
        for (int f = 0; f < 2; f++) {
            for (int b = 0; b < bones; b++) {
                int o = (f * bones + b) * f10;
                System.arraycopy(bind, b * f10, samples, o, f10);
                if (b == 0) {
                    samples[o + PoseBuffer.TY] = hipsY;
                }
            }
        }
        return new ClipAsset(name, bones, 2, 30f, samples);
    }

    @Test
    void selectsCorrectGetUpVariantInOneHundredRandomFalls() {
        SkeletonAsset skeleton = AnimationTestData.humanoid(false);
        ClipAsset faceUpClip = constantPoseClip(skeleton, "getUpFaceUp", 1.15f);
        ClipAsset faceDownClip = constantPoseClip(skeleton, "getUpFaceDown", 0.85f);
        GetUpPoseMatcher matcher = new GetUpPoseMatcher(skeleton, "hips", faceUpClip, faceDownClip);

        PoseBuffer ragdoll = new PoseBuffer(skeleton, 1);
        SplittableRandom rng = new SplittableRandom(4859L);
        int hips = skeleton.indexOf("hips");
        int faceUpCount = 0;
        int faceDownCount = 0;

        for (int i = 0; i < 100; i++) {
            boolean expectedFaceUp = (i % 2 == 0);
            float yaw = (float) (rng.nextDouble() * Math.PI * 2.0);
            // Rückenlage: -90° um X (+Z zeigt nach +Y); Bauchlage: +90° um X (+Z zeigt nach -Y)
            float basePitch = expectedFaceUp ? (float) (-Math.PI / 2.0) : (float) (Math.PI / 2.0);
            float pitchJitter = (float) ((rng.nextDouble() - 0.5) * Math.toRadians(50.0));
            float rollJitter = (float) ((rng.nextDouble() - 0.5) * Math.toRadians(50.0));

            Quaternionf q = new Quaternionf()
                    .rotateY(yaw)
                    .rotateX(basePitch + pitchJitter)
                    .rotateZ(rollJitter)
                    .normalize();
            ragdoll.setBindPose(0);
            ragdoll.set(PoseBuffer.QX, 0, hips, q.x);
            ragdoll.set(PoseBuffer.QY, 0, hips, q.y);
            ragdoll.set(PoseBuffer.QZ, 0, hips, q.z);
            ragdoll.set(PoseBuffer.QW, 0, hips, q.w);

            GetUpPoseMatcher.MatchResult result = matcher.selectGetUp(ragdoll, 0, 0.3f);
            if (expectedFaceUp) {
                faceUpCount++;
                assertEquals(GetUpPoseMatcher.LyingOrientation.FACE_UP, result.orientation(),
                        "Sturz " + i + " war Rückenlage");
                assertSame(faceUpClip, result.clip());
            } else {
                faceDownCount++;
                assertEquals(GetUpPoseMatcher.LyingOrientation.FACE_DOWN, result.orientation(),
                        "Sturz " + i + " war Bauchlage");
                assertSame(faceDownClip, result.clip());
            }
        }
        assertEquals(50, faceUpCount);
        assertEquals(50, faceDownCount);
    }

    @Test
    void poseBlendStartsAtRagdollAndEndsAtGetUpClip() {
        SkeletonAsset skeleton = AnimationTestData.humanoid(false);
        ClipAsset faceUpClip = constantPoseClip(skeleton, "getUpFaceUp", 1.2f);
        ClipAsset faceDownClip = constantPoseClip(skeleton, "getUpFaceDown", 0.9f);
        GetUpPoseMatcher matcher = new GetUpPoseMatcher(skeleton, "hips", faceUpClip, faceDownClip);

        PoseBuffer ragdoll = new PoseBuffer(skeleton, 1);
        ragdoll.set(PoseBuffer.TY, 0, 0, 0.25f);
        Quaternionf onBack = new Quaternionf().rotateX((float) (-Math.PI / 2.0)).normalize();
        ragdoll.set(PoseBuffer.QX, 0, 0, onBack.x);
        ragdoll.set(PoseBuffer.QY, 0, 0, onBack.y);
        ragdoll.set(PoseBuffer.QZ, 0, 0, onBack.z);
        ragdoll.set(PoseBuffer.QW, 0, 0, onBack.w);

        GetUpPoseMatcher.MatchResult match = matcher.selectGetUp(ragdoll, 0, 0.4f);
        PoseBuffer out = new PoseBuffer(skeleton, 1);

        matcher.sampleBlended(ragdoll, 0, match, 0f, out, 0);
        assertEquals(0.25f, out.get(PoseBuffer.TY, 0, 0), 1e-5f);

        matcher.sampleBlended(ragdoll, 0, match, 0.2f, out, 0);
        assertTrue(out.get(PoseBuffer.TY, 0, 0) > 0.25f && out.get(PoseBuffer.TY, 0, 0) < 1.2f);

        matcher.sampleBlended(ragdoll, 0, match, 0.4f, out, 0);
        assertEquals(1.2f, out.get(PoseBuffer.TY, 0, 0), 1e-5f);
    }
}

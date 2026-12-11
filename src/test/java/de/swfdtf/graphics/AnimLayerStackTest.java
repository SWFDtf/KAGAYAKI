package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link AnimLayerStack} ({@code #4832}). */
class AnimLayerStackTest {

    private static final int F = PoseBuffer.FLOATS_PER_BONE;

    private final SkeletonAsset skeleton = AnimationTestData.humanoid(false);
    private final ClipAsset run = AnimationTestData.mocap(skeleton, 120, 60f, 1L);
    /** Atem-Clip, der absichtlich auf allen Bones Bewegung enthält. */
    private final ClipAsset breathe = AnimationTestData.mocap(skeleton, 120, 60f, 2L);

    @Test
    void additiveBreathingLayerOnRunMovesOnlyMaskedChestAndShoulders() {
        AnimLayerStack stack = new AnimLayerStack(skeleton);
        float[] mask = AnimLayerStack.mask(skeleton, "spine3", "shoulderL", "shoulderR");
        int layer = stack.addLayer(breathe, AnimLayerStack.Mode.ADDITIVE, mask, 0f);
        PoseBuffer pose = new PoseBuffer(skeleton, 2);
        float[] plain = new float[skeleton.boneCount() * F];
        float[] layered = new float[skeleton.boneCount() * F];
        boolean[] changed = new boolean[skeleton.boneCount()];
        for (int i = 1; i <= 100; i++) {
            float t = i * 0.0173f;
            run.sample(t, pose, 0);
            run.sample(t, pose, 1);
            stack.setTime(layer, t);
            stack.apply(pose, 1);
            pose.readPose(0, plain, 0);
            pose.readPose(1, layered, 0);
            for (int b = 0; b < skeleton.boneCount(); b++) {
                for (int ch = 0; ch < F; ch++) {
                    if (mask[b] == 0f) {
                        assertEquals(Float.floatToIntBits(plain[b * F + ch]), Float.floatToIntBits(layered[b * F + ch]),
                                skeleton.boneName(b) + " Kanal " + ch);
                    } else if (Math.abs(plain[b * F + ch] - layered[b * F + ch]) > 1e-3f) {
                        changed[b] = true;
                    }
                }
            }
        }
        for (int b = 0; b < skeleton.boneCount(); b++) {
            assertEquals(mask[b] > 0f, changed[b], skeleton.boneName(b));
        }
    }

    @Test
    void additiveDeltaIsRelativeToReferencePose() {
        AnimLayerStack stack = new AnimLayerStack(skeleton);
        float[] all = new float[skeleton.boneCount()];
        java.util.Arrays.fill(all, 1f);
        int layer = stack.addLayer(breathe, AnimLayerStack.Mode.ADDITIVE, all, 0.5f);
        PoseBuffer pose = new PoseBuffer(skeleton, 2);
        breathe.sample(0.5f, pose, 0);
        breathe.sample(1.2f, pose, 1);
        stack.setTime(layer, 1.2f);
        stack.apply(pose, 0);
        float[] actual = new float[skeleton.boneCount() * F];
        float[] expected = new float[skeleton.boneCount() * F];
        pose.readPose(0, actual, 0);
        pose.readPose(1, expected, 0);
        assertArrayEquals(expected, actual, 1e-5f, "Referenz + (Clip - Referenz) = Clip");
    }

    @Test
    void overrideLayerReplacesMaskedBonesByWeight() {
        AnimLayerStack stack = new AnimLayerStack(skeleton);
        int layer = stack.addLayer(breathe, AnimLayerStack.Mode.OVERRIDE, AnimLayerStack.mask(skeleton, "head"), 0f);
        int head = skeleton.indexOf("head");
        PoseBuffer pose = new PoseBuffer(skeleton, 3);
        run.sample(0.7f, pose, 0);
        breathe.sample(0.7f, pose, 1);
        stack.setTime(layer, 0.7f);
        stack.apply(pose, 0);
        for (int ch = 0; ch < F; ch++) {
            assertEquals(pose.get(ch, 1, head), pose.get(ch, 0, head), 0f);
        }
        run.sample(0.7f, pose, 2);
        float before = pose.get(PoseBuffer.QX, 2, head);
        stack.setWeight(layer, 0f);
        stack.apply(pose, 2);
        assertTrue(before == pose.get(PoseBuffer.QX, 2, head));
    }
}

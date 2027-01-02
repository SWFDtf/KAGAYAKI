package de.swfdtf.tools;

import de.swfdtf.graphics.ClipAsset;
import de.swfdtf.graphics.PoseBuffer;
import de.swfdtf.graphics.SkeletonAsset;
import org.joml.Quaternionf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4973}: Gebackener Clip stimmt mit Live-Auswertung auf unter 0,1° überein.
 */
class ConstraintBakerTest {

    private static SkeletonAsset armRig() {
        String[] names = {"shoulder", "elbow"};
        int[] parents = {-1, 0};
        float[] bind = new float[2 * PoseBuffer.FLOATS_PER_BONE];
        for (int i = 0; i < 2; i++) {
            int o = i * PoseBuffer.FLOATS_PER_BONE;
            bind[o + PoseBuffer.QW] = 1f;
            bind[o + PoseBuffer.SX] = 1f;
            bind[o + PoseBuffer.SY] = 1f;
            bind[o + PoseBuffer.SZ] = 1f;
        }
        return new SkeletonAsset("arm", names, parents, bind, null);
    }

    @Test
    void bakedClipMatchesLiveConstraintEvaluationWithinPointOneDegrees() {
        SkeletonAsset skeleton = armRig();
        ConstraintBaker.PoseEvaluator live = (time, out, poseIdx) -> {
            Quaternionf q0 = new Quaternionf().rotateX((float) Math.sin(time * 3.0) * 0.8f).normalize();
            Quaternionf q1 = new Quaternionf().rotateY((float) Math.cos(time * 2.0) * 0.5f).normalize();
            out.set(PoseBuffer.QX, poseIdx, 0, q0.x);
            out.set(PoseBuffer.QY, poseIdx, 0, q0.y);
            out.set(PoseBuffer.QZ, poseIdx, 0, q0.z);
            out.set(PoseBuffer.QW, poseIdx, 0, q0.w);
            out.set(PoseBuffer.QX, poseIdx, 1, q1.x);
            out.set(PoseBuffer.QY, poseIdx, 1, q1.y);
            out.set(PoseBuffer.QZ, poseIdx, 1, q1.z);
            out.set(PoseBuffer.QW, poseIdx, 1, q1.w);
        };

        ConstraintBaker baker = new ConstraintBaker();
        ClipAsset baked = baker.bake("baked_arm", skeleton, live, 1.0f, 30f);
        assertEquals(31, baked.frameCount());

        float maxErrDeg = ConstraintBaker.maxRotationErrorDegrees(live, baked, skeleton);
        assertTrue(maxErrDeg < 0.1f, "Rotationsfehler zu groß: " + maxErrDeg + "°");
    }
}

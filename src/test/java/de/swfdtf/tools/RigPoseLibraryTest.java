package de.swfdtf.tools;

import de.swfdtf.graphics.PoseBuffer;
import de.swfdtf.graphics.SkeletonAsset;
import org.joml.Quaternionf;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Akzeptanztest für {@code #4935}: Gespiegelte Handpose wird korrekt auf die Gegenseite übertragen.
 */
class RigPoseLibraryTest {

    private static SkeletonAsset handSkeleton() {
        String[] names = {"root", "handL", "thumbL", "handR", "thumbR"};
        int[] parents = {-1, 0, 1, 0, 3};
        float[] bind = new float[names.length * PoseBuffer.FLOATS_PER_BONE];
        for (int i = 0; i < names.length; i++) {
            int o = i * PoseBuffer.FLOATS_PER_BONE;
            bind[o + PoseBuffer.QW] = 1f;
            bind[o + PoseBuffer.SX] = 1f;
            bind[o + PoseBuffer.SY] = 1f;
            bind[o + PoseBuffer.SZ] = 1f;
        }
        return new SkeletonAsset("hands", names, parents, bind, null);
    }

    @Test
    void mirroredHandPoseTransfersAccuratelyToOppositeSide() {
        SkeletonAsset skeleton = handSkeleton();
        PoseBuffer source = new PoseBuffer(skeleton, 1);
        int handL = skeleton.indexOf("handL");
        int thumbL = skeleton.indexOf("thumbL");
        int handR = skeleton.indexOf("handR");
        int thumbR = skeleton.indexOf("thumbR");

        Quaternionf qHand = new Quaternionf().rotateXYZ(0.3f, 0.5f, -0.2f).normalize();
        source.set(PoseBuffer.TX, 0, handL, 0.08f);
        source.set(PoseBuffer.TY, 0, handL, 0.02f);
        source.set(PoseBuffer.TZ, 0, handL, -0.04f);
        source.set(PoseBuffer.QX, 0, handL, qHand.x);
        source.set(PoseBuffer.QY, 0, handL, qHand.y);
        source.set(PoseBuffer.QZ, 0, handL, qHand.z);
        source.set(PoseBuffer.QW, 0, handL, qHand.w);

        Quaternionf qThumb = new Quaternionf().rotateXYZ(0.7f, -0.1f, 0.25f).normalize();
        source.set(PoseBuffer.QX, 0, thumbL, qThumb.x);
        source.set(PoseBuffer.QY, 0, thumbL, qThumb.y);
        source.set(PoseBuffer.QZ, 0, thumbL, qThumb.z);
        source.set(PoseBuffer.QW, 0, thumbL, qThumb.w);

        RigPoseLibrary library = new RigPoseLibrary();
        library.capture("left_grip", skeleton, source, 0, List.of("handL", "thumbL"));

        // Auf neutrale Pose gespiegelt anwenden
        PoseBuffer target = new PoseBuffer(skeleton, 1);
        int applied = library.apply("left_grip", skeleton, target, 0, 1.0f, true);
        assertEquals(2, applied);

        // Linke Hand bleibt neutral
        assertEquals(0f, target.get(PoseBuffer.TX, 0, handL), 1e-6f);
        assertEquals(1f, target.get(PoseBuffer.QW, 0, handL), 1e-6f);

        // Rechte Hand erhält exakt gespiegelte Translation und Quaternion (YZ-Ebene)
        assertEquals(-0.08f, target.get(PoseBuffer.TX, 0, handR), 1e-5f);
        assertEquals(0.02f, target.get(PoseBuffer.TY, 0, handR), 1e-5f);
        assertEquals(-0.04f, target.get(PoseBuffer.TZ, 0, handR), 1e-5f);
        assertEquals(qHand.x, target.get(PoseBuffer.QX, 0, handR), 1e-5f);
        assertEquals(-qHand.y, target.get(PoseBuffer.QY, 0, handR), 1e-5f);
        assertEquals(-qHand.z, target.get(PoseBuffer.QZ, 0, handR), 1e-5f);
        assertEquals(qHand.w, target.get(PoseBuffer.QW, 0, handR), 1e-5f);

        assertEquals(qThumb.x, target.get(PoseBuffer.QX, 0, thumbR), 1e-5f);
        assertEquals(-qThumb.y, target.get(PoseBuffer.QY, 0, thumbR), 1e-5f);
        assertEquals(-qThumb.z, target.get(PoseBuffer.QZ, 0, thumbR), 1e-5f);
        assertEquals(qThumb.w, target.get(PoseBuffer.QW, 0, thumbR), 1e-5f);
    }
}

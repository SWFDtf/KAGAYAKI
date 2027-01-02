package de.swfdtf.tools;

import de.swfdtf.graphics.ClipAsset;
import de.swfdtf.graphics.PoseBuffer;
import de.swfdtf.graphics.SkeletonAsset;
import org.joml.Quaternionf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Akzeptanztest für {@code #4972}: Gespiegelter Clip zweimal gespiegelt ergibt den Originalclip bitidentisch.
 */
class ClipMirrorToolTest {

    private static SkeletonAsset symmetricSkeleton() {
        String[] names = {"hips", "armL", "handL", "armR", "handR"};
        int[] parents = {-1, 0, 1, 0, 3};
        float[] bind = new float[names.length * PoseBuffer.FLOATS_PER_BONE];
        for (int i = 0; i < names.length; i++) {
            int o = i * PoseBuffer.FLOATS_PER_BONE;
            bind[o + PoseBuffer.QW] = 1f;
            bind[o + PoseBuffer.SX] = 1f;
            bind[o + PoseBuffer.SY] = 1f;
            bind[o + PoseBuffer.SZ] = 1f;
        }
        return new SkeletonAsset("sym", names, parents, bind, null);
    }

    @Test
    void doubleMirrorRestoresOriginalClipBitwise() {
        SkeletonAsset skeleton = symmetricSkeleton();
        int bones = skeleton.boneCount();
        int frames = 10;
        float[] samples = new float[frames * bones * PoseBuffer.FLOATS_PER_BONE];
        Quaternionf q = new Quaternionf();
        for (int f = 0; f < frames; f++) {
            for (int b = 0; b < bones; b++) {
                int o = (f * bones + b) * PoseBuffer.FLOATS_PER_BONE;
                samples[o + PoseBuffer.TX] = (b + 1) * 0.1f + f * 0.01f;
                samples[o + PoseBuffer.TY] = 0.2f * f;
                samples[o + PoseBuffer.TZ] = -0.05f * b;
                q.identity().rotateXYZ(0.2f * f, 0.15f * b, -0.1f * (f + b)).normalize();
                samples[o + PoseBuffer.QX] = q.x;
                samples[o + PoseBuffer.QY] = q.y;
                samples[o + PoseBuffer.QZ] = q.z;
                samples[o + PoseBuffer.QW] = q.w;
                samples[o + PoseBuffer.SX] = 1f;
                samples[o + PoseBuffer.SY] = 1f;
                samples[o + PoseBuffer.SZ] = 1f;
            }
        }
        ClipAsset original = new ClipAsset("orig", bones, frames, 30f, samples);
        ClipMirrorTool tool = new ClipMirrorTool();

        ClipAsset once = tool.mirror(original, skeleton, "once");
        // Einzelne Spiegelung überträgt armL -> armR mit negiertem tx, qy, qz
        assertEquals(-original.value(3, 1, PoseBuffer.TX), once.value(3, 3, PoseBuffer.TX), 0f);
        assertEquals(-original.value(3, 1, PoseBuffer.QY), once.value(3, 3, PoseBuffer.QY), 0f);

        ClipAsset twice = tool.mirror(once, skeleton, "twice");
        for (int f = 0; f < frames; f++) {
            for (int b = 0; b < bones; b++) {
                for (int c = 0; c < PoseBuffer.FLOATS_PER_BONE; c++) {
                    assertEquals(
                            Float.floatToRawIntBits(original.value(f, b, c)),
                            Float.floatToRawIntBits(twice.value(f, b, c)));
                }
            }
        }
    }
}

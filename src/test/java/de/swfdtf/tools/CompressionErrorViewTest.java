package de.swfdtf.tools;

import de.swfdtf.graphics.ClipAsset;
import de.swfdtf.graphics.PoseBuffer;
import de.swfdtf.graphics.SkeletonAsset;
import org.joml.Quaternionf;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4887}: Erhöhung des Schwellwerts aktualisiert Fehlerkarte und Größe in unter 1 s.
 */
class CompressionErrorViewTest {

    private static SkeletonAsset chainSkeleton() {
        String[] names = {"root", "spine", "arm", "hand"};
        int[] parents = {-1, 0, 1, 2};
        float[] bind = new float[names.length * PoseBuffer.FLOATS_PER_BONE];
        for (int i = 0; i < names.length; i++) {
            int o = i * PoseBuffer.FLOATS_PER_BONE;
            bind[o + PoseBuffer.QW] = 1f;
            bind[o + PoseBuffer.SX] = 1f;
            bind[o + PoseBuffer.SY] = 1f;
            bind[o + PoseBuffer.SZ] = 1f;
        }
        bind[PoseBuffer.FLOATS_PER_BONE + PoseBuffer.TY] = 0.5f;
        bind[2 * PoseBuffer.FLOATS_PER_BONE + PoseBuffer.TY] = 0.4f;
        bind[3 * PoseBuffer.FLOATS_PER_BONE + PoseBuffer.TY] = 0.3f;
        return new SkeletonAsset("chain", names, parents, bind, null);
    }

    private static ClipAsset motionClip(SkeletonAsset skeleton, int frames, float rate) {
        int bones = skeleton.boneCount();
        float[] samples = new float[frames * bones * PoseBuffer.FLOATS_PER_BONE];
        Quaternionf q = new Quaternionf();
        for (int f = 0; f < frames; f++) {
            float t = f / rate;
            for (int b = 0; b < bones; b++) {
                int o = (f * bones + b) * PoseBuffer.FLOATS_PER_BONE;
                samples[o] = skeleton.bindValue(b, PoseBuffer.TX);
                samples[o + 1] = skeleton.bindValue(b, PoseBuffer.TY);
                samples[o + 2] = skeleton.bindValue(b, PoseBuffer.TZ);
                float angle = (float) (0.35 * Math.sin(t * 2.5 + b * 0.7));
                q.identity().rotateXYZ(angle, angle * 0.5f, 0f).normalize();
                samples[o + 3] = q.x;
                samples[o + 4] = q.y;
                samples[o + 5] = q.z;
                samples[o + 6] = q.w;
                samples[o + 7] = 1f;
                samples[o + 8] = 1f;
                samples[o + 9] = 1f;
            }
        }
        return new ClipAsset("wave", bones, frames, rate, samples);
    }

    @Test
    void raisingThresholdUpdatesErrorMapAndSizeUnderOneSecond() {
        SkeletonAsset skeleton = chainSkeleton();
        ClipAsset clip = motionClip(skeleton, 60, 30f);

        CompressionErrorView view = new CompressionErrorView(skeleton, clip, 0.0005f, 16, 0.1f);
        CompressionErrorView.Report tight = view.currentReport();
        assertEquals(skeleton.boneCount(), tight.perBoneError().length);
        assertEquals(skeleton.boneCount(), tight.perBoneColorArgb().length);
        assertEquals(clip.rawByteSize(), tight.rawBytes());
        assertTrue(tight.compressedBytes() > 0L);

        long startNanos = System.nanoTime();
        CompressionErrorView.Report loose = view.setThreshold(0.02f);
        long elapsedNanos = System.nanoTime() - startNanos;

        assertTrue(elapsedNanos < 1_000_000_000L, "Aktualisierung dauerte " + elapsedNanos / 1e6 + " ms");
        assertEquals(0.02f, loose.threshold(), 1e-6f);
        assertTrue(loose.compressedBytes() < tight.compressedBytes(),
                "Höhere Schwelle soll stärker komprimieren: " + loose.compressedBytes()
                        + " vs. " + tight.compressedBytes());
        assertTrue(loose.compressionRatio() > tight.compressionRatio());
        assertTrue(loose.maxBoneError() >= tight.maxBoneError());

        // Farbcodierung: Grün -> Gelb -> Rot
        assertEquals(0xFF00FF00, CompressionErrorView.errorColorArgb(0f, 0.01f));
        assertEquals(0xFFFFFF00, CompressionErrorView.errorColorArgb(0.005f, 0.01f));
        assertEquals(0xFFFF0000, CompressionErrorView.errorColorArgb(0.02f, 0.01f));
    }
}

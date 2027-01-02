package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4928}: 10-Minuten-Cutscene benötigt maximal 8 MiB Animationsspeicher.
 */
class ClipStreamerTest {

    private static SkeletonAsset gameSkeleton(int bones) {
        String[] names = new String[bones];
        int[] parents = new int[bones];
        float[] bind = new float[bones * PoseBuffer.FLOATS_PER_BONE];
        for (int i = 0; i < bones; i++) {
            names[i] = "b" + i;
            parents[i] = i - 1;
            int o = i * PoseBuffer.FLOATS_PER_BONE;
            bind[o + PoseBuffer.QW] = 1f;
            bind[o + PoseBuffer.SX] = 1f;
            bind[o + PoseBuffer.SY] = 1f;
            bind[o + PoseBuffer.SZ] = 1f;
        }
        return new SkeletonAsset("cutscene-rig", names, parents, bind, null);
    }

    private static void writeTenMinuteCutscene(Path file, int bones, int frames, float rate, int segFrames)
            throws IOException {
        BufferedOutputStream bos = new BufferedOutputStream(Files.newOutputStream(file), 65536);
        try (DataOutputStream out = new DataOutputStream(bos)) {
            out.writeInt(0x4B435453); // "KCTS"
            out.writeInt(1);
            out.writeInt(bones);
            out.writeInt(frames);
            out.writeFloat(rate);
            out.writeInt(segFrames);
            for (int f = 0; f < frames; f++) {
                float marker = f * 0.001f;
                for (int b = 0; b < bones; b++) {
                    out.writeFloat(b == 0 ? marker : 0f);
                    out.writeFloat(0f);
                    out.writeFloat(0f);
                    out.writeFloat(0f);
                    out.writeFloat(0f);
                    out.writeFloat(0f);
                    out.writeFloat(1f);
                    out.writeFloat(1f);
                    out.writeFloat(1f);
                    out.writeFloat(1f);
                }
            }
        }
    }

    @Test
    void tenMinuteCutsceneStreamsUnderEightMiBMemoryBudget(@TempDir Path tempDir) throws IOException {
        int bones = 24;
        float rate = 30f;
        int frames = 10 * 60 * 30; // 10 Minuten = 18.000 Frames (~17,3 MB roh)
        Path file = tempDir.resolve("cutscene.kcts");
        writeTenMinuteCutscene(file, bones, frames, rate, 300);

        long diskSize = Files.size(file);
        assertTrue(diskSize > 16L * 1024L * 1024L, "Cutscene-Datei sollte > 16 MiB sein: " + diskSize);

        SkeletonAsset skeleton = gameSkeleton(bones);
        PoseBuffer pose = new PoseBuffer(skeleton, 1);

        try (ClipStreamer streamer = new ClipStreamer(file, ClipStreamer.DEFAULT_MAX_CACHE_BYTES)) {
            assertEquals(frames, streamer.frameCount());
            assertEquals(600f - 1f / rate, streamer.duration(), 0.1f);

            long maxUsed = 0L;
            for (int f = 0; f < frames; f += 150) {
                float t = f / rate;
                streamer.prefetch(t + 10f);
                streamer.sample(t, pose, 0);
                maxUsed = Math.max(maxUsed, streamer.usedCacheBytes());
                assertTrue(streamer.usedCacheBytes() <= ClipStreamer.DEFAULT_MAX_CACHE_BYTES);
                assertEquals(f * 0.001f, pose.get(PoseBuffer.TX, 0, 0), 1e-3f);
            }
            assertTrue(maxUsed > 0L && maxUsed <= 8L * 1024L * 1024L);
            assertTrue(streamer.diskReads() > 1L);
        }
    }
}

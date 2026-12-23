package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link ReplayTrack} ({@code #1706}). */
class ReplayTrackTest {

    private static final int BLEND = 3;
    private static final int LIGHT = 8;
    private static final int FRAMES = 240;
    private static final int PIXELS = 32;

    @Test
    void repeatedPlaybackYieldsIdenticalFrameChecksums() {
        ReplayTrack track = recordedTrack(7L);

        long[] first = track.playChecksums();
        long[] second = track.playChecksums();

        assertEquals(FRAMES, first.length);
        assertArrayEquals(first, second);
    }

    @Test
    void checksumsSurviveSaveAndLoadBitExactly() {
        ReplayTrack track = recordedTrack(11L);
        track.record(new float[16], new float[BLEND], new float[LIGHT]);
        ReplayTrack restored = ReplayTrack.fromBytes(track.toBytes());

        assertEquals(track.frameCount(), restored.frameCount());
        assertArrayEquals(track.playChecksums(), restored.playChecksums());
    }

    @Test
    void rawNanBitsArePreservedAcrossSaveAndLoad() {
        ReplayTrack track = new ReplayTrack(1, 0);
        float nan = Float.intBitsToFloat(0x7fc00123);
        track.record(identityPose(), new float[] {nan}, new float[0]);

        ReplayTrack restored = ReplayTrack.fromBytes(track.toBytes());

        assertEquals(0x7fc00123, Float.floatToRawIntBits(restored.frame(0).blend()[0]));
        assertEquals(track.checksum(0), restored.checksum(0));
    }

    @Test
    void pixelChecksumsArePlaybackStableAndVaryWithFrames() {
        ReplayTrack track = recordedTrack(23L);
        Set<Long> distinct = new HashSet<>();
        for (int i = 0; i < 16; i++) {
            long pixels = track.pixelChecksum(i, PIXELS, PIXELS);
            assertEquals(pixels, track.pixelChecksum(i, PIXELS, PIXELS));
            distinct.add(pixels);
        }

        assertTrue(distinct.size() > 1, "Pixel-Checksummen dürfen sich zwischen Frames unterscheiden");
        ReplayTrack restored = ReplayTrack.fromBytes(track.toBytes());
        assertEquals(track.pixelChecksum(5, PIXELS, PIXELS), restored.pixelChecksum(5, PIXELS, PIXELS));
    }

    @Test
    void frameAccessorsReturnCopies() {
        ReplayTrack track = new ReplayTrack(BLEND, LIGHT);
        float[] pose = identityPose();
        track.record(pose, new float[] {0.25f, 0.5f, 0.75f}, new float[LIGHT]);
        pose[0] = 99f;

        ReplayTrack.Frame frame = track.frame(0);
        frame.pose()[0] = 42f;

        assertEquals(1f, track.frame(0).pose()[0]);
        assertEquals(0.5f, track.frame(0).blend()[1]);
    }

    @Test
    void layoutMismatchAndIndexErrorsAreRejected() {
        ReplayTrack track = new ReplayTrack(BLEND, LIGHT);
        assertThrows(IllegalArgumentException.class,
                () -> track.record(new float[15], new float[BLEND], new float[LIGHT]));
        assertThrows(IllegalArgumentException.class,
                () -> track.record(identityPose(), new float[BLEND + 1], new float[LIGHT]));
        assertThrows(IndexOutOfBoundsException.class, () -> track.frame(0));
        assertThrows(IndexOutOfBoundsException.class, () -> track.checksum(-1));
    }

    @Test
    void corruptBytesAreRejected() {
        byte[] bytes = recordedTrack(31L).toBytes();
        byte[] truncated = Arrays.copyOf(bytes, bytes.length / 2);

        assertThrows(SaveCorruptionException.class, () -> ReplayTrack.fromBytes(new byte[] {1, 2, 3}));
        assertThrows(SaveCorruptionException.class, () -> ReplayTrack.fromBytes(truncated));
    }

    private static ReplayTrack recordedTrack(long seed) {
        Random random = new Random(seed);
        ReplayTrack track = new ReplayTrack(BLEND, LIGHT);
        for (int i = 0; i < FRAMES; i++) {
            float[] pose = identityPose();
            pose[0] = 0.2f + random.nextFloat();
            pose[5] = 0.2f + random.nextFloat();
            pose[12] = random.nextFloat() - 0.5f;
            pose[13] = random.nextFloat() - 0.5f;
            float[] blend = new float[BLEND];
            for (int b = 0; b < BLEND; b++) {
                blend[b] = random.nextFloat();
            }
            float[] lights = new float[LIGHT];
            for (int l = 0; l < LIGHT; l++) {
                lights[l] = random.nextFloat() * 4f;
            }
            track.record(pose, blend, lights);
        }
        return track;
    }

    private static float[] identityPose() {
        return new float[] {
            1f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f,
            0f, 0f, 1f, 0f,
            0f, 0f, 0f, 1f};
    }
}

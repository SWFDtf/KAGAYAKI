package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #2244}: Run-Length-kodierter {@link ReplayRecorder} für {@code InputFramePacket}s.
 */
class ReplayRecorderTest {

    private static final int TICK_RATE = 60;
    private static final int FRAMES_PER_HOUR = 60 * 60 * TICK_RATE;
    private static final long KEY_SPACE = 1L;
    private static final long KEY_CTRL = 1L << 5;
    private static final long KEY_PAGE_UP = 1L << 9;
    private static final int PAD_A = 1;

    /**
     * Synthetisches, deterministisches Profil „typisches Visual-Novel-Gameplay“ (60 min, 60 Hz):
     * Weiterklicken alle 2–8 s (Leertaste oder Maus), Mausbewegungs-Bursts von 0,5–2 s etwa alle 20–40 s,
     * Choice-Menüs alle 3–5 min (Mausfahrt + Klick + Choice-Event), gelegentliches Skip-Halten (Ctrl 2–5 s) und
     * Rollback, sowie ein 10-minütiger Gamepad-Abschnitt (A-Taste, analoge Stick-Bewegungen mit Deadzone).
     */
    private static List<ReplayRecorder.InputFramePacket> typicalVisualNovelHour(long seed) {
        SplittableRandom rnd = new SplittableRandom(seed);
        List<ReplayRecorder.InputFramePacket> frames = new ArrayList<>(FRAMES_PER_HOUR);
        int mx = 960;
        int my = 540;
        int nextAdvance = 120;
        int nextMouseBurst = 600;
        int nextChoice = 60 * 60 * 3;
        int nextSkip = 60 * 60 * 7;
        int padStart = 60 * 60 * 30;
        int padEnd = 60 * 60 * 40;
        int pressUntil = -1;
        boolean pressWithMouse = false;
        int burstUntil = -1;
        int burstDx = 0;
        int burstDy = 0;
        int skipUntil = -1;
        short[] axes = new short[ReplayRecorder.AXES];
        int stickUntil = -1;
        for (int f = 0; f < FRAMES_PER_HOUR; f++) {
            boolean pad = f >= padStart && f < padEnd;
            long keys = 0;
            int mouseButtons = 0;
            int padButtons = 0;
            int choice = -1;
            if (f == nextAdvance) {
                pressUntil = f + 4 + rnd.nextInt(5);
                pressWithMouse = rnd.nextInt(10) < 4;
                nextAdvance = f + 120 + rnd.nextInt(360);
                if (rnd.nextInt(40) == 0) {
                    keys |= KEY_PAGE_UP;
                }
            }
            if (f < pressUntil) {
                if (pad) {
                    padButtons |= PAD_A;
                } else if (pressWithMouse) {
                    mouseButtons |= 1;
                } else {
                    keys |= KEY_SPACE;
                }
            }
            if (!pad && f == nextMouseBurst) {
                burstUntil = f + 30 + rnd.nextInt(90);
                burstDx = rnd.nextInt(-12, 13);
                burstDy = rnd.nextInt(-8, 9);
                nextMouseBurst = f + 1200 + rnd.nextInt(1200);
            }
            if (f < burstUntil) {
                mx = Math.max(0, Math.min(1919, mx + burstDx + rnd.nextInt(-2, 3)));
                my = Math.max(0, Math.min(1079, my + burstDy + rnd.nextInt(-2, 3)));
            }
            if (f == nextChoice) {
                int target = rnd.nextInt(3);
                choice = target;
                mx = 960;
                my = 400 + target * 120;
                nextChoice = f + 60 * 60 * 3 + rnd.nextInt(60 * 60 * 2);
                burstUntil = f + 45;
                burstDx = rnd.nextInt(-6, 7);
                burstDy = rnd.nextInt(-6, 7);
            }
            if (f == nextSkip) {
                skipUntil = f + 120 + rnd.nextInt(180);
                nextSkip = f + 60 * 60 * 6 + rnd.nextInt(60 * 60 * 4);
            }
            if (f < skipUntil) {
                keys |= KEY_CTRL;
            }
            if (pad) {
                if (f >= stickUntil && rnd.nextInt(600) == 0) {
                    stickUntil = f + 20 + rnd.nextInt(40);
                }
                if (f < stickUntil) {
                    float x = (float) Math.sin(f * 0.15) * 0.9f;
                    float y = (float) Math.cos(f * 0.11) * 0.9f;
                    axes[0] = deadzone(x);
                    axes[1] = deadzone(y);
                } else {
                    axes[0] = 0;
                    axes[1] = 0;
                }
            }
            frames.add(new ReplayRecorder.InputFramePacket(keys, mx, my, mouseButtons, padButtons, axes, choice));
        }
        return frames;
    }

    private static short deadzone(float v) {
        return Math.abs(v) < 0.15f ? 0 : InputFrameSnapshot.quantize(v);
    }

    @Test
    void sixtyMinutesOfTypicalVisualNovelGameplayProduceVreplayUnder250KiB(@TempDir Path dir) throws Exception {
        List<ReplayRecorder.InputFramePacket> hour = typicalVisualNovelHour(2244L);
        assertEquals(216_000, hour.size());
        ReplayRecorder recorder = new ReplayRecorder(TICK_RATE, 4096);
        hour.forEach(recorder::record);
        Path file = dir.resolve("session.vreplay");
        try (OutputStream out = Files.newOutputStream(file)) {
            recorder.writeVreplay(out);
        }
        long bytes = Files.size(file);
        System.out.printf("#2244: 60 min VN-Replay = %d Bytes (%.1f KiB), %d Choices%n", bytes, bytes / 1024.0,
                hour.stream().filter(p -> p.choice() >= 0).count());
        assertTrue(bytes < 250 * 1024, "vreplay zu groß: " + bytes + " Bytes");

        byte[] raw = Files.readAllBytes(file);
        assertArrayEquals(ReplayRecorder.MAGIC, Arrays.copyOf(raw, 4), "unverschlüsselter Klartext-Header");
        List<ReplayRecorder.InputFramePacket> decoded;
        try (InputStream in = Files.newInputStream(file)) {
            decoded = ReplayRecorder.readVreplay(in);
        }
        assertEquals(hour, decoded, "verlustfreie Rekonstruktion aller Frames");
    }

    @Test
    void ringBufferDrainsInChunksAndRunsCollapseIdleFrames() throws Exception {
        ReplayRecorder recorder = new ReplayRecorder(60, 16);
        ByteArrayOutputStream drained = new ByteArrayOutputStream();
        for (int i = 0; i < 10_000; i++) {
            recorder.record(ReplayRecorder.InputFramePacket.IDLE);
        }
        assertEquals(0, recorder.bufferedBytes(), "Leerlauf-Frames liegen nur als offener Lauf vor");
        recorder.drainTo(drained);
        assertEquals(3, drained.size(), "Tag + 2-Byte-Varint für 10 000 Leerlauf-Frames");
        short[] axes = new short[ReplayRecorder.AXES];
        for (int i = 0; i < 100; i++) {
            axes[2] = (short) (i * 300);
            recorder.record(new ReplayRecorder.InputFramePacket(i, i, -i, i & 3, i, axes, i % 7 == 0 ? i % 3 : -1));
            if (i % 13 == 0) {
                recorder.drainTo(drained);
            }
        }
        recorder.drainTo(drained);
        assertTrue(drained.size() > 3);
        assertEquals(10_100, recorder.frameCount());

        ReplayRecorder whole = new ReplayRecorder(60, 16);
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        whole.record(new ReplayRecorder.InputFramePacket(-1L, 5, 5, 0, -1, axes, 2));
        whole.writeVreplay(file);
        List<ReplayRecorder.InputFramePacket> back =
                ReplayRecorder.readVreplay(new ByteArrayInputStream(file.toByteArray()));
        assertEquals(1, back.size());
        assertEquals(-1L, back.get(0).keys());
        assertEquals(-1, back.get(0).padButtons());
        assertEquals(2, back.get(0).choice());
    }
}

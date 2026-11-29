package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests für den bit-gepackten Input-Ringpuffer ({@code #2423}). */
class InputSnapshotRingBufferTest {

    private static final int TICKS = 1_000;
    private static final int AXES = 4;
    private static final int ENTITIES = 16;

    /** Deterministische Spielsimulation, die ausschließlich quantisierte Snapshot-Werte liest. */
    private static final class Simulation {
        private final long[] state = new long[ENTITIES * 4];

        Simulation copy() {
            Simulation c = new Simulation();
            System.arraycopy(state, 0, c.state, 0, state.length);
            return c;
        }

        void step(InputFrameSnapshot in) {
            for (int e = 0; e < ENTITIES; e++) {
                int b = e * 4;
                long ax = in.rawAxis(e % AXES);
                long ay = in.rawAxis((e + 1) % AXES);
                state[b + 2] = (state[b + 2] * 7 / 8) + (ax >> 4);
                state[b + 3] = (state[b + 3] * 7 / 8) + (ay >> 4) - 3;
                if (in.isDown(e) && state[b + 1] <= 0) {
                    state[b + 3] += 900;
                }
                if (in.isDown(e + 16)) {
                    state[b + 2] = -state[b + 2];
                }
                state[b] += state[b + 2];
                state[b + 1] = Math.max(0L, state[b + 1] + state[b + 3]);
                state[b] ^= Long.rotateLeft(state[(b + 5) % state.length], e + 1) & 0xFFL;
            }
        }

        long hash() {
            ByteBuffer buf = ByteBuffer.allocate(state.length * 8);
            for (long v : state) {
                buf.putLong(v);
            }
            return Xxh3.hash64(buf.array());
        }
    }

    private static long splitMix(long[] seed) {
        long z = (seed[0] += 0x9E3779B97F4A7C15L);
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    private static float[] randomAxes(long[] seed) {
        float[] a = new float[AXES];
        for (int i = 0; i < AXES; i++) {
            a[i] = (float) ((splitMix(seed) >>> 11) * 0x1.0p-53 * 2.2 - 1.1);
        }
        return a;
    }

    @Test
    void thousandTickRunReplaysFromDeserializedSnapshotsWithZeroBitDeviation() {
        InputSnapshotRingBuffer ring = new InputSnapshotRingBuffer(AXES);
        assertEquals(64, ring.capacity());
        Simulation live = new Simulation();
        long[] liveHashes = new long[TICKS];
        List<byte[]> wire = new ArrayList<>();
        List<Simulation> checkpoints = new ArrayList<>();
        long[] seed = {0xC0FFEEL};
        byte[] ringAt700 = null;

        for (int t = 0; t < TICKS; t++) {
            checkpoints.add(live.copy());
            ring.record(t, splitMix(seed), randomAxes(seed));
            InputFrameSnapshot snap = ring.snapshot(t);
            assertTrue(snap.isValid());
            wire.add(snap.toBytes());
            live.step(snap);
            liveHashes[t] = live.hash();
            if (t == 700) {
                ringAt700 = ring.toBytes();
            }
        }

        Simulation replay = new Simulation();
        long[] replayHashes = new long[TICKS];
        for (int t = 0; t < TICKS; t++) {
            InputFrameSnapshot snap = InputFrameSnapshot.fromBytes(wire.get(t));
            assertEquals(t, snap.tick());
            replay.step(snap);
            replayHashes[t] = replay.hash();
        }
        int bitDeviation = 0;
        for (int t = 0; t < TICKS; t++) {
            bitDeviation += Long.bitCount(liveHashes[t] ^ replayHashes[t]);
        }
        assertEquals(0, bitDeviation, "Spielzustands-Hashes müssen bitidentisch sein");

        // Rollback: Ringpuffer (64 Ticks) über die Leitung, Zustand vor dem ältesten Tick, neu simulieren.
        InputSnapshotRingBuffer restored = InputSnapshotRingBuffer.fromBytes(ringAt700);
        assertEquals(64, restored.size());
        assertEquals(637, restored.oldestTick());
        assertEquals(700, restored.newestTick());
        Simulation rollback = checkpoints.get((int) restored.oldestTick()).copy();
        for (long t = restored.oldestTick(); t <= restored.newestTick(); t++) {
            rollback.step(restored.snapshot(t));
            assertEquals(liveHashes[(int) t], rollback.hash(), "Rollback-Abweichung in Tick " + t);
        }
        assertFalse(restored.contains(636));
    }

    @Test
    void crcDetectsEveryFlippedBitAndQuantizationIsSixteenBit() {
        InputSnapshotRingBuffer ring = new InputSnapshotRingBuffer(AXES);
        ring.record(5, 0x8000_0000_0000_0001L, new float[]{1.0f, -1.0f, 0.5f, Float.NaN});
        InputFrameSnapshot snap = ring.snapshot(5);
        assertArrayEquals(new short[]{32767, -32767, 16384, 0}, snap.axes());
        assertTrue(snap.isDown(0));
        assertTrue(snap.isDown(63));
        assertEquals(0.5f, snap.axis(2), 1.0f / 32767.0f);
        byte[] bytes = snap.toBytes();
        assertEquals(InputFrameSnapshot.encodedSize(AXES), bytes.length);
        assertEquals(snap, InputFrameSnapshot.fromBytes(bytes));
        for (int bit = 0; bit < bytes.length * 8; bit++) {
            byte[] broken = bytes.clone();
            broken[bit / 8] ^= (byte) (1 << (bit % 8));
            assertThrows(IllegalArgumentException.class, () -> InputFrameSnapshot.fromBytes(broken),
                    "Bit " + bit + " nicht erkannt");
        }
        assertThrows(IllegalArgumentException.class, () -> ring.record(5, 0, new float[AXES]));
        assertThrows(IllegalArgumentException.class, () -> ring.snapshot(4));
    }

    @Test
    void ringKeepsSixtyFourTicksAndRecordingIsAllocationFree() {
        InputSnapshotRingBuffer ring = new InputSnapshotRingBuffer(AXES);
        float[] axes = {0.1f, 0.2f, -0.3f, 0.4f};
        for (int t = 0; t < 200; t++) {
            ring.record(t, t, axes);
        }
        assertEquals(64, ring.size());
        assertEquals(136, ring.oldestTick());
        assertEquals(199L, ring.mask(199));
        assertEquals(InputFrameSnapshot.quantize(-0.3f), ring.rawAxis(150, 2));

        com.sun.management.ThreadMXBean mx = (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long tid = Thread.currentThread().threadId();
        long before = mx.getThreadAllocatedBytes(tid);
        for (int t = 200; t < 100_200; t++) {
            ring.record(t, t * 31L, axes);
        }
        long allocated = mx.getThreadAllocatedBytes(tid) - before;
        assertTrue(allocated < 4096, "record() muss allokationsfrei sein, alloziert: " + allocated);
    }
}

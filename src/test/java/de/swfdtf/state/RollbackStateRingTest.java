package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5024}: Speichern und Laden eines 64-KiB-Zustands dauern jeweils unter 50 µs
 * (Median über viele Wiederholungen nach Warmup, auch unter JaCoCo), Off-Heap-Pool, Copy-on-Write-Seiten und
 * allokationsfreies Speichern/Laden.
 */
class RollbackStateRingTest {

    private static final int STATE = 64 * 1024;

    @Test
    void saveAndLoadOf64KibStateTakeLessThan50MicrosecondsEach() {
        RollbackStateRing ring = new RollbackStateRing(16, STATE);
        ByteBuffer state = ByteBuffer.allocate(STATE);
        ByteBuffer target = ByteBuffer.allocate(STATE);
        SplittableRandom random = new SplittableRandom(5024);
        for (int i = 0; i < STATE; i++) {
            state.put(i, (byte) random.nextInt());
        }
        int rounds = 4000;
        long[] saveNanos = new long[rounds];
        long[] loadNanos = new long[rounds];
        for (int pass = 0; pass < 2; pass++) {
            for (int i = 0; i < rounds; i++) {
                for (int p = 0; p < STATE; p += 4096) {
                    state.putInt(p + (i % 1000) * 4, i);
                }
                long t0 = System.nanoTime();
                ring.save(pass * rounds + i, state);
                long t1 = System.nanoTime();
                target.clear();
                ring.load(pass * rounds + i - (i % 8), target);
                long t2 = System.nanoTime();
                saveNanos[i] = t1 - t0;
                loadNanos[i] = t2 - t1;
            }
        }
        Arrays.sort(saveNanos);
        Arrays.sort(loadNanos);
        long saveMedian = saveNanos[rounds / 2];
        long loadMedian = loadNanos[rounds / 2];
        System.out.println("RollbackStateRing 64 KiB: save median " + saveMedian / 1000.0 + " µs, load median "
                + loadMedian / 1000.0 + " µs, Pool " + ring.poolBytes() + " B off-heap");
        assertTrue(saveMedian < 50_000, "save median " + saveMedian + " ns");
        assertTrue(loadMedian < 50_000, "load median " + loadMedian + " ns");
        assertEquals(16, ring.lastSaveCopiedPages(), "jede Seite wurde verändert");
    }

    @Test
    void roundTripIsExactAndUnchangedPagesAreSharedCopyOnWrite() {
        RollbackStateRing ring = new RollbackStateRing(8, STATE);
        byte[] base = new byte[STATE];
        new SplittableRandom(1).nextBytes(base);
        ring.save(10, ByteBuffer.wrap(base));
        assertEquals(16, ring.lastSaveCopiedPages());
        byte[] changed = base.clone();
        changed[5000] ^= 0x55;
        ring.save(11, ByteBuffer.wrap(changed));
        assertEquals(1, ring.lastSaveCopiedPages(), "nur die geänderte Seite wird kopiert");
        assertEquals(15, ring.pagesShared());
        assertEquals(8 * 16 - 17, ring.freePages());

        ByteBuffer out = ByteBuffer.allocate(STATE);
        assertEquals(STATE, ring.load(10, out));
        assertArrayEquals(base, out.array());
        out.clear();
        assertEquals(STATE, ring.load(11, out));
        assertArrayEquals(changed, out.array());
        assertEquals(-1, ring.load(9, out.clear()));

        ByteBuffer direct = ByteBuffer.allocateDirect(STATE + 8);
        direct.position(8);
        ring.load(10, direct);
        assertEquals(STATE + 8, direct.position());
        assertEquals(base[STATE - 1], direct.get(STATE + 7));
    }

    @Test
    void resaveDiscardsFutureTicksAndEvictsOldest() {
        RollbackStateRing ring = new RollbackStateRing(4, 100, 16);
        for (int t = 0; t < 6; t++) {
            ring.save(t, ByteBuffer.wrap(filled(100, t)));
        }
        assertEquals(4, ring.size());
        assertEquals(2, ring.oldestTick());
        assertEquals(5, ring.newestTick());
        assertFalse(ring.contains(1));
        ring.save(3, ByteBuffer.wrap(filled(60, 33)));
        assertEquals(2, ring.size());
        assertEquals(3, ring.newestTick());
        assertEquals(60, ring.length(3));
        ByteBuffer out = ByteBuffer.allocate(100);
        ring.load(3, out);
        assertEquals(33, out.get(59));
        ring.clear();
        assertEquals(0, ring.size());
        assertEquals(4 * 7, ring.freePages());
        assertThrows(IllegalArgumentException.class, () -> ring.save(1, ByteBuffer.allocate(101)));
        assertThrows(IllegalArgumentException.class, () -> new RollbackStateRing(0, 10));
    }

    @Test
    void saveAndLoadAreAllocationFree() {
        RollbackStateRing ring = new RollbackStateRing(16, STATE);
        ByteBuffer state = ByteBuffer.allocateDirect(STATE);
        ByteBuffer target = ByteBuffer.allocateDirect(STATE);
        for (int i = 0; i < 2000; i++) {
            state.putInt((i * 64) % STATE, i);
            ring.save(i, state);
            ring.load(i, target.clear());
        }
        java.lang.management.ThreadMXBean bean = ManagementFactory.getThreadMXBean();
        com.sun.management.ThreadMXBean hotspot = bean instanceof com.sun.management.ThreadMXBean h ? h : null;
        if (hotspot == null) {
            return;
        }
        long thread = Thread.currentThread().threadId();
        hotspot.setThreadAllocatedMemoryEnabled(true);
        long before = hotspot.getThreadAllocatedBytes(thread);
        for (int i = 2000; i < 12_000; i++) {
            state.putInt((i * 64) % STATE, i);
            ring.save(i, state);
            ring.load(i, target.clear());
        }
        long allocated = hotspot.getThreadAllocatedBytes(thread) - before;
        assertTrue(allocated < 4096, "allokiert " + allocated + " B für 10 000 save/load");
    }

    private static byte[] filled(int length, int value) {
        byte[] data = new byte[length];
        Arrays.fill(data, (byte) value);
        return data;
    }
}

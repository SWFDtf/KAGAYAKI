package de.swfdtf.graphics;

import de.swfdtf.graphics.AsyncAtlasStreamer.Tile;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Headless-Test der Ring-/Fence-Logik von {@link AsyncAtlasStreamer} (GL-Teil: {@code AsyncAtlasStreamerGpuTest}). */
class AsyncAtlasStreamerTest {

    /** Test-Double: Fences werden von Hand signalisiert, Segmentzugriffe protokolliert. */
    private static final class FakeBackend implements AsyncAtlasStreamer.Backend {
        final ByteBuffer[] slots;
        final boolean[] pending;
        final Set<Integer> signaled = new HashSet<>();
        final List<String> log = new ArrayList<>();
        boolean reusedPendingSlot;

        FakeBackend(int count, int bytes) {
            slots = new ByteBuffer[count];
            pending = new boolean[count];
            for (int i = 0; i < count; i++) {
                slots[i] = ByteBuffer.allocate(bytes);
            }
        }

        @Override
        public ByteBuffer map(int slot) {
            if (pending[slot]) {
                reusedPendingSlot = true;
            }
            return slots[slot];
        }

        @Override
        public void unmap(int slot) {
            log.add("unmap" + slot);
        }

        @Override
        public void upload(int slot, Tile tile, int byteOffset) {
            log.add("upload" + slot + "@" + byteOffset + ":" + slots[slot].get(byteOffset));
        }

        @Override
        public void fence(int slot) {
            pending[slot] = true;
            signaled.remove(slot);
        }

        @Override
        public boolean isSignaled(int slot) {
            if (signaled.contains(slot)) {
                pending[slot] = false;
                return true;
            }
            return false;
        }

        @Override
        public void close() {
            log.add("close");
        }
    }

    private static Tile tile(int id, int value) {
        ByteBuffer data = ByteBuffer.allocate(4 * 4 * 4);
        for (int i = 0; i < data.capacity(); i++) {
            data.put(i, (byte) value);
        }
        return new Tile(id, 0, 0, 4, 4, data);
    }

    @Test
    void slotIsNeverReusedBeforeItsFenceIsSignaledAndNothingBlocks() throws InterruptedException {
        FakeBackend backend = new FakeBackend(2, 128); // zwei Kacheln je Segment
        AsyncAtlasStreamer streamer = new AsyncAtlasStreamer(backend, 2, 128, 64);
        for (int i = 0; i < 10; i++) {
            assertTrue(streamer.offer(tile(1, i + 1), 1, TimeUnit.SECONDS));
        }
        assertEquals(4, streamer.pump(100), "zwei Segmente à zwei Kacheln");
        assertEquals(0, streamer.pump(100), "kein freies Segment: zurückgestellt, nicht blockiert");
        assertTrue(streamer.deferrals() >= 1);
        assertFalse(backend.reusedPendingSlot);
        assertFalse(streamer.isIdle());
        backend.signaled.add(0);
        assertEquals(2, streamer.pump(100), "nur das freigegebene Segment wird wiederverwendet");
        assertEquals(2, streamer.completedTiles());
        assertFalse(backend.reusedPendingSlot);
        backend.signaled.add(0);
        backend.signaled.add(1);
        while (!streamer.isIdle()) {
            streamer.pump(100);
            backend.signaled.add(0);
            backend.signaled.add(1);
        }
        assertEquals(10, streamer.uploadedTiles());
        assertEquals(10, streamer.completedTiles());
        assertEquals(10L * 64, streamer.uploadedBytes());
        assertFalse(backend.reusedPendingSlot);
    }

    @Test
    void tileDataLandsInSegmentAtCorrectOffsetAndFrameBudgetIsRespected() throws InterruptedException {
        FakeBackend backend = new FakeBackend(2, 256);
        AsyncAtlasStreamer streamer = new AsyncAtlasStreamer(backend, 2, 256, 8);
        streamer.offer(tile(1, 7), 1, TimeUnit.SECONDS);
        streamer.offer(tile(1, 9), 1, TimeUnit.SECONDS);
        streamer.offer(tile(1, 11), 1, TimeUnit.SECONDS);
        assertEquals(2, streamer.pump(2), "Frame-Budget von zwei Kacheln");
        assertTrue(backend.log.contains("upload0@0:7"));
        assertTrue(backend.log.contains("upload0@64:9"));
        assertEquals(1, streamer.pump(2));
        assertTrue(backend.log.contains("upload1@0:11"));
        streamer.close();
        assertEquals("close", backend.log.get(backend.log.size() - 1));
    }

    @Test
    void rejectsTilesLargerThanSegmentAndInvalidSizes() {
        FakeBackend backend = new FakeBackend(2, 32);
        AsyncAtlasStreamer streamer = new AsyncAtlasStreamer(backend, 2, 32, 4);
        assertThrows(IllegalArgumentException.class, () -> streamer.offer(tile(1, 1), 1, TimeUnit.SECONDS));
        assertThrows(IllegalArgumentException.class, () -> new AsyncAtlasStreamer(backend, 1, 32, 4));
        assertThrows(IllegalArgumentException.class, () -> new Tile(1, 0, 0, 4, 4, ByteBuffer.allocate(8)));
    }
}

package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link DynamicBufferRing} ({@code #1753}) mit einem Fake-GPU: Ein Frame gilt als „von der GPU gelesen“,
 * sobald {@code lag} Ticks vergangen sind. Zu diesem Zeitpunkt muss der Speicher des Frames noch seine Daten
 * enthalten, sonst hätte der Ring Daten überschrieben, die die GPU noch liest.
 */
class DynamicBufferRingTest {

    private static final int FRAME_BYTES = 64;
    private static final long SLOT_BYTES = 4096;

    /** Fake-Treiber: Speicher je Slot, Fences mit verzögerter Fertigstellung, keine Warte-Operation. */
    private static final class FakeGpu implements DynamicBufferRing.Backend {
        private final int lag;
        private byte[][] storage = new byte[DynamicBufferRing.SLOTS][(int) SLOT_BYTES];
        private final List<Pending> pending = new ArrayList<>();
        private long clock;
        int corrupted;
        int orphanCalls;
        private int lastSlot = -1;
        private long lastOffset;
        private byte[] lastExpected;

        private static final class Pending {
            final long issued;
            final byte[] storage;
            final long offset;
            final byte[] expected;
            boolean executed;

            Pending(long issued, byte[] storage, long offset, byte[] expected) {
                this.issued = issued;
                this.storage = storage;
                this.offset = offset;
                this.expected = expected;
            }
        }

        FakeGpu(int lag) {
            this.lag = lag;
        }

        @Override
        public void upload(int slot, long offset, ByteBuffer data) {
            byte[] bytes = new byte[data.remaining()];
            data.get(bytes);
            System.arraycopy(bytes, 0, storage[slot], (int) offset, bytes.length);
            lastSlot = slot;
            lastOffset = offset;
            lastExpected = bytes;
        }

        @Override
        public void orphan(int slot) {
            orphanCalls++;
            storage[slot] = new byte[(int) SLOT_BYTES];
        }

        @Override
        public long fence() {
            // Frame-Daten werden erst hier als „von der GPU zu lesen“ registriert.
            if (lastExpected == null) {
                pending.add(new Pending(clock, null, 0L, null));
            } else {
                pending.add(new Pending(clock, storage[lastSlot], lastOffset, lastExpected));
            }
            return pending.size();
        }

        @Override
        public boolean signaled(long fence) {
            return pending.get((int) fence - 1).executed;
        }

        @Override
        public void deleteFence(long fence) {
            // Der GPU-Befehl läuft unabhängig vom Fence-Objekt weiter; das Fake prüft ihn über die Liste.
        }

        /** Die GPU arbeitet fällige Frames ab und prüft, ob ihr Speicher noch die Frame-Daten enthält. */
        void tick() {
            clock++;
            for (Pending p : pending) {
                if (!p.executed && p.issued + lag <= clock) {
                    p.executed = true;
                    if (p.expected == null) {
                        continue;
                    }
                    byte[] now = new byte[p.expected.length];
                    System.arraycopy(p.storage, (int) p.offset, now, 0, now.length);
                    if (!Arrays.equals(now, p.expected)) {
                        corrupted++;
                    }
                }
            }
        }
    }

    @Test
    void gpuNeverSeesOverwrittenDataWhenLagIsWithinRing() {
        FakeGpu gpu = new FakeGpu(2);
        DynamicBufferRing ring = new DynamicBufferRing(gpu, SLOT_BYTES);
        runFrames(ring, gpu, 300);

        assertEquals(0, gpu.corrupted);
        assertEquals(0L, ring.orphanCount(), "GPU kommt mit, also keine Verwaisung");
    }

    @Test
    void lateGpuForcesOrphansInsteadOfWaitingAndStillKeepsData() {
        FakeGpu gpu = new FakeGpu(7);
        DynamicBufferRing ring = new DynamicBufferRing(gpu, SLOT_BYTES);
        runFrames(ring, gpu, 300);

        assertTrue(ring.orphanCount() > 0, "bei Rückstand müssen Verwaisungen auftreten");
        assertEquals(ring.orphanCount(), gpu.orphanCalls);
        assertEquals(0, gpu.corrupted, "verwaister Speicher darf die GPU-Daten nicht zerstören");
    }

    @Test
    void allocationsAreAlignedAndSlotCapacityIsEnforced() {
        FakeGpu gpu = new FakeGpu(1);
        DynamicBufferRing ring = new DynamicBufferRing(gpu, 64);
        ring.beginFrame();
        assertEquals(0L, ring.allocate(5));
        assertEquals(16L, ring.allocate(16));
        assertEquals(32L, ring.allocate(1));
        assertThrows(IllegalStateException.class, () -> ring.allocate(64));
        ring.endFrame();
    }

    @Test
    void misuseIsRejected() {
        FakeGpu gpu = new FakeGpu(1);
        DynamicBufferRing ring = new DynamicBufferRing(gpu, SLOT_BYTES);
        assertThrows(IllegalStateException.class, () -> ring.allocate(4));
        ring.beginFrame();
        assertThrows(IllegalStateException.class, ring::beginFrame);
        assertThrows(IllegalArgumentException.class, () -> ring.allocate(0));
        ring.endFrame();
        assertThrows(IllegalStateException.class, ring::endFrame);
    }

    private static void runFrames(DynamicBufferRing ring, FakeGpu gpu, int frames) {
        for (int frame = 0; frame < frames; frame++) {
            ring.beginFrame();
            byte[] data = new byte[FRAME_BYTES];
            Arrays.fill(data, (byte) (frame & 0x7F | 1));
            data[0] = (byte) frame;
            ring.write(ByteBuffer.wrap(data));
            ring.endFrame();
            gpu.tick();
        }
        for (int extra = 0; extra < 20; extra++) {
            gpu.tick();
        }
    }
}

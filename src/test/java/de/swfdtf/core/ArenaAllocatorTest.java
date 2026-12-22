package de.swfdtf.core;

import com.sun.management.ThreadMXBean;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** #5524: {@link ArenaAllocator}. */
class ArenaAllocatorTest {

    @Test
    void bumpsAlignsResetsAndRejectsUseAfterClose() {
        ByteBuffer view;
        try (ArenaAllocator arena = new ArenaAllocator(256)) {
            assertTrue(arena.buffer().isDirect());
            assertEquals(0, arena.allocate(3, 1));
            assertEquals(16, arena.allocate(8, 16));
            assertThrows(KagayakiException.class, () -> arena.allocate(256, 1));
            arena.reset();
            assertEquals(0, arena.used());
            assertEquals(24, arena.highWaterMark());
            view = arena.buffer();
            view.putInt(0, 42);
            assertEquals(42, view.getInt(0));
        }
        assertThrows(IllegalStateException.class, () -> view.getInt(0));
    }

    @Test
    void framesDoNotAllocateOnTheHeap() {
        ThreadMXBean threads = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        try (ArenaAllocator arena = new ArenaAllocator(1 << 16)) {
            ByteBuffer buffer = arena.buffer();
            long best = Long.MAX_VALUE;
            for (int round = 0; round < 5; round++) {
                long before = threads.getCurrentThreadAllocatedBytes();
                for (int frame = 0; frame < 10_000; frame++) {
                    arena.reset();
                    for (int i = 0; i < 16; i++) {
                        buffer.putFloat(arena.allocate(64, 16), i);
                    }
                }
                best = Math.min(best, threads.getCurrentThreadAllocatedBytes() - before);
            }
            assertTrue(best < 64 * 1024, "Heap-Bytes für 160 000 Vergaben: " + best);
        }
    }
}

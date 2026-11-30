package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.lang.management.BufferPoolMXBean;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für die Frame-Linear-Arena und den Off-Heap-Block-Pool ({@code #3426}).
 */
class FrameLinearArenaTest {

    private static final int FRAME_BYTES = 2 * 1024 * 1024;
    private static final int BLOCK_BYTES = 4 * 1024;

    /**
     * Akzeptanz {@code #3426}: 10.000 simulierte Frames mit je 2 MiB Temp-Allokationen erzeugen keine
     * Heap-Allokation pro Frame (Mess-Rauschen des Zählers &lt; 16 KiB gesamt), 0 GC-Läufe und einen konstanten
     * Off-Heap-Speicherbedarf. RSS wird über den
     * JVM-Direct-Buffer-Pool und die Arena-Reservierung gemessen (plattformneutral).
     */
    @Test
    void tenThousandFramesOfTwoMibTempAllocationsCauseNoGcAndConstantMemory() {
        FrameLinearArena arena = FrameLinearArena.ofConfined(FRAME_BYTES);
        for (int warmup = 0; warmup < 200; warmup++) {
            simulateFrame(arena, warmup);
        }
        com.sun.management.ThreadMXBean threads =
                (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        // Der GC-Zähler ist JVM-weit: Hintergrund-Threads anderer Tests können einen GC auslösen, obwohl die
        // Frame-Schleife selbst nicht alloziert. Daher bis zu 3 Messungen; eine GC-freie genügt.
        long directBefore = 0;
        long directAfter = 0;
        long gcBefore = 0;
        long gcAfter = -1;
        long allocated = 0;
        long checksum = 0;
        int attempts = 0;
        for (; attempts < 3 && gcBefore != gcAfter; attempts++) {
            directBefore = directMemoryUsed();
            gcBefore = gcCount();
            long allocatedBefore = threads.getCurrentThreadAllocatedBytes();
            checksum = 0;
            for (int frame = 0; frame < 10_000; frame++) {
                checksum += simulateFrame(arena, frame);
            }
            allocated = threads.getCurrentThreadAllocatedBytes() - allocatedBefore;
            gcAfter = gcCount();
            directAfter = directMemoryUsed();
        }

        System.out.printf("[#3426] 10k frames x 2 MiB: heap bytes %d, GC count delta %d, direct %d -> %d%n",
                allocated, gcAfter - gcBefore, directBefore, directAfter);
        assertTrue(allocated <= 16_384, "frame loop must not allocate per frame, allocated=" + allocated);
        assertEquals(gcBefore, gcAfter, "no GC may run during the frame loop");
        assertEquals(directBefore, directAfter, "off-heap footprint must stay constant");
        assertEquals(FRAME_BYTES, arena.highWaterMark());
        assertEquals(200 + 10_000L * attempts, arena.frameIndex());
        assertEquals(0, arena.usedBytes());
        assertTrue(checksum != 0);
    }

    @Test
    void allocationsAreAlignedAndOverflowAndForeignThreadsAreRejected() throws InterruptedException {
        FrameLinearArena arena = FrameLinearArena.ofConfined(256);
        assertEquals(0, arena.allocate(3, 1));
        assertEquals(8, arena.allocate(8));
        assertEquals(64, arena.allocate(16, 64));
        assertEquals(0, arena.memory().alignmentOffset(0, FrameLinearArena.BASE_ALIGNMENT));
        assertThrows(IllegalStateException.class, () -> arena.allocate(512));
        assertThrows(IllegalArgumentException.class, () -> arena.allocate(8, 3));

        Throwable[] foreign = new Throwable[1];
        Thread other = new Thread(() -> {
            try {
                arena.allocate(8);
            } catch (Throwable t) {
                foreign[0] = t;
            }
        });
        other.start();
        other.join();
        assertTrue(foreign[0] instanceof IllegalStateException);

        arena.endFrame();
        assertEquals(0, arena.allocate(8));
        arena.close();
        assertThrows(IllegalStateException.class, () -> arena.allocate(8));
    }

    @Test
    void sharedArenaHandsOutDisjointOffsetsAcrossThreads() throws InterruptedException {
        int threads = 8;
        int perThread = 1_000;
        FrameLinearArena arena = FrameLinearArena.ofShared(threads * perThread * 16);
        Set<Integer> offsets = ConcurrentHashMap.newKeySet();
        List<Thread> workers = new ArrayList<>();
        for (int t = 0; t < threads; t++) {
            Thread worker = new Thread(() -> {
                for (int i = 0; i < perThread; i++) {
                    int offset = arena.allocate(16, 16);
                    assertEquals(0, offset % 16);
                    offsets.add(offset);
                }
            });
            workers.add(worker);
            worker.start();
        }
        for (Thread worker : workers) {
            worker.join();
        }
        assertEquals(threads * perThread, offsets.size());
        assertEquals(threads * perThread * 16, arena.usedBytes());
        arena.endFrame();
        assertEquals(0, arena.usedBytes());
    }

    @Test
    void engineApplicationResetsRegisteredArenaAtEveryTickEnd() {
        EngineConfig config = EngineConfig.builder()
                .engineMode(EngineMode.STANDALONE_GAME)
                .renderModeName("2D")
                .headless(true)
                .build();
        FrameLinearArena arena = FrameLinearArena.ofConfined(1024);
        List<Integer> usedDuringTick = new ArrayList<>();
        try (EngineApplication app = new EngineApplication(config)) {
            app.registerFrameArena(arena);
            app.addUpdatable(dt -> {
                arena.allocate(100);
                usedDuringTick.add(arena.usedBytes());
            });
            app.initialize();
            app.stepOnce(1.0 / 30.0);
            app.unregisterFrameArena(arena);
        }
        assertEquals(List.of(100, 100), usedDuringTick, "each tick must start with an empty arena");
        assertEquals(2, arena.frameIndex());
        assertEquals(0, arena.usedBytes());
    }

    @Test
    void offHeapBlockPoolReusesAlignedBlocksWithConstantReservation() {
        try (OffHeapBlockPool pool = new OffHeapBlockPool(16 * 1024, 16 * 1024, 4)) {
            Set<ByteBuffer> held = Collections.newSetFromMap(new IdentityHashMap<>());
            for (int i = 0; i < 6; i++) {
                ByteBuffer block = pool.acquire();
                assertTrue(block.isDirect());
                assertEquals(ByteOrder.nativeOrder(), block.order());
                assertEquals(0, block.alignmentOffset(0, 16 * 1024));
                assertEquals(16 * 1024, block.capacity());
                block.putLong(0, 99L);
                held.add(block);
            }
            assertEquals(6, held.size());
            assertEquals(8, pool.totalBlocks());
            long reserved = pool.reservedBytes();
            for (ByteBuffer block : held) {
                pool.release(block);
            }
            ByteBuffer any = held.iterator().next();
            assertThrows(IllegalArgumentException.class, () -> pool.release(any));
            for (int round = 0; round < 1_000; round++) {
                ByteBuffer block = pool.acquire();
                assertTrue(held.contains(block), "released blocks must be reused");
                assertEquals(0L, block.getLong(0), "acquired blocks must be zeroed");
                pool.release(block);
            }
            assertEquals(reserved, pool.reservedBytes());
            assertEquals(8, pool.totalBlocks());
            assertEquals(8, pool.freeBlockCount());
        }
    }

    private static long simulateFrame(FrameLinearArena arena, int frame) {
        ByteBuffer memory = arena.memory();
        long sum = 0;
        for (int allocation = 0; allocation < FRAME_BYTES / BLOCK_BYTES; allocation++) {
            int offset = arena.allocate(BLOCK_BYTES);
            memory.putLong(offset, frame);
            memory.putLong(offset + BLOCK_BYTES - Long.BYTES, allocation);
            sum += memory.getLong(offset) + memory.getLong(offset + BLOCK_BYTES - Long.BYTES);
        }
        arena.endFrame();
        return sum + 1;
    }

    private static long gcCount() {
        long total = 0;
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            total += Math.max(0, gc.getCollectionCount());
        }
        return total;
    }

    private static long directMemoryUsed() {
        for (BufferPoolMXBean pool : ManagementFactory.getPlatformMXBeans(BufferPoolMXBean.class)) {
            if ("direct".equals(pool.getName())) {
                return pool.getMemoryUsed();
            }
        }
        return -1L;
    }
}

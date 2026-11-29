package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4625}: 1 Mio. Allok/Free-Zyklen auf 256-MiB-TLSF-Pages bleiben unter 150 ns je Operation
 * und die externe Fragmentierung ({@code 1 − größter freier Block / freie Bytes}) unter 10 %.
 *
 * <p>Last: 4096 lebende Allokationen, je Zyklus wird eine zufällige freigegeben und durch eine neue ersetzt;
 * Größen log-verteilt 256 B … 128 KiB plus zufälliger Rest (keine Zweierpotenzen), Ausrichtung 256 B oder 4 KiB.
 * Die Zeitmessung nimmt den besten von bis zu vier Läufen (großzügig gegen Last parallel laufender Tests); die
 * Fragmentierung ist deterministisch (fester Seed).</p>
 */
class VkMemoryAllocatorTest {

    private static final int CYCLES = 1_000_000;
    private static final int LIVE = 4096;

    private static VkMemoryAllocator.SimulatedDeviceMemory deviceMemory() {
        // Heap 0: 8 GiB Device-Local (Types 0, 1), Heap 1: 4 GiB Host-Visible (Type 2).
        return new VkMemoryAllocator.SimulatedDeviceMemory(new long[] {8L << 30, 4L << 30}, new int[] {0, 0, 1});
    }

    /** Ergebnis eines Benchmark-Laufs. */
    private record Run(double nanosPerOperation, double fragmentation, double spanWaste, double totalWaste,
                       long allocatedBytes, int pages) {
    }

    private static Run benchmark(long seed) {
        VkMemoryAllocator allocator = new VkMemoryAllocator(deviceMemory());
        SplittableRandom random = new SplittableRandom(seed);
        long[] live = new long[LIVE];
        long[] sizes = new long[1024];
        long[] aligns = new long[1024];
        for (int i = 0; i < sizes.length; i++) {
            // log-verteilt 256 B .. 128 KiB, typische Buffer-/Texturgrößen; Ausrichtung 256 B oder 4 KiB
            sizes[i] = 256L << random.nextInt(10) | random.nextInt(256);
            aligns[i] = random.nextInt(4) == 0 ? 4096 : 256;
        }
        for (int i = 0; i < LIVE; i++) {
            live[i] = allocator.allocateHandle(0, sizes[i & 1023], aligns[i & 1023]);
        }
        int[] order = new int[CYCLES];
        for (int i = 0; i < CYCLES; i++) {
            order[i] = random.nextInt(LIVE);
        }
        com.sun.management.ThreadMXBean threads =
                (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
        long tid = Thread.currentThread().getId();
        long bytesBefore = threads.getThreadAllocatedBytes(tid);
        long t0 = System.nanoTime();
        for (int i = 0; i < CYCLES; i++) {
            int slot = order[i];
            allocator.free(live[slot]);
            live[slot] = allocator.allocateHandle(0, sizes[(i + slot) & 1023], aligns[(i * 7 + slot) & 1023]);
        }
        long elapsed = System.nanoTime() - t0;
        long allocated = threads.getThreadAllocatedBytes(tid) - bytesBefore;
        return new Run((double) elapsed / (2.0 * CYCLES), allocator.fragmentation(0), allocator.spanWaste(0),
                allocator.totalWaste(0), allocated, allocator.pageCount(0));
    }

    @Test
    void millionAllocFreeCyclesStayBelowOneHundredFiftyNanosecondsAndTenPercentFragmentation() {
        Run best = null;
        for (int attempt = 0; attempt < 4; attempt++) {
            Run run = benchmark(0x4625L);
            if (best == null || run.nanosPerOperation() < best.nanosPerOperation()) {
                best = run;
            }
            if (attempt >= 1 && best.nanosPerOperation() < 150.0) {
                break;
            }
        }
        System.out.printf("VkMemoryAllocator: %.1f ns/Op, externe Fragmentierung %.2f %%, Spannen-Verschnitt %.2f %%,"
                        + " Gesamtverschnitt inkl. Rundung %.2f %%, %d B allokiert, %d Page(s)%n",
                best.nanosPerOperation(), best.fragmentation() * 100, best.spanWaste() * 100,
                best.totalWaste() * 100, best.allocatedBytes(), best.pages());
        assertTrue(best.nanosPerOperation() < 150.0, best.nanosPerOperation() + " ns/Op");
        assertTrue(best.fragmentation() < 0.10, "Fragmentierung " + best.fragmentation());
        assertTrue(best.allocatedBytes() < 64 * 1024, "Hot-Path allokationsfrei: " + best.allocatedBytes() + " B");
        assertEquals(1, best.pages(), "4096 lebende Allokationen passen in eine 256-MiB-Page");
    }

    @Test
    void tlsfSplitsMergesAndHonoursAlignment() {
        TlsfAllocator tlsf = new TlsfAllocator(1 << 20, 256);
        int a = tlsf.allocate(1000, 256);
        int b = tlsf.allocate(300, 65536);
        int c = tlsf.allocate(256, 256);
        assertEquals(0, tlsf.offset(a));
        assertEquals(1024, tlsf.size(a));
        assertEquals(0, tlsf.offset(b) % 65536);
        assertEquals(3, tlsf.liveAllocations());
        tlsf.free(b);
        tlsf.free(a);
        tlsf.free(c);
        assertEquals(1 << 20, tlsf.freeBytes());
        assertEquals(1 << 20, tlsf.largestFreeBlock(), "vollständig verschmolzen");
        assertEquals(0.0, tlsf.fragmentation());
        assertThrows(IllegalArgumentException.class, () -> tlsf.free(a));
        assertEquals(-1, tlsf.allocate(2 << 20, 256));
        int all = tlsf.allocate(1 << 20, 256);
        assertTrue(all >= 0);
        assertEquals(-1, tlsf.allocate(256, 256));
    }

    @Test
    void dedicatedHeuristicPagesAndBudgetFromMemoryBudgetExtension() {
        VkMemoryAllocator.SimulatedDeviceMemory memory = deviceMemory();
        VkMemoryAllocator allocator = new VkMemoryAllocator(memory);
        assertEquals(256L << 20, allocator.pageSize());
        VkMemoryAllocator.Allocation small = allocator.allocate(0, 64 << 10, 256, false);
        assertFalse(small.dedicated());
        VkMemoryAllocator.Allocation hinted = allocator.allocate(0, 4 << 20, 256, true);
        VkMemoryAllocator.Allocation huge = allocator.allocate(0, 200L << 20, 256, false);
        assertTrue(hinted.dedicated());
        assertTrue(huge.dedicated());
        assertEquals(2, allocator.dedicatedCount());
        assertEquals(1, allocator.pageCount(0));
        assertEquals(3, memory.allocateCalls());
        assertEquals((256L << 20) + (4L << 20) + (200L << 20), allocator.budget(0).usage());

        // Fremdlast senkt das Budget (VK_EXT_memory_budget) → keine neue Page mehr.
        memory.setExternalUsage(1, (4L << 30) - (100L << 20));
        assertThrows(IllegalStateException.class, () -> allocator.allocateHandle(2, 1024, 256));
        memory.setExternalUsage(1, 0);
        long hostHandle = allocator.allocateHandle(2, 1024, 256);
        assertEquals(1, allocator.pageCount(2));

        allocator.free(hostHandle);
        allocator.free(small);
        allocator.free(hinted);
        allocator.free(huge);
        assertEquals(2, allocator.trim());
        assertEquals(0, memory.liveAllocations());
    }
}

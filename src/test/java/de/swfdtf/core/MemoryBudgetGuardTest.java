package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link MemoryBudgetGuard} ({@code #3449}).
 */
class MemoryBudgetGuardTest {

    private int leakyAllocationLine;

    /**
     * Akzeptanz: Ein absichtlich nicht geschlossenes Arena-Objekt erscheint im Shutdown-Report mit dem exakten
     * Allokations-Stacktrace (Klasse, Methode und Zeile des {@code allocate}-Aufrufs).
     */
    @Test
    void unclosedArenaIsReportedWithExactAllocationStackTrace() {
        MemoryBudgetGuard guard = new MemoryBudgetGuard(1 << 20, true);
        try (MemoryBudgetGuard.TrackedArena closedOne = guard.openArena("frame-scratch")) {
            closedOne.allocate(128);
        }
        leakTextureStaging(guard);
        assertEquals(1, guard.openArenaCount());
        assertEquals(4096, guard.usedBytes());

        MemoryBudgetGuard.LeakReport report = guard.shutdown();

        assertFalse(report.clean());
        assertEquals(1, report.leaks().size());
        MemoryBudgetGuard.LeakedArena leak = report.leaks().get(0);
        assertEquals("texture-staging", leak.name());
        assertEquals(4096, leak.bytes());
        assertEquals(1, leak.allocations().size());
        StackTraceElement top = leak.allocations().get(0).stackTrace().get(0);
        assertEquals(MemoryBudgetGuardTest.class.getName(), top.getClassName());
        assertEquals("leakTextureStaging", top.getMethodName());
        assertEquals(leakyAllocationLine, top.getLineNumber());
        StackTraceElement caller = leak.allocations().get(0).stackTrace().get(1);
        assertEquals("unclosedArenaIsReportedWithExactAllocationStackTrace", caller.getMethodName());
        assertTrue(report.format().contains("at " + top), report.format());
        assertTrue(report.format().contains("LEAK Arena 'texture-staging' (4096 Bytes)"));
        // Shutdown gibt den geleakten Speicher frei
        assertEquals(0, guard.usedBytes());
        assertEquals(0, guard.openArenaCount());
    }

    private void leakTextureStaging(MemoryBudgetGuard guard) {
        MemoryBudgetGuard.TrackedArena arena = guard.openArena("texture-staging");
        leakyAllocationLine = new Throwable().getStackTrace()[0].getLineNumber() + 1;
        ByteBuffer staging = arena.allocate(4096);
        staging.put(0, (byte) 7);
    }

    @Test
    void hardBudgetRejectsAllocationBeforeMalloc() {
        MemoryBudgetGuard guard = new MemoryBudgetGuard(1000, false);
        try (MemoryBudgetGuard.TrackedArena arena = guard.openArena("a")) {
            arena.allocate(600);
            MemoryBudgetGuard.BudgetExceededException ex =
                    assertThrows(MemoryBudgetGuard.BudgetExceededException.class, () -> arena.allocate(500));
            assertTrue(ex.getMessage().contains("überschreitet Budget"));
            assertEquals(600, guard.usedBytes());
            arena.allocate(400);
            assertEquals(1000, guard.peakBytes());
        }
        assertEquals(0, guard.usedBytes());
        MemoryBudgetGuard.LeakReport report = guard.shutdown();
        assertTrue(report.clean());
    }

    @Test
    void releaseBuildCapturesNoStackTraces() {
        MemoryBudgetGuard guard = new MemoryBudgetGuard(1 << 16, false);
        guard.openArena("leak").allocate(16);
        MemoryBudgetGuard.LeakReport report = guard.shutdown();
        assertTrue(report.leaks().get(0).allocations().get(0).stackTrace().isEmpty());
        assertTrue(report.format().contains("Debug-Modus aus"));
    }

    @Test
    void closedArenaRejectsAllocations() {
        MemoryBudgetGuard guard = new MemoryBudgetGuard(1 << 16, true);
        MemoryBudgetGuard.TrackedArena arena = guard.openArena("x");
        arena.close();
        arena.close();
        assertTrue(arena.isClosed());
        assertThrows(IllegalStateException.class, () -> arena.allocate(8));
        assertThrows(IllegalArgumentException.class, () -> new MemoryBudgetGuard(0));
    }
}

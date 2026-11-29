package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Akzeptanztest für {@code #1025}: stackless Coroutines ({@code async def}/{@code await}) und
 * {@link CoroutineScheduler}.
 */
class CoroutineSchedulerTest {

    private static final String SOURCE = """
            module co
            async def worker(id: Int, steps: Int) -> Int:
                var i = 0
                while i < steps:
                    trace(id * 1000 + i)
                    let dt = await frame()
                    i = i + 1
                return i
            async def child(n: Int) -> Int:
                await sleep(0.05)
                trace(n)
                return n * 2
            async def parent(n: Int):
                trace(0 - n)
                let r = await child(n)
                trace(r)
            async def mover(speed: Float):
                var x = 0.0
                while true:
                    let dt = await frame()
                    x = x + speed * dt
            """;

    @Test
    void thousandCoroutinesAdvancePerUpdateInExactSpawnOrder() {
        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromSource("co.vjava", SOURCE);
        CoroutineScheduler scheduler = new CoroutineScheduler();
        int n = 1000;
        int steps = 5;
        List<CoroutineScheduler.Coroutine> handles = new ArrayList<>();
        for (int id = 0; id < n; id++) {
            handles.add(scheduler.spawn(in, "co", "worker", (long) id, (long) steps));
        }
        for (int tick = 0; tick < steps; tick++) {
            in.clearTrace();
            scheduler.update(1.0 / 60.0);
            long[] expected = new long[n];
            for (int id = 0; id < n; id++) {
                expected[id] = id * 1000L + tick;
            }
            assertArrayEquals(expected, in.traceSnapshot(), "Reihenfolge in Tick " + tick);
            assertEquals(n, scheduler.activeCount());
        }
        scheduler.update(1.0 / 60.0);
        assertEquals(0, scheduler.activeCount());
        for (CoroutineScheduler.Coroutine h : handles) {
            assertTrue(h.isDone());
            assertEquals((long) steps, h.result());
        }
    }

    @Test
    void nestedAwaitAndSleepResumeDeterministically() {
        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromSource("co.vjava", SOURCE);
        CoroutineScheduler scheduler = new CoroutineScheduler();
        scheduler.spawn(in, "co", "parent", 1L);
        scheduler.spawn(in, "co", "parent", 2L);
        scheduler.update(0.02);
        assertArrayEquals(new long[]{-1, -2}, in.traceSnapshot());
        assertEquals(4, scheduler.activeCount());
        scheduler.update(0.02);
        scheduler.update(0.02);
        assertArrayEquals(new long[]{-1, -2}, in.traceSnapshot());
        scheduler.update(0.02);
        assertArrayEquals(new long[]{-1, -2, 1, 2, 2, 4}, in.traceSnapshot());
        assertEquals(0, scheduler.activeCount());
    }

    @Test
    void coroutinesAreStacklessAndResumableFromAnyCallDepth() {
        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromSource("co.vjava", SOURCE);
        CoroutineScheduler scheduler = new CoroutineScheduler();
        CoroutineScheduler.Coroutine co = scheduler.spawn(in, "co", "worker", 7L, 3L);
        Thread caller = Thread.currentThread();
        scheduler.update(0.016);
        assertTrue(co.programCounter() > 0, "Suspensionszustand steckt im Programmzähler");
        updateAtDepth(scheduler, 200);
        updateAtDepth(scheduler, 3);
        assertFalse(co.isDone());
        updateAtDepth(scheduler, 50);
        assertTrue(co.isDone());
        assertEquals(3L, co.result());
        assertArrayEquals(new long[]{7000, 7001, 7002}, in.traceSnapshot());
        assertEquals(caller, Thread.currentThread());
    }

    private static void updateAtDepth(CoroutineScheduler scheduler, int depth) {
        if (depth == 0) {
            scheduler.update(0.016);
            return;
        }
        updateAtDepth(scheduler, depth - 1);
    }

    @Test
    void steadyStateUpdatesAreAllocationLight() {
        java.lang.management.ThreadMXBean bean = ManagementFactory.getThreadMXBean();
        assumeTrue(bean instanceof com.sun.management.ThreadMXBean, "HotSpot-Allokationszähler nötig");
        com.sun.management.ThreadMXBean hotspot = (com.sun.management.ThreadMXBean) bean;
        assumeTrue(hotspot.isThreadAllocatedMemorySupported());
        hotspot.setThreadAllocatedMemoryEnabled(true);

        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromSource("co.vjava", SOURCE);
        CoroutineScheduler scheduler = new CoroutineScheduler();
        int n = 1000;
        for (int i = 0; i < n; i++) {
            scheduler.spawn(in, "co", "mover", 1.0 + i);
        }
        for (int i = 0; i < 300; i++) {
            scheduler.update(1.0 / 60.0);
        }
        long threadId = Thread.currentThread().threadId();
        int updates = 200;
        long before = hotspot.getThreadAllocatedBytes(threadId);
        for (int i = 0; i < updates; i++) {
            scheduler.update(1.0 / 60.0);
        }
        long allocated = hotspot.getThreadAllocatedBytes(threadId) - before;
        double perCoroutineUpdate = allocated / (double) (n * updates);
        // Ein Schritt boxt höchstens zwei Float-Zwischenergebnisse (je 16 Byte); Frames, Ops und Scheduler-Array
        // werden wiederverwendet.
        assertTrue(perCoroutineUpdate <= 64.0, "Bytes pro Coroutine und update: " + perCoroutineUpdate);
        assertEquals(n, scheduler.activeCount());
    }
}

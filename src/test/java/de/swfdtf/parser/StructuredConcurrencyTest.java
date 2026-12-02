package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1033}: Abbruch des {@code task_scope} setzt bei allen offenen Kind-Tasks
 * {@code isCancelled == true} innerhalb desselben Ticks.
 */
class StructuredConcurrencyTest {

    private static final String SOURCE = """
            module scope
            var finished = 0

            async def forever(id: Int) -> Int:
                var i = 0
                while true:
                    await frame()
                    i = i + 1
                return i

            async def work(n: Int) -> Int:
                await frame()
                return n * 10

            async def worker(frames: Int) -> Int:
                var i = 0
                while i < frames:
                    await frame()
                    i = i + 1
                finished = finished + 1
                return frames

            async def boom() -> Int:
                await frame()
                return match 3:
                    1 => 1

            async def cancelScope() -> Int:
                var seen = 0
                task_scope s:
                    let a = spawn(s, forever(1))
                    let b = spawn(s, forever(2))
                    let c = spawn(s, forever(3))
                    await frame()
                    await frame()
                    cancel(s)
                    if is_cancelled(a) && is_cancelled(b) && is_cancelled(c):
                        seen = 1
                    trace(seen)
                return seen

            async def joinsAllChildren() -> Int:
                task_scope s:
                    let a = spawn(s, worker(3))
                    let b = spawn(s, worker(5))
                    trace(finished)
                trace(finished)
                return finished

            async def awaitAll() -> Int:
                task_scope s:
                    let rs = await await_all([spawn(s, work(1)), spawn(s, work(2)), spawn(s, work(3))])
                    return fold(rs, 0, (a, b) => a + b)
                return -1

            async def awaitRace() -> Int:
                task_scope s:
                    let slow = spawn(s, worker(50))
                    let fast = spawn(s, work(7))
                    let w = await await_race([slow, fast])
                    trace(if is_cancelled(slow) then 1 else 0)
                    return w
                return -1

            async def failing() -> Int:
                task_scope s:
                    let a = spawn(s, forever(1))
                    let b = spawn(s, boom())
                    await frame()
                    await frame()
                    await frame()
                return 0

            async def nested() -> Int:
                task_scope outer:
                    let mid = spawn(outer, innerScope())
                    await frame()
                    await frame()
                    await frame()
                    cancel(outer)
                    trace(if is_cancelled(mid) then 1 else 0)
                return 0

            async def innerScope() -> Int:
                task_scope inner:
                    let x = spawn(inner, forever(7))
                    let y = spawn(inner, forever(8))
                    await frame()
                    await frame()
                    await frame()
                    await frame()
                return 1

            async def earlyReturn() -> Int:
                task_scope s:
                    let a = spawn(s, forever(1))
                    await frame()
                    return 5
                return 0
            """;

    private final VJavaCoreInterpreter in = VJavaCoreInterpreter.fromSource("scope.vjava", SOURCE);
    private final CoroutineScheduler scheduler = new CoroutineScheduler();

    private int runUntil(BooleanSupplier done, int maxTicks) {
        int ticks = 0;
        while (!done.getAsBoolean() && ticks < maxTicks) {
            scheduler.update(1.0 / 60.0);
            ticks++;
        }
        return ticks;
    }

    private List<CoroutineScheduler.Coroutine> childrenOf(CoroutineScheduler.Coroutine main) {
        List<CoroutineScheduler.Coroutine> all = new ArrayList<>(scheduler.activeCoroutines());
        all.remove(main);
        return all;
    }

    @Test
    void cancellingTheScopeCancelsEveryOpenChildWithinTheSameTick() {
        CoroutineScheduler.Coroutine main = scheduler.spawn(in, "scope", "cancelScope");
        scheduler.update(0.016);
        scheduler.update(0.016);
        List<CoroutineScheduler.Coroutine> children = childrenOf(main);
        assertEquals(3, children.size());
        for (CoroutineScheduler.Coroutine c : children) {
            assertFalse(c.isCancelled(), "vor dem Abbruch läuft jedes Kind");
            assertFalse(c.isTerminated());
        }
        long tickBefore = scheduler.tick();
        scheduler.update(0.016); // in diesem Tick ruft das Skript cancel(s) auf
        assertEquals(tickBefore + 1, scheduler.tick());
        for (CoroutineScheduler.Coroutine c : children) {
            assertTrue(c.isCancelled(), "isCancelled == true im selben Tick: " + c);
        }
        // das Skript selbst hat unmittelbar nach cancel(s) im selben Tick geprüft
        assertArrayEquals(new long[]{1}, in.traceSnapshot());
        runUntil(main::isDone, 5);
        assertEquals(1L, main.result());
        assertEquals(0, scheduler.activeCount(), "abgebrochene Tasks verlassen den Scheduler");
    }

    @Test
    void cancellingTheOwningCoroutineCascadesIntoItsScopes() {
        CoroutineScheduler.Coroutine main = scheduler.spawn(in, "scope", "cancelScope");
        scheduler.update(0.016);
        List<CoroutineScheduler.Coroutine> children = childrenOf(main);
        assertEquals(3, children.size());
        main.cancel();
        assertTrue(main.isCancelled());
        for (CoroutineScheduler.Coroutine c : children) {
            assertTrue(c.isCancelled(), "Kaskade ohne weiteren Tick");
        }
    }

    @Test
    void nestedScopesCancelGrandchildrenInTheSameTick() {
        CoroutineScheduler.Coroutine main = scheduler.spawn(in, "scope", "nested");
        runUntil(() -> scheduler.activeCount() >= 4, 5);
        List<CoroutineScheduler.Coroutine> all = childrenOf(main);
        assertEquals(3, all.size(), "mid, x und y");
        runUntil(main::isDone, 10);
        for (CoroutineScheduler.Coroutine c : all) {
            assertTrue(c.isCancelled(), c.toString());
        }
        assertArrayEquals(new long[]{1}, in.traceSnapshot());
    }

    @Test
    void leavingTheScopeWaitsForAllChildren() {
        CoroutineScheduler.Coroutine main = scheduler.spawn(in, "scope", "joinsAllChildren");
        runUntil(main::isDone, 20);
        assertTrue(main.isDone());
        assertEquals(2L, main.result(), "beide Kinder sind beim Verlassen des Blocks fertig");
        assertArrayEquals(new long[]{0, 2}, in.traceSnapshot());
    }

    @Test
    void awaitAllCollectsTheResultsOfAllChildren() {
        CoroutineScheduler.Coroutine main = scheduler.spawn(in, "scope", "awaitAll");
        runUntil(main::isDone, 20);
        assertEquals(60L, main.result());
    }

    @Test
    void awaitRaceReturnsTheWinnerAndCancelsTheLoserImmediately() {
        CoroutineScheduler.Coroutine main = scheduler.spawn(in, "scope", "awaitRace");
        runUntil(main::isDone, 20);
        assertEquals(70L, main.result());
        assertArrayEquals(new long[]{1}, in.traceSnapshot(), "Verlierer ist beim Weiterlaufen bereits abgebrochen");
    }

    @Test
    void leavingTheScopeByReturnCancelsRemainingChildren() {
        CoroutineScheduler.Coroutine main = scheduler.spawn(in, "scope", "earlyReturn");
        scheduler.update(0.016);
        List<CoroutineScheduler.Coroutine> children = childrenOf(main);
        assertEquals(1, children.size());
        runUntil(main::isDone, 5);
        assertEquals(5L, main.result());
        assertTrue(children.get(0).isCancelled());
    }

    @Test
    void aFailingChildCancelsItsSiblingsAndFailsTheScopeOwner() {
        CoroutineScheduler.Coroutine main = scheduler.spawn(in, "scope", "failing");
        scheduler.update(0.016);
        List<CoroutineScheduler.Coroutine> children = new ArrayList<>(childrenOf(main));
        assertEquals(2, children.size());
        CoroutineScheduler.Coroutine forever = children.get(0);
        CoroutineScheduler.Coroutine boom = children.get(1);
        // Tick 2: boom schlägt fehl → forever wird sofort abgebrochen, der Besitzer wird unterbrochen
        scheduler.update(0.016);
        assertTrue(boom.isFailed());
        assertTrue(forever.isCancelled(), "Geschwister im selben Tick abgebrochen");
        ScriptExecutionException ex = assertThrows(ScriptExecutionException.class, () -> runUntil(main::isFailed, 5));
        assertTrue(ex.getMessage().contains("match"), ex.getMessage());
        assertTrue(main.isFailed());
    }

    @Test
    void scopeAndConcurrencyBuiltinsAreCheckedAtCompileTime() {
        VJavaTypeChecker.Result outside = VJavaTypeChecker.checkSource("t.vjava", """
                def f() -> Int:
                    task_scope s:
                        trace(1)
                    return 0
                """);
        assertTrue(outside.has(VJavaDiagnostic.Code.AWAIT_OUTSIDE_ASYNC), outside.diagnostics().toString());
        VJavaTypeChecker.Result spawnType = VJavaTypeChecker.checkSource("t.vjava", """
                async def child() -> Int:
                    return 1
                async def f() -> Int:
                    task_scope s:
                        let t = spawn(s, child())
                        let r = await t
                        return r + 1
                    return 0
                """);
        assertFalse(spawnType.hasErrors(), spawnType.diagnostics().toString());
        VJavaTypeChecker.Result bad = VJavaTypeChecker.checkSource("t.vjava", """
                async def child() -> Int:
                    return 1
                async def f() -> Int:
                    task_scope s:
                        let t = spawn(1, child())
                    return 0
                """);
        assertTrue(bad.has(VJavaDiagnostic.Code.TYPE_MISMATCH), bad.diagnostics().toString());
    }
}

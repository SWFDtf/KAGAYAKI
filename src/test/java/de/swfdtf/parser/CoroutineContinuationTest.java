package de.swfdtf.parser;

import de.swfdtf.state.ScriptContinuation;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests der serialisierbaren Coroutine-Continuations ({@code #1038}).
 */
class CoroutineContinuationTest {

    private static final String SOURCE = """
            module save
            record Point(x: Int, y: Int)
            async def ticker(start: Int) -> Int:
                var i = start
                var acc = 0
                var pos = Point(0, 0)
                var speed = 0.25
                while i < 40:
                    let dt = await frame()
                    acc = acc + i * 3
                    pos = Point(pos.x + 1, pos.y + i)
                    speed = speed * 1.5 + dt
                    trace(acc)
                    trace(pos.y)
                    i = i + 1
                return acc
            async def napper(limit: Int) -> Int:
                var n = 0
                while n < limit:
                    await sleep(0.05)
                    n = n + 1
                    trace(1000 + n)
                return n
            async def parent() -> Int:
                let task = napper(6)
                let r = await task
                trace(r * 100)
                return r
            """;

    private static final double DT = 0.02;

    /**
     * Akzeptanz {@code #1038}: Save mitten in einer {@code await}-Schleife und anschließendes Load (binär und
     * JSON) setzt exakt an der nächsten Zeile mit identischen Locals fort.
     */
    @Test
    void saveInsideAwaitLoopAndLoadResumesAtTheNextLineWithIdenticalLocals() {
        VJavaCoreInterpreter original = VJavaCoreInterpreter.fromSource("save.vjava", SOURCE);
        CoroutineScheduler scheduler = new CoroutineScheduler();
        CoroutineScheduler.Coroutine ticker = scheduler.spawn(original, "save", "ticker", 2L);
        scheduler.spawn(original, "save", "parent");
        for (int i = 0; i < 7; i++) {
            scheduler.update(DT);
        }
        // Mitten in der await-Schleife: nächste Zeile ist die erste Anweisung nach dem await.
        assertEquals(lineOf("acc = acc + i * 3"), ticker.line());
        List<Object> localsAtSave = ticker.locals();
        assertEquals(8L, localsAtSave.get(1), "i: Start 2, erster Frame suspendiert, 6 Schleifendurchläufe");
        assertInstanceOf(VJavaAdtValue.class, localsAtSave.get(3));

        ScriptContinuation snapshot = scheduler.capture();
        byte[] binary = snapshot.toBytes();
        String json = snapshot.toJson();
        ScriptContinuation.CoroutineState savedTicker = snapshot.coroutines().get(0);
        assertEquals(lineOf("acc = acc + i * 3"), savedTicker.line());
        assertTrue(snapshot.coroutines().size() >= 3, "parent wartet auf napper: ganzer Async-Stack");

        // Referenz: ungestörter Weiterlauf.
        original.clearTrace();
        for (int i = 0; i < 60; i++) {
            scheduler.update(DT);
        }
        long[] expectedTrace = original.traceSnapshot();
        assertTrue(expectedTrace.length > 60);

        for (ScriptContinuation loaded : List.of(ScriptContinuation.fromBytes(binary),
                ScriptContinuation.fromJson(json))) {
            assertEquals(snapshot, loaded, "verlustfreie Kodierung");
            VJavaCoreInterpreter fresh = VJavaCoreInterpreter.fromSource("save.vjava", SOURCE);
            CoroutineScheduler restored = CoroutineScheduler.restore(fresh, loaded);
            CoroutineScheduler.Coroutine restoredTicker = restored.activeCoroutines().get(0);
            assertEquals("save::ticker", restoredTicker.name());
            assertEquals(lineOf("acc = acc + i * 3"), restoredTicker.line(), "setzt an der nächsten Zeile fort");
            assertEquals(localsAtSave, restoredTicker.locals(), "identische Locals");
            assertEquals(snapshot.active().size(), restored.activeCount());

            for (int i = 0; i < 60; i++) {
                restored.update(DT);
            }
            assertArrayEquals(expectedTrace, fresh.traceSnapshot(), "identischer Weiterlauf");
            assertEquals(ticker.isDone(), restoredTicker.isDone());
            assertEquals(ticker.result(), restoredTicker.result());
        }
    }

    @Test
    void nonSerializableLocalsAreRejected() {
        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromSource("lam.vjava", """
                module lam
                async def holder() -> Int:
                    let f = (x: Int) => x + 1
                    let dt = await frame()
                    return f(1)
                """);
        CoroutineScheduler scheduler = new CoroutineScheduler();
        scheduler.spawn(in, "lam", "holder");
        scheduler.update(DT);
        assertThrows(IllegalStateException.class, scheduler::capture);
    }

    private static int lineOf(String statement) {
        List<String> lines = new ArrayList<>(SOURCE.lines().toList());
        for (int i = 0; i < lines.size(); i++) {
            if (lines.get(i).trim().equals(statement)) {
                return i + 1;
            }
        }
        throw new AssertionError(statement);
    }
}

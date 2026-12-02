package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1031}: Mutierende Closure-Upvalues überleben das Verlassen des erzeugenden Scopes und teilen
 * sich denselben Capture-Cell-Zustand.
 */
class ClosureCaptureTest {

    private static final String SOURCE = """
            module clo
            record Counter(inc: () -> Int, get: () -> Int)

            def makeCounter(start: Int) -> Counter:
                var n = start
                def inc() -> Int:
                    n = n + 1
                    return n
                def get() -> Int = n
                return Counter(inc, get)

            def independentCells() -> Int:
                let c = makeCounter(10)
                let d = makeCounter(100)
                c.inc()
                c.inc()
                d.inc()
                return c.get() * 1000 + d.get()

            def outerSeesClosureWrites() -> Int:
                var total = 0
                def add(x: Int) -> Unit:
                    total = total + x
                add(5)
                add(7)
                return total

            def outerWritesVisibleToClosure() -> Int:
                var base = 1
                def read() -> Int = base
                base = 40
                return read() + 2

            def perIterationCells() -> Int:
                var first = () => 0
                var last = () => 0
                var i = 0
                while i < 3:
                    let j = i * 10 + 5
                    def read() -> Int = j
                    if i == 0:
                        first = read
                    last = read
                    i = i + 1
                return first() * 100 + last()

            def nestedLevels() -> Int:
                var x = 1
                def outer() -> Int:
                    def inner() -> Int:
                        x = x * 3
                        return x
                    inner()
                    return inner()
                let r = outer()
                return r * 100 + x

            def paramCapture(seed: Int) -> () -> Int:
                var s = seed
                return () => s + 1

            def recursiveLocal(n: Int) -> Int:
                def fact(k: Int) -> Int = if k <= 1 then 1 else k * fact(k - 1)
                return fact(n)

            def mapFilterFold() -> Int:
                let xs = [1, 2, 3, 4, 5]
                let k = 2
                let ys = map(xs, (x) => x * x + k)
                let zs = filter(ys, (y) => y > 6)
                return fold(zs, 0, (acc, z) => acc + z)

            def callbackMutates() -> Int:
                var calls = 0
                def tick(x: Int) -> Int:
                    calls = calls + 1
                    return x + 1
                let r = map([1, 2, 3], tick)
                return calls * 100 + fold(r, 0, (a, b) => a + b)

            def apply2(f: (Int, Int) -> Int, a: Int, b: Int) -> Int = f(a, b)
            def useApply2() -> Int = apply2((x, y) => x + y, 3, 4)
            """;

    private static VJavaCoreInterpreter program() {
        return VJavaCoreInterpreter.fromSource("clo.vjava", SOURCE);
    }

    @Test
    void mutatingUpvaluesSurviveReturnAndAreSharedBetweenClosures() {
        // inc und get gehören zu demselben Aufruf von makeCounter und teilen die Cell von 'n';
        // makeCounter ist zum Zeitpunkt der Aufrufe längst verlassen.
        VJavaCoreInterpreter in = program();
        assertEquals(12101L, in.call("clo", "independentCells"));
    }

    @Test
    void closureAndCreatingScopeShareTheSameCellInBothDirections() {
        VJavaCoreInterpreter in = program();
        assertEquals(12L, in.call("clo", "outerSeesClosureWrites"));
        assertEquals(42L, in.call("clo", "outerWritesVisibleToClosure"));
    }

    @Test
    void everyLoopIterationCreatesItsOwnCell() {
        // erste Iteration: j = 5, letzte: j = 25 — kein gemeinsamer Slot
        assertEquals(525L, program().call("clo", "perIterationCells"));
    }

    @Test
    void capturesChainThroughNestedFunctions() {
        // inner() läuft zweimal: x = 1 → 3 → 9; outer() liefert 9, das äußere x ist ebenfalls 9
        assertEquals(909L, program().call("clo", "nestedLevels"));
    }

    @Test
    void capturedParametersAndRecursiveLocalFunctionsWork() {
        VJavaCoreInterpreter in = program();
        Object f = in.call("clo", "paramCapture", 41L);
        assertEquals(42L, in.invoke(f));
        assertEquals(42L, in.invoke(f));
        assertEquals(720L, in.call("clo", "recursiveLocal", 6L));
    }

    @Test
    void higherOrderApisMapFilterFoldAcceptClosuresThatMutate() {
        VJavaCoreInterpreter in = program();
        // map → [3, 6, 11, 18, 27], filter (> 6) → [11, 18, 27], fold → 56
        assertEquals(56L, in.call("clo", "mapFilterFold"));
        // 3 Aufrufe von tick → calls = 3; r = [2, 3, 4] → 9
        assertEquals(309L, in.call("clo", "callbackMutates"));
    }

    @Test
    void functionTypesAndLambdasAreFirstClass() {
        VJavaTypeChecker.Result r = VJavaTypeChecker.checkSource("clo.vjava", SOURCE);
        assertFalse(r.hasErrors(), r.diagnostics().toString());
        assertEquals("((Int, Int) -> Int, Int, Int) -> Int", r.typeOf("clo", "apply2"));
        assertEquals("() -> Int", ((VJavaType.Fun) r.scheme("clo", "paramCapture").body()).result().toString());
        assertEquals(7L, program().call("clo", "useApply2"));
    }

    @Test
    void assigningACapturedImmutableBindingIsStillACompileError() {
        VJavaTypeChecker.Result r = VJavaTypeChecker.checkSource("c.vjava", """
                def f() -> Int:
                    let x = 1
                    def bump() -> Unit:
                        x = x + 1
                    bump()
                    return x
                """);
        assertTrue(r.has(VJavaDiagnostic.Code.IMMUTABLE_ASSIGNMENT), r.diagnostics().toString());
    }
}

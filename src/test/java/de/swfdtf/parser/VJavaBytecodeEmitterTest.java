package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.lang.invoke.MethodHandle;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #1026}: getypter AST → SSA-IR → JVM-21-Bytecode ohne {@code javac}, Verifikation und
 * Geschwindigkeit gegenüber der AST-Interpretation.
 */
class VJavaBytecodeEmitterTest {

    private static final String SOURCE = """
            module bench
            def fib(n: Int) -> Int:
                if n < 2:
                    return n
                return fib(n - 1) + fib(n - 2)
            def series(n: Int) -> Float:
                var acc = 0.0
                var i = 0
                while i < n:
                    let x = toFloat(i)
                    acc = acc + sqrt(x) * 0.5 - x / (x + 1.0)
                    i = i + 1
                return acc
            def collatz(start: Int) -> Int:
                var n = start
                var steps = 0
                while n != 1 && steps < 10000:
                    n = if n % 2 == 0 then n / 2 else 3 * n + 1
                    steps = steps + 1
                return steps
            def swap(n: Int) -> Int:
                var a = 1
                var b = 2
                var i = 0
                while i < n:
                    let t = a
                    a = b
                    b = t
                    i = i + 1
                return a * 10 + b
            def classify(x: Float, strict: Bool) -> Int:
                if x < 0.0 || (strict && x == 0.0):
                    return -1
                elif !(x > 100.0):
                    return toInt(x)
                else:
                    return 100
            def describe(n: Int) -> String = "n=" + str(n)
            """;

    private static VJavaTypeChecker.Result checked() {
        VJavaTypeChecker.Result r = VJavaTypeChecker.checkSource("bench.vjava", SOURCE);
        assertFalse(r.hasErrors(), r.diagnostics().toString());
        return r;
    }

    @Test
    void generatedClassPassesVerifierAndMatchesInterpreterSemantics() throws Throwable {
        VJavaTypeChecker.Result r = checked();
        VJavaBytecodeEmitter.Emitted emitted = VJavaBytecodeEmitter.emit(r, "bench");
        assertEquals(Optional.empty(), VJavaBytecodeEmitter.verify(emitted.className(), emitted.bytes()));
        assertTrue(emitted.functions().keySet().containsAll(
                java.util.List.of("fib", "series", "collatz", "swap", "classify")));
        assertFalse(emitted.functions().containsKey("describe"), "String-Funktion bleibt beim Interpreter");
        assertTrue(emitted.diagnostics().stream()
                .anyMatch(d -> d.code() == VJavaDiagnostic.Code.UNSUPPORTED_BYTECODE));

        Class<?> cls = emitted.define();
        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromChecked(r);
        MethodHandle fib = emitted.handle(cls, "fib");
        MethodHandle series = emitted.handle(cls, "series");
        MethodHandle collatz = emitted.handle(cls, "collatz");
        MethodHandle swap = emitted.handle(cls, "swap");
        MethodHandle classify = emitted.handle(cls, "classify");
        for (long n = 0; n <= 15; n++) {
            assertEquals(in.call("bench", "fib", n), (long) fib.invokeExact(n));
            assertEquals(in.call("bench", "swap", n), (long) swap.invokeExact(n));
            assertEquals(in.call("bench", "collatz", n + 1), (long) collatz.invokeExact(n + 1));
            assertEquals(in.call("bench", "series", n * 7), (double) series.invokeExact(n * 7));
        }
        double[] probes = {-3.5, 0.0, 42.9, 100.0, 250.0, Double.NaN};
        for (double x : probes) {
            for (boolean strict : new boolean[]{false, true}) {
                assertEquals(in.call("bench", "classify", x, strict), (long) classify.invokeExact(x, strict),
                        "classify(" + x + ", " + strict + ")");
            }
        }
    }

    @Test
    void irIsInSsaFormWithPhisForLoopCarriedVariables() {
        VJavaBytecodeEmitter.Emitted emitted = VJavaBytecodeEmitter.emit(checked(), "bench");
        VJavaSsaIr.Function swap = emitted.functions().get("swap");
        assertTrue(swap.verifySingleAssignment(), swap.dump());
        assertEquals(3, swap.livePhiCount(), swap.dump());
        assertEquals("(J)J", swap.descriptor());
        VJavaSsaIr.Function fib = emitted.functions().get("fib");
        assertEquals(0, fib.livePhiCount(), fib.dump());
        assertEquals(java.util.Set.of("fib"), fib.callees());
        for (VJavaSsaIr.Function fn : emitted.functions().values()) {
            assertTrue(fn.verifySingleAssignment(), fn.dump());
        }
    }

    @Test
    void verifierRejectsMalformedBytecode() {
        VJavaClassWriter cw = new VJavaClassWriter("vjava/gen/Broken");
        VJavaClassWriter.MethodWriter mw = cw.method(VJavaClassWriter.ACC_PUBLIC | VJavaClassWriter.ACC_STATIC,
                "bad", "()I");
        mw.op(0x09, 2);
        mw.op(0xac, -2);
        mw.maxLocals(0);
        Optional<String> error = VJavaBytecodeEmitter.verify("vjava.gen.Broken", cw.toByteArray());
        assertTrue(error.isPresent());
        assertTrue(error.get().startsWith("VerifyError"), error.get());
    }

    @Test
    void bytecodeRunsAtLeastFiveTimesFasterThanAstInterpretation() throws Throwable {
        VJavaTypeChecker.Result r = checked();
        VJavaBytecodeEmitter.Emitted emitted = VJavaBytecodeEmitter.emit(r, "bench");
        MethodHandle fib = emitted.handle(emitted.define(), "fib");
        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromChecked(r);
        long n = 22;
        long expected = 17711;
        long bestInterpreted = Long.MAX_VALUE;
        long bestCompiled = Long.MAX_VALUE;
        for (int round = 0; round < 7; round++) {
            long t0 = System.nanoTime();
            assertEquals(expected, in.call("bench", "fib", n));
            long t1 = System.nanoTime();
            assertEquals(expected, (long) fib.invokeExact(n));
            long t2 = System.nanoTime();
            bestInterpreted = Math.min(bestInterpreted, t1 - t0);
            bestCompiled = Math.min(bestCompiled, t2 - t1);
        }
        double speedup = bestInterpreted / (double) Math.max(1, bestCompiled);
        assertTrue(speedup >= 5.0, "Speedup nur " + speedup + " (AST " + bestInterpreted + " ns, Bytecode "
                + bestCompiled + " ns)");
    }
}

package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.lang.invoke.MethodHandle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #1034}: die SSA-Optimierungspipeline (Constant Folding, Copy Propagation, Dead-Code-
 * Elimination) reduziert {@code let x = 2 * 3 + 4; if false { ... }} auf die Konstante {@code 10} ohne
 * Verzweigungs-Opcode und erhält die Semantik.
 */
class VJavaSsaOptimizerTest {

    private static final String SOURCE = """
            module opt
            def folded() -> Int:
                let x = 2 * 3 + 4
                if false:
                    return 0
                return x
            def deadLoop(n: Int) -> Int:
                var acc = n
                while false:
                    acc = acc + 1
                return acc * 1 + 0
            def liveLoop(n: Int) -> Int:
                var acc = 0
                var i = 0
                while i < n:
                    let unused = i * 7 + 3
                    acc = acc + (2 * 3) + i
                    i = i + 1
                return acc
            def keepsDivision(a: Int) -> Int:
                let unused = a / 0
                return 1
            def floats(x: Float) -> Float:
                let k = sqrt(16.0) + toFloat(2 * 3)
                if 1 < 2 && !(3 > 4):
                    return x * k
                return -1.0
            def nested(a: Int, b: Int) -> Int:
                var r = 0
                if true:
                    if a < b:
                        r = a
                    else:
                        r = b
                else:
                    r = 99
                return r
            """;

    private static VJavaTypeChecker.Result checked() {
        VJavaTypeChecker.Result r = VJavaTypeChecker.checkSource("opt.vjava", SOURCE);
        assertFalse(r.hasErrors(), r.diagnostics().toString());
        return r;
    }

    private static boolean hasBranch(VJavaSsaIr.Function fn) {
        return fn.reversePostOrder().stream().anyMatch(b -> b.terminator() == VJavaSsaIr.TerminatorKind.BRANCH);
    }

    @Test
    void foldsArithmeticAndDeadBranchToConstantTen() {
        VJavaSsaIr.Function fn = VJavaBytecodeEmitter.emit(checked(), "opt").functions().get("folded");
        assertTrue(hasBranch(fn), "Ausgangs-IR enthält die Verzweigung:\n" + fn.dump());

        VJavaSsaOptimizer.Report report = VJavaSsaOptimizer.optimize(fn);

        assertTrue(report.changed());
        assertFalse(hasBranch(fn), fn.dump());
        assertEquals(1, fn.reversePostOrder().size(), fn.dump());
        VJavaSsaIr.Block only = fn.entry();
        assertEquals(VJavaSsaIr.TerminatorKind.RETURN, only.terminator());
        assertTrue(only.instructions().isEmpty(), "keine Rechen-Opcodes übrig:\n" + fn.dump());
        VJavaSsaIr.Value result = fn.resolve(only.terminatorValue());
        assertEquals(VJavaSsaIr.ValueKind.CONST, result.kind(), fn.dump());
        assertEquals(10L, result.constant());
        assertTrue(fn.verifySingleAssignment(), fn.dump());
    }

    @Test
    void deadWhileLoopAndIdentitiesCollapseToParameter() {
        VJavaSsaIr.Function fn = VJavaBytecodeEmitter.emit(checked(), "opt").functions().get("deadLoop");
        VJavaSsaOptimizer.optimize(fn);
        assertFalse(hasBranch(fn), fn.dump());
        assertEquals(0, fn.livePhiCount(), fn.dump());
        VJavaSsaIr.Value result = fn.resolve(fn.entry().terminatorValue());
        assertEquals(VJavaSsaIr.ValueKind.PARAM, result.kind(), fn.dump());
        assertTrue(fn.entry().instructions().isEmpty(), fn.dump());
    }

    @Test
    void liveLoopKeepsLoopCarriedPhisButDropsDeadComputation() {
        VJavaSsaIr.Function fn = VJavaBytecodeEmitter.emit(checked(), "opt").functions().get("liveLoop");
        int before = fn.reversePostOrder().stream().mapToInt(b -> b.instructions().size()).sum();
        VJavaSsaOptimizer.Report report = VJavaSsaOptimizer.optimize(fn);
        int after = fn.reversePostOrder().stream().mapToInt(b -> b.instructions().size()).sum();
        assertTrue(hasBranch(fn), "Schleifenbedingung bleibt:\n" + fn.dump());
        assertTrue(after < before, fn.dump());
        assertTrue(report.removedValues() >= 2, report.toString());
        assertTrue(fn.verifySingleAssignment(), fn.dump());
    }

    @Test
    void divisionByZeroIsNeverFoldedOrRemoved() throws Throwable {
        VJavaSsaIr.Function fn = VJavaBytecodeEmitter.emit(checked(), "opt").functions().get("keepsDivision");
        VJavaSsaOptimizer.optimize(fn);
        assertEquals(1, fn.entry().instructions().size(), fn.dump());

        VJavaBytecodeEmitter.Emitted emitted = VJavaBytecodeEmitter.emit(checked(), "opt", true);
        MethodHandle h = emitted.handle(emitted.define(), "keepsDivision");
        assertThrows(ArithmeticException.class, () -> {
            long ignored = (long) h.invokeExact(5L);
        });
    }

    @Test
    void optimizedBytecodeVerifiesAndMatchesUnoptimizedAndInterpreter() throws Throwable {
        VJavaTypeChecker.Result r = checked();
        VJavaBytecodeEmitter.Emitted plain = VJavaBytecodeEmitter.emit(r, "opt");
        VJavaBytecodeEmitter.Emitted opt = VJavaBytecodeEmitter.emit(r, "opt", true);
        assertEquals(java.util.Optional.empty(), VJavaBytecodeEmitter.verify(opt.className(), opt.bytes()));
        for (VJavaSsaIr.Function fn : opt.functions().values()) {
            assertTrue(fn.verifySingleAssignment(), fn.dump());
        }
        Class<?> pc = plain.define();
        Class<?> oc = opt.define();
        VJavaCoreInterpreter in = VJavaCoreInterpreter.fromChecked(r);
        assertEquals(10L, (long) opt.handle(oc, "folded").invokeExact());
        MethodHandle plainLoop = plain.handle(pc, "liveLoop");
        MethodHandle optLoop = opt.handle(oc, "liveLoop");
        MethodHandle plainDead = plain.handle(pc, "deadLoop");
        MethodHandle optDead = opt.handle(oc, "deadLoop");
        MethodHandle optNested = opt.handle(oc, "nested");
        MethodHandle optFloats = opt.handle(oc, "floats");
        for (long n = -2; n <= 40; n++) {
            assertEquals((long) plainLoop.invokeExact(n), (long) optLoop.invokeExact(n));
            assertEquals(in.call("opt", "liveLoop", n), (long) optLoop.invokeExact(n));
            assertEquals((long) plainDead.invokeExact(n), (long) optDead.invokeExact(n));
            assertEquals(in.call("opt", "nested", n, 17L), (long) optNested.invokeExact(n, 17L));
            assertEquals(in.call("opt", "floats", (double) n), (double) optFloats.invokeExact((double) n));
        }
        assertNotNull(opt.functions().get("folded"));
    }

    @Test
    void optimizationIsIdempotent() {
        for (VJavaSsaIr.Function fn : VJavaBytecodeEmitter.emit(checked(), "opt").functions().values()) {
            VJavaSsaOptimizer.optimize(fn);
            String first = fn.dump();
            assertFalse(VJavaSsaOptimizer.optimize(fn).changed(), first);
            assertEquals(first, fn.dump());
        }
    }
}

package de.swfdtf.tools;

import de.swfdtf.parser.VJavaBytecodeEmitter;
import de.swfdtf.parser.VJavaTypeChecker;
import org.junit.jupiter.api.Test;

import java.lang.invoke.MethodHandle;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5251}: Differential-Test des {@link IrInterpreter} gegen die Bytecode-Ausführung über
 * 10 000 generierte Programme ohne Abweichung. Jedes Programm wird typgeprüft, zu JVM-Bytecode übersetzt, geladen
 * und ausgeführt; dasselbe Programm wird mit {@link IrLowering} nach KIR gesenkt, mit {@link IrVerifier} geprüft und
 * mit dem {@link IrInterpreter} ausgeführt. Verglichen werden die Ergebnisse jeder Funktion für mehrere
 * Argumentbelegungen (Ganzzahlüberlauf, NaN, Unendlich und {@code -0.0} eingeschlossen).
 */
class IrInterpreterDifferentialTest {

    static final int PROGRAMS = 10_000;

    private static final long[] INTS = {0, 1, -1, 2, 7, -13, 1_000_003L, Long.MAX_VALUE, Long.MIN_VALUE};
    private static final double[] FLOATS = {0.0, -0.0, 1.5, -2.25, 100.0, 1.0e10, Double.NaN,
        Double.POSITIVE_INFINITY, 0.001};

    static Object[] arguments(List<Character> params, Random rnd) {
        Object[] args = new Object[params.size()];
        for (int i = 0; i < args.length; i++) {
            args[i] = switch (params.get(i)) {
                case 'i' -> INTS[rnd.nextInt(INTS.length)];
                case 'f' -> FLOATS[rnd.nextInt(FLOATS.length)];
                default -> rnd.nextBoolean();
            };
        }
        return args;
    }

    /** Gleichheit mit NaN == NaN und -0.0 != 0.0 (bitgenau wie im Bytecode beobachtbar). */
    static boolean same(Object a, Object b) {
        if (a instanceof Double x && b instanceof Double y) {
            return Double.compare(x, y) == 0;
        }
        return a.equals(b);
    }

    @Test
    void tenThousandGeneratedProgramsRunIdenticallyInKirAndAsBytecode() throws Throwable {
        long start = System.nanoTime();
        int compared = 0;
        int blocks = 0;
        int phis = 0;
        List<String> mismatches = new ArrayList<>();
        int accepted = 0;
        int rejected = 0;
        for (int i = 0; accepted < PROGRAMS && mismatches.size() < 5; i++) {
            KirProgramGenerator.Program p = new KirProgramGenerator(0x5251L * 31 + i).generate(i);
            VJavaTypeChecker.Result checked = VJavaTypeChecker.checkSource(p.module() + ".vjava", p.source());
            assertFalse(checked.hasErrors(), checked.diagnostics() + "\n" + p.source());
            VJavaBytecodeEmitter.Emitted emitted;
            try {
                emitted = VJavaBytecodeEmitter.emit(checked, p.module());
            } catch (IllegalArgumentException limit) {
                // der Bytecode-Emitter kennt höchstens 255 lokale Slots; zu große Programme zählen nicht mit
                assertTrue(limit.getMessage().contains("Slot"), limit.getMessage());
                rejected++;
                continue;
            }
            accepted++;
            assertEquals(p.functions().size(), emitted.functions().size(), "alle Funktionen als Bytecode\n"
                    + p.source());
            Class<?> type = emitted.define();
            KagayakiIr.Module kir = IrLowering.lower(checked, p.module());
            List<IrVerifier.Diagnostic> problems = IrVerifier.verify(kir);
            assertEquals(List.of(), problems, p.source() + "\n" + KagayakiIr.print(kir));
            for (KagayakiIr.Function f : kir.functions()) {
                blocks += f.blocks().size();
                for (KagayakiIr.Block b : f.blocks()) {
                    phis += (int) b.instructions().stream().filter(x -> x.opcode() == KagayakiIr.Opcode.PHI).count();
                }
            }
            Random rnd = KirProgramGenerator.random(i);
            for (KirProgramGenerator.Fn fn : p.functions()) {
                MethodHandle handle = emitted.handle(type, fn.name());
                for (int round = 0; round < 3; round++) {
                    Object[] args = arguments(fn.params(), rnd);
                    Object expected = handle.invokeWithArguments(args);
                    Object actual = new IrInterpreter(kir).setStepLimit(5_000_000L).call(fn.name(), args);
                    compared++;
                    if (!same(expected, actual)) {
                        mismatches.add(p.module() + "." + fn.name() + java.util.Arrays.toString(args) + ": Bytecode "
                                + expected + " ≠ KIR " + actual + "\n" + p.source());
                    }
                }
            }
        }
        long ms = (System.nanoTime() - start) / 1_000_000L;
        System.out.println("IrInterpreter-Differential: " + accepted + " Programme (" + rejected
                + " wegen Slot-Limit des Emitters verworfen), " + compared + " Vergleiche, " + blocks + " Blöcke, "
                + phis + " Phis, " + ms + " ms");
        assertEquals(PROGRAMS, accepted);
        assertTrue(rejected < PROGRAMS / 50, "zu viele verworfene Programme: " + rejected);
        assertEquals(List.of(), mismatches);
        assertTrue(compared >= PROGRAMS * 3, "Vergleiche: " + compared);
        assertTrue(phis > PROGRAMS, "Programme enthalten echten Kontrollfluss mit Phis: " + phis);
    }

    @Test
    void interpreterReportsRuntimeErrorsAndHonoursLimits() {
        KagayakiIr.Module kir = IrLowering.lowerSource("e.vjava", """
                module e
                def div(a: Int, b: Int) -> Int = a / b
                def rem(a: Int, b: Int) -> Int = a % b
                def spin() -> Int:
                    var i = 0
                    while true:
                        i = i + 1
                    return i
                def deep(n: Int) -> Int = if n == 0 then 0 else 1 + deep(n - 1)
                """);
        IrInterpreter ir = new IrInterpreter(kir);
        assertEquals(3L, ir.call("div", 7L, 2L));
        assertEquals(Long.MIN_VALUE, ir.call("div", Long.MIN_VALUE, -1L));
        assertThrows(IrInterpreter.IrExecutionException.class, () -> ir.call("div", 1L, 0L));
        assertThrows(IrInterpreter.IrExecutionException.class, () -> ir.call("rem", 1L, 0L));
        assertThrows(IrInterpreter.IrExecutionException.class,
                () -> new IrInterpreter(kir).setStepLimit(10_000).call("spin"));
        assertEquals(500L, new IrInterpreter(kir).call("deep", 500L));
        assertThrows(IrInterpreter.IrExecutionException.class,
                () -> new IrInterpreter(kir).setMaxDepth(100).call("deep", 500L));
        assertEquals(40_000L, new IrInterpreter(kir).setMaxDepth(50_000).call("deep", 40_000L));
    }

    @Test
    void constantEvaluationForToolsFoldsPureFunctions() {
        KagayakiIr.Module kir = IrLowering.lowerSource("c.vjava", """
                module c
                def fib(n: Int) -> Int = if n < 2 then n else fib(n - 1) + fib(n - 2)
                def area(r: Float) -> Float = 3.0 * r * r
                """);
        assertEquals(6765L, IrInterpreter.evaluate(kir, "fib", 20L));
        assertEquals(12.0, IrInterpreter.evaluate(kir, "area", 2.0));
    }
}

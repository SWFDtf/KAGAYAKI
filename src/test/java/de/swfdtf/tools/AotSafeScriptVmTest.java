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
 * Akzeptanztest für {@code #5548}: {@link AotSafeScriptVm} führt vJava ohne Klassenerzeugung aus und liefert dieselben
 * Ergebnisse wie der Bytecode-Pfad. Der Vergleich läuft über generierte Programme aus demselben Korpus wie
 * {@link IrInterpreterDifferentialTest}; die volle {@code .vjava}-Skriptsuite des {@code ScriptRuntime} läuft nicht
 * in diesem Modus.
 */
class AotSafeScriptVmTest {

    /** Anzahl der verglichenen Programme (Teilmenge des Korpus aus {@link IrInterpreterDifferentialTest}). */
    static final int PROGRAMS = 1_000;

    @Test
    void interpreterModeAddsAndReportsErrorsWithoutBytecode() {
        AotSafeScriptVm vm = AotSafeScriptVm.fromSource("calc.vjava", """
                module calc
                def add(a: Int, b: Int) -> Int = a + b
                def div(a: Int, b: Int) -> Int = a / b
                """);
        assertEquals(5L, vm.call("add", 2L, 3L));
        assertThrows(IrInterpreter.IrExecutionException.class, () -> vm.call("div", 1L, 0L));
    }

    @Test
    void generatedCorpusRunsIdenticallyInInterpreterModeAndAsBytecode() throws Throwable {
        List<String> mismatches = new ArrayList<>();
        int accepted = 0;
        int compared = 0;
        for (int i = 0; accepted < PROGRAMS && mismatches.size() < 5; i++) {
            KirProgramGenerator.Program p = new KirProgramGenerator(0x5548L * 31 + i).generate(i);
            VJavaTypeChecker.Result checked = VJavaTypeChecker.checkSource(p.module() + ".vjava", p.source());
            assertFalse(checked.hasErrors(), checked.diagnostics() + "\n" + p.source());
            VJavaBytecodeEmitter.Emitted emitted;
            try {
                emitted = VJavaBytecodeEmitter.emit(checked, p.module());
            } catch (IllegalArgumentException limit) {
                assertTrue(limit.getMessage().contains("Slot"), limit.getMessage());
                continue;
            }
            accepted++;
            Class<?> type = emitted.define();
            AotSafeScriptVm vm = AotSafeScriptVm.fromSource(p.module() + ".vjava", p.source());
            Random rnd = KirProgramGenerator.random(i);
            for (KirProgramGenerator.Fn fn : p.functions()) {
                MethodHandle handle = emitted.handle(type, fn.name());
                for (int round = 0; round < 3; round++) {
                    Object[] args = IrInterpreterDifferentialTest.arguments(fn.params(), rnd);
                    Object expected = handle.invokeWithArguments(args);
                    Object actual = vm.call(fn.name(), args);
                    compared++;
                    if (!IrInterpreterDifferentialTest.same(expected, actual)) {
                        mismatches.add(p.module() + "." + fn.name() + java.util.Arrays.toString(args)
                                + ": Bytecode " + expected + " ≠ VM " + actual + "\n" + p.source());
                    }
                }
            }
        }
        assertEquals(PROGRAMS, accepted);
        assertEquals(List.of(), mismatches);
        assertTrue(compared >= PROGRAMS * 3, "Vergleiche: " + compared);
    }
}

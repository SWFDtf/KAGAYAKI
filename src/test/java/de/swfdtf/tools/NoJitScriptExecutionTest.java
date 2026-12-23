package de.swfdtf.tools;

import de.swfdtf.core.DynamicCodegenPolicy;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

/**
 * Akzeptanztest für {@code #5522} (Skriptpfad): {@link AotSafeScriptVm} führt vJava im simulierten No-JIT-Modus aus,
 * ohne Klassen zu erzeugen. Der Start der vollständigen Engine im No-JIT-Modus ist damit nicht belegt.
 */
class NoJitScriptExecutionTest {

    @Test
    void aotScriptRunsWithoutDynamicCodegenInNoJitMode() {
        AotSafeScriptVm vm = AotSafeScriptVm.fromSource("calc.vjava", """
                module calc
                def add(a: Int, b: Int) -> Int = a + b
                """);
        try (DynamicCodegenPolicy.Scope ignored = DynamicCodegenPolicy.simulateNoJit()) {
            assertEquals(7L, vm.call("add", 3L, 4L));
        }
        assertFalse(DynamicCodegenPolicy.isNoJit());
    }
}

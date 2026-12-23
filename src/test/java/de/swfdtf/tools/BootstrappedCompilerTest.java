package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link BootstrappedCompiler} ({@code #5415}). */
class BootstrappedCompilerTest {

    @Test
    void stageTwoAndStageThreeProduceBitIdenticalOutput() {
        String source = BootstrappedCompiler.source();
        BootstrappedCompiler.Bootstrap result = BootstrappedCompiler.bootstrap(source);
        assertTrue(result.reproducible());
        assertEquals(result.stage1(), result.stage2());
        assertNotEquals(source, result.stage2());
        assertFalse(result.stage2().contains("#"));
        assertTrue(result.stage2().startsWith("module boot\n"), result.stage2());
        assertTrue(result.stage2().contains("\n    if n == 0:\n        return out\n"));
    }

    @Test
    void keepsStringsAndOperatorsAndStripsCommentsAndBlankLines() {
        BootstrappedCompiler compiler = new BootstrappedCompiler(BootstrappedCompiler.source());
        assertEquals("def f(a: Int) -> Int:\n    return a / 2\ndef s() = \"# // \\\"  x\"\n", compiler.compile(
                "# Kopf\ndef  f(a: Int)  -> Int:   // Ende\n\n    return a / 2   # x\ndef s() = \"# // \\\"  x\""));
    }
}

package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #1130}: {@code (x + 0) * 1 - x} wird im SSA-IR zur Konstanten {@code 0} gefaltet.
 * Für {@code Float} bleibt {@code x - x} unangetastet, weil NaN und Infinity die Identität brechen.
 */
class VJavaSsaIdentityFoldTest {

    private static final String SOURCE = """
            module ident
            def zero(x: Int) -> Int:
                return (x + 0) * 1 - x
            def floatSelf(x: Float) -> Float:
                return x - x
            """;

    @Test
    void integerSelfSubtractionFoldsToConstantZeroAfterIdentities() {
        VJavaTypeChecker.Result checked = VJavaTypeChecker.checkSource("ident.vjava", SOURCE);
        assertFalse(checked.hasErrors(), checked.diagnostics().toString());
        VJavaSsaIr.Function fn = VJavaBytecodeEmitter.emit(checked, "ident").functions().get("zero");

        VJavaSsaOptimizer.optimize(fn);

        assertEquals(VJavaSsaIr.TerminatorKind.RETURN, fn.entry().terminator(), fn.dump());
        assertTrue(fn.entry().instructions().isEmpty(), fn.dump());
        VJavaSsaIr.Value result = fn.resolve(fn.entry().terminatorValue());
        assertEquals(VJavaSsaIr.ValueKind.CONST, result.kind(), fn.dump());
        assertEquals(0L, result.constant());
        assertTrue(fn.verifySingleAssignment(), fn.dump());
    }

    @Test
    void floatSelfSubtractionIsNotFolded() {
        VJavaTypeChecker.Result checked = VJavaTypeChecker.checkSource("ident.vjava", SOURCE);
        assertFalse(checked.hasErrors(), checked.diagnostics().toString());
        VJavaSsaIr.Function fn = VJavaBytecodeEmitter.emit(checked, "ident").functions().get("floatSelf");

        VJavaSsaOptimizer.optimize(fn);

        VJavaSsaIr.Value result = fn.resolve(fn.entry().terminatorValue());
        assertFalse(result.kind() == VJavaSsaIr.ValueKind.CONST, fn.dump());
    }
}

package de.swfdtf.parser;

import de.swfdtf.core.DynamicCodegenPolicy;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Akzeptanztest für {@code #5522}: im No-JIT-Modus lehnen In-Memory-Java-Compiler und Bytecode-Definition die
 * Codegenerierung ab; außerhalb des Modus bleibt sie unverändert erlaubt.
 */
class NoJitCodegenRefusalTest {

    private static final String MODULE = "calc";
    private static final String SOURCE = """
            module calc
            def add(a: Int, b: Int) -> Int = a + b
            """;

    @Test
    void javaBlockCompilerRefusesCompilationInNoJitMode() {
        JavaBlockCompiler compiler = new JavaBlockCompiler();
        List<VJavaAst.JavaBlockNode> blocks =
                List.of(new VJavaAst.JavaBlockNode("b1", "block", "int x = 1;", "t.vjava", 1));
        try (DynamicCodegenPolicy.Scope ignored = DynamicCodegenPolicy.simulateNoJit()) {
            assertThrows(IllegalStateException.class, () -> compiler.compile(blocks, Path.of("unused")));
        }
        assertFalse(DynamicCodegenPolicy.isNoJit());
    }

    @Test
    void bytecodeDefinitionIsRefusedInNoJitModeAndAllowedAfterwards() {
        VJavaTypeChecker.Result checked = VJavaTypeChecker.checkSource(MODULE + ".vjava", SOURCE);
        assertFalse(checked.hasErrors(), checked.diagnostics().toString());
        VJavaBytecodeEmitter.Emitted emitted = VJavaBytecodeEmitter.emit(checked, MODULE);
        try (DynamicCodegenPolicy.Scope ignored = DynamicCodegenPolicy.simulateNoJit()) {
            assertThrows(IllegalStateException.class, emitted::define);
        }
        assertDoesNotThrow(emitted::define);
    }
}

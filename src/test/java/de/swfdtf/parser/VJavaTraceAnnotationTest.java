package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #1170}: im Release-Profil ohne Trace-Flag entfernt der Übersetzer den
 * {@code @trace}-Aufruf vollständig (Bytecode identisch zur Variante ohne Annotation). Mit Trace-Flag liefert
 * der Aufruf ein strukturiertes JSON-Ereignis mit dem Funktionsnamen.
 */
class VJavaTraceAnnotationTest {

    private static final String WITH_TRACE = "module tr\n@trace\ndef f(x: Int) -> Int:\n    return x + 1\n";
    private static final String WITHOUT_TRACE = "module tr\n\ndef f(x: Int) -> Int:\n    return x + 1\n";

    private static VJavaTypeChecker.Result check(String src) {
        VJavaTypeChecker.Result checked = VJavaTypeChecker.checkSource("tr.vjava", src);
        assertFalse(checked.hasErrors(), checked.diagnostics().toString());
        return checked;
    }

    @Test
    void releaseBuildWithoutTraceFlagRemovesTraceCallsCompletely() {
        byte[] annotated = VJavaBytecodeEmitter.emit(check(WITH_TRACE), "tr", false, false).bytes();
        byte[] plain = VJavaBytecodeEmitter.emit(check(WITHOUT_TRACE), "tr", false, false).bytes();

        assertArrayEquals(plain, annotated);
        assertFalse(new String(annotated, StandardCharsets.ISO_8859_1).contains("VJavaTraceHooks"));
    }

    @Test
    void traceFlagEmitsStructuredEnterEventWithFunctionName() throws Exception {
        VJavaReloadLoader.Reloaded loaded = VJavaReloadLoader.reload(check(WITH_TRACE), "tr", true);

        Object result = loaded.type().getMethod("f", long.class).invoke(null, 2L);

        assertEquals(3L, result);
        List<String> events = VJavaTraceHooks.drain();
        assertEquals(List.of("{\"event\":\"enter\",\"function\":\"f\"}"), events);
        assertTrue(VJavaTraceHooks.drain().isEmpty());
    }
}

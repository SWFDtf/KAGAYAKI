package de.swfdtf.lsp;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die datenflussbasierten Diagnosen ({@code #5316}): immer wahre Bedingungen werden mit Hinweis gemeldet,
 * variable Bedingungen nicht, tote Zuweisungen werden erkannt.
 */
class DataflowDiagnosticsTest {

    private static final String SOURCE = """
            module dfx
            def pick(a: Int) -> Int:
                if 1 < 2:
                    return a
                else:
                    return 0
            def variable(a: Int) -> Int:
                if a < 2:
                    return a
                else:
                    return 0
            def unused(a: Int) -> Int:
                let t = a * 3
                return a
            def used(a: Int) -> Int:
                let t = a * 3
                return t
            """;

    @Test
    void alwaysTrueConditionIsReportedWithHint() {
        List<DataflowDiagnostics.Finding> findings = DataflowDiagnostics.analyze("dfx.vjava", SOURCE);

        List<DataflowDiagnostics.Finding> constant = findings.stream()
                .filter(f -> f.code().equals(DataflowDiagnostics.CODE_CONSTANT_CONDITION)).toList();
        assertEquals(1, constant.size(), findings.toString());
        assertEquals(lineOf("if 1 < 2:"), constant.get(0).line());
        assertTrue(constant.get(0).message().contains("immer wahr"), constant.get(0).message());
        assertTrue(constant.get(0).message().contains("unerreichbar"), constant.get(0).message());
    }

    @Test
    void variableConditionIsNotReportedAsConstant() {
        List<DataflowDiagnostics.Finding> findings = DataflowDiagnostics.analyze("dfx.vjava", SOURCE);

        assertTrue(findings.stream().noneMatch(f -> f.line() == lineOf("if a < 2:")), findings.toString());
    }

    @Test
    void unusedPureValueIsReportedAsDeadAssignment() {
        List<DataflowDiagnostics.Finding> findings = DataflowDiagnostics.analyze("dfx.vjava", SOURCE);

        List<DataflowDiagnostics.Finding> dead = findings.stream()
                .filter(f -> f.code().equals(DataflowDiagnostics.CODE_DEAD_VALUE)).toList();
        assertEquals(1, dead.size(), findings.toString());
        assertEquals(lineOf("let t = a * 3"), dead.get(0).line());
    }

    private static int lineOf(String text) {
        return lineOf(text, 0);
    }

    /** 1-basierte Zeile des n-ten Vorkommens (0-basiert) im Testquelltext. */
    private static int lineOf(String text, int occurrence) {
        String[] lines = SOURCE.split("\n");
        int seen = 0;
        for (int i = 0; i < lines.length; i++) {
            if (lines[i].contains(text)) {
                if (seen == occurrence) {
                    return i + 1;
                }
                seen++;
            }
        }
        throw new AssertionError("Zeile nicht gefunden: " + text);
    }
}

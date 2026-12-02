package de.swfdtf.parser;

import de.swfdtf.parser.RecoveryStrategy.Diagnostic;
import de.swfdtf.parser.RecoveryStrategy.Kind;
import de.swfdtf.parser.RecoveryStrategy.Result;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5247}: Eine fehlende schließende Klammer erzeugt genau eine Diagnose statt
 * Folgefehlern; der reparierte Text parst ohne Fehler im {@link VJavaCstParser}.
 */
class RecoveryStrategyTest {

    private static final String CORE = """
            module demo
            def total(a: Int, b: Int) -> Int:
                let sum = add(a, (b * 2)
                if sum > 10:
                    return clamp(sum, 0, 10)
                return sum
            def other(x: Int) -> Int:
                let y = mul(x, 3)
                return y
            """;

    private static int rawErrors(String src) {
        return VJavaCstParser.parse(src).errors().size();
    }

    @Test
    void missingClosingParenthesisYieldsExactlyOneDiagnosticAndRepairsCleanly() {
        Result r = RecoveryStrategy.recover(CORE);

        assertEquals(1, r.diagnostics().size(), r.diagnostics().toString());
        Diagnostic d = r.diagnostics().get(0);
        assertEquals(Kind.MISSING_CLOSING_DELIMITER, d.kind());
        assertEquals(2, d.line(), "Zeile der öffnenden Klammer von add(");
        assertEquals(1, r.edits().size());
        assertEquals(CORE.replace("(b * 2)\n", "(b * 2))\n"), r.repaired());
        assertEquals(0, rawErrors(r.repaired()), "repariert parst ohne Fehler");
        assertTrue(rawErrors(CORE) >= 1, "Ausgangstext hat Parserfehler");
    }

    @Test
    void errorsDoNotLeakIntoFollowingStatementsOrBlocks() {
        StringBuilder src = new StringBuilder("module demo\ndef f(a: Int) -> Int:\n    let q = g(a\n");
        for (int i = 0; i < 40; i++) {
            src.append("    let v").append(i).append(" = h(").append(i).append(")\n");
        }
        src.append("    return q\n");
        Result r = RecoveryStrategy.recover(src.toString());
        assertEquals(1, r.diagnostics().size());
        assertEquals(2, r.diagnostics().get(0).line());
        assertEquals(0, rawErrors(r.repaired()));
    }

    @Test
    void closerIsInsertedBeforeTheBlockColon() {
        String src = "def f(a: Int) -> Int:\n    if (a > 1 && (a < 5):\n        return 1\n    return 0\n";
        Result r = RecoveryStrategy.recover(src);
        assertEquals(1, r.diagnostics().size());
        assertEquals("def f(a: Int) -> Int:\n    if (a > 1 && (a < 5)):\n        return 1\n    return 0\n",
                r.repaired());
        assertEquals(0, rawErrors(r.repaired()));
    }

    @Test
    void missingColonIsInsertedForBlockHeaders() {
        String src = "label start\n    jump ende\nlabel ende:\n    return\n";
        Result r = RecoveryStrategy.recover(src);
        assertEquals(List.of(Kind.MISSING_COLON), r.diagnostics().stream().map(Diagnostic::kind).toList());
        assertEquals("label start:\n    jump ende\nlabel ende:\n    return\n", r.repaired());
        assertEquals(0, rawErrors(r.repaired()));

        String both = "def f(a: Int) -> Int:\n    if g(a\n        return 1\n    return 0\n";
        Result b = RecoveryStrategy.recover(both);
        assertEquals(2, b.diagnostics().size());
        assertEquals("def f(a: Int) -> Int:\n    if g(a):\n        return 1\n    return 0\n", b.repaired());
        assertEquals(0, rawErrors(b.repaired()));
    }

    @Test
    void nestedMismatchClosesInnerDelimitersFirst() {
        String src = "def f() -> Int:\n    let a = g(h([1, 2), 3)\n    return a\n";
        Result r = RecoveryStrategy.recover(src);
        assertEquals(1, r.diagnostics().size(), r.diagnostics().toString());
        assertEquals("def f() -> Int:\n    let a = g(h([1, 2]), 3)\n    return a\n", r.repaired());
        assertEquals(0, rawErrors(r.repaired()));
    }

    @Test
    void strayClosingDelimiterIsDroppedWithOneDiagnostic() {
        String src = "def f() -> Int:\n    let a = g(1))\n    return a\n";
        Result r = RecoveryStrategy.recover(src);
        assertEquals(1, r.diagnostics().size());
        assertEquals(Kind.UNEXPECTED_CLOSING_DELIMITER, r.diagnostics().get(0).kind());
        assertEquals("def f() -> Int:\n    let a = g(1)\n    return a\n", r.repaired());
    }

    @Test
    void unterminatedStringIsReportedOnceAndSkippedToTheStatementEnd() {
        String src = "label start:\n    \"offen (\n    jump ende(\nlabel ende:\n    return\n";
        Result r = RecoveryStrategy.recover(src);
        assertEquals(List.of(Kind.UNTERMINATED_STRING, Kind.MISSING_CLOSING_DELIMITER),
                r.diagnostics().stream().map(Diagnostic::kind).toList());
        assertEquals(1, r.diagnostics().get(0).line());
        assertEquals(2, r.diagnostics().get(1).line(), "die Folgeanweisung wird unabhängig analysiert");
    }

    @Test
    void independentErrorsAreReportedIndependentlyAndCleanSourceIsUntouched() {
        String two = "def f(a: Int) -> Int:\n    let x = g(a\n    let y = h(a\n    return x\n";
        Result r = RecoveryStrategy.recover(two);
        assertEquals(2, r.diagnostics().size());
        assertEquals(List.of(1, 2), r.diagnostics().stream().map(Diagnostic::line).toList());
        assertEquals(0, rawErrors(r.repaired()));

        Result clean = RecoveryStrategy.recover(CORE.replace("(b * 2)\n", "(b * 2))\n"));
        assertTrue(clean.clean());
        assertEquals(CORE.replace("(b * 2)\n", "(b * 2))\n"), clean.repaired());
    }

    @Test
    void validSourcesAreLeftUntouched() throws IOException {
        for (String program : VJavaCstParserTest.CORE_PROGRAMS) {
            assertTrue(RecoveryStrategy.recover(program).clean(), program);
        }
        List<Path> files;
        try (Stream<Path> walk = Files.walk(Path.of("demo"))) {
            files = walk.filter(p -> p.toString().endsWith(".vjava")).toList();
        }
        assertTrue(files.size() > 5, "Demo-Skripte gefunden");
        for (Path f : files) {
            String src = Files.readString(f);
            if (VJavaCstParser.parse(src).errors().isEmpty()) {
                Result r = RecoveryStrategy.recover(src);
                assertTrue(r.clean(), f + ": " + r.diagnostics());
                assertEquals(src, r.repaired());
            }
        }
    }
}

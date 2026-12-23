package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Akzeptanztest für {@code #1202} (Teil 1): Die Indexgrenzen-Obligation wird von einem SMT-Solver (z3) als beweisbar
 * oder mit Gegenbeispiel bewertet.
 */
class SmtBoundsObligationTest {

    private static File findZ3() {
        for (String candidate : List.of("/opt/homebrew/bin/z3", "/usr/local/bin/z3", "/usr/bin/z3")) {
            File file = new File(candidate);
            if (file.canExecute()) {
                return file;
            }
        }
        return null;
    }

    private static String solve(File z3, String script) throws Exception {
        Process process = new ProcessBuilder(z3.getAbsolutePath(), "-in", "-smt2").redirectErrorStream(true).start();
        process.getOutputStream().write(script.getBytes(StandardCharsets.UTF_8));
        process.getOutputStream().close();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(process.waitFor(60, TimeUnit.SECONDS), "z3 antwortet nicht");
        return output;
    }

    @Test
    void loopOverFullArrayRangeIsProvenInBounds() throws Exception {
        File z3 = findZ3();
        assumeTrue(z3 != null, "z3 nicht installiert");
        String script = SmtBoundsObligation.script(List.of("(declare-const n Int)"), List.of(),
                "0", "n", "n");
        assertTrue(script.contains("(set-logic QF_LIA)"), script);
        assertEquals(SmtBoundsObligation.Verdict.PROVEN, SmtBoundsObligation.verdictOf(solve(z3, script)));
    }

    @Test
    void loopWithAssumptionIsProvenWhenUpperBoundStaysBelowLength() throws Exception {
        File z3 = findZ3();
        assumeTrue(z3 != null, "z3 nicht installiert");
        String script = SmtBoundsObligation.script(
                List.of("(declare-const len Int)"), List.of("(> len 0)"), "0", "(- len 1)", "len");
        assertEquals(SmtBoundsObligation.Verdict.PROVEN, SmtBoundsObligation.verdictOf(solve(z3, script)));
    }

    @Test
    void overshootingUpperBoundYieldsCounterexample() throws Exception {
        File z3 = findZ3();
        assumeTrue(z3 != null, "z3 nicht installiert");
        String script = SmtBoundsObligation.script(
                List.of("(declare-const n Int)"), List.of("(>= n 0)"), "0", "(+ n 1)", "n");
        String output = solve(z3, script);
        assertEquals(SmtBoundsObligation.Verdict.COUNTEREXAMPLE, SmtBoundsObligation.verdictOf(output), output);
        assertTrue(output.contains("(get-model)") || output.contains("define-fun"), output);
    }

    @Test
    void unrecognizedSolverOutputIsUnknown() {
        assertEquals(SmtBoundsObligation.Verdict.UNKNOWN,
                SmtBoundsObligation.verdictOf("(error \"syntax\")\n"));
        assertEquals(SmtBoundsObligation.Verdict.PROVEN, SmtBoundsObligation.verdictOf("\nunsat\n"));
    }
}

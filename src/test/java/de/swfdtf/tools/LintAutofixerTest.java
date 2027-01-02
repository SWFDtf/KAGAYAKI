package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@link LintAutofixer} ({@code #5312}): {@code vjlint --fix} wendet sichere Korrekturen
 * projektweit an; ein erneuter Lauf meldet keine automatisch behebbaren Fehler mehr.
 */
class LintAutofixerTest {

    @Test
    void vjlintFixEliminatesAllAutoFixableErrorsProjectWideAndIsIdempotent(@TempDir Path projectDir)
            throws IOException {
        Files.createDirectories(projectDir.resolve("chapters"));

        Files.writeString(projectDir.resolve("main.vjava"), """
                label start:
                    held "Auf geht's!"
                    on_collide player goal jump sieg_label
                    after 2.0 jump zeit_abgelaufen
                    menu:
                        "Pfad A" -> pfad_a
                        "Kapitel 2" -> kapitel_zwei
                    return
                """, StandardCharsets.UTF_8);

        Files.writeString(projectDir.resolve("chapters/part2.vjava"), """
                label kapitel_zwei:
                    begleiter "Weiter geht es."
                    call nebenquest
                    jump fehlendes_ende
                """, StandardCharsets.UTF_8);

        List<VJavaDiagnostic> before = VJavaLintEngine.run(projectDir);
        List<VJavaDiagnostic> fixableBefore = before.stream().filter(LintAutofixer::isAutoFixable).toList();
        assertTrue(fixableBefore.size() >= 7,
                "Mehrere automatisch behebbare Fehler erwartet: " + fixableBefore);

        ByteArrayOutputStream outBuf = new ByteArrayOutputStream();
        ByteArrayOutputStream errBuf = new ByteArrayOutputStream();
        int exit = LintAutofixer.runCli(new String[] {"--fix", projectDir.toString()},
                new PrintStream(outBuf, true, StandardCharsets.UTF_8),
                new PrintStream(errBuf, true, StandardCharsets.UTF_8));

        assertEquals(0, exit, "Nach --fix dürfen keine Fehler mehr verbleiben:\n"
                + outBuf.toString(StandardCharsets.UTF_8) + errBuf.toString(StandardCharsets.UTF_8));

        List<VJavaDiagnostic> after = VJavaLintEngine.run(projectDir);
        List<VJavaDiagnostic> remainingFixable = after.stream().filter(LintAutofixer::isAutoFixable).toList();
        assertTrue(remainingFixable.isEmpty(),
                "Erneuter Lauf darf keine automatisch behebbaren Fehler melden: " + remainingFixable);

        // Zweiter --fix-Lauf ist idempotent.
        LintAutofixer.FixResult second = LintAutofixer.fixProject(projectDir);
        assertEquals(0, second.appliedFixes());
        assertTrue(second.modifiedFiles().isEmpty());
        assertTrue(second.remainingAutoFixable().isEmpty());
    }

    @Test
    void studioCliRunnerSupportsVjlintFixCommand(@TempDir Path projectDir) throws IOException {
        Files.writeString(projectDir.resolve("main.vjava"), """
                label start:
                    erzaehler "Hallo"
                    jump ziel
                """, StandardCharsets.UTF_8);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int code = StudioCliRunner.run(new String[] {"vjlint", "--fix", projectDir.toString()},
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));

        assertEquals(0, code, err.toString(StandardCharsets.UTF_8));
        assertFalse(out.toString(StandardCharsets.UTF_8).isBlank());
        List<VJavaDiagnostic> remaining = VJavaLintEngine.run(projectDir).stream()
                .filter(LintAutofixer::isAutoFixable).toList();
        assertTrue(remaining.isEmpty(), remaining.toString());
    }
}

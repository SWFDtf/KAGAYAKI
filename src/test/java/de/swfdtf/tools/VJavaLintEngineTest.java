package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link VJavaLintEngine} (Ziel #5311): Schweregrade, Konfiguration und Unterdrückung per Kommentar. */
class VJavaLintEngineTest {

    private static final String WITH_ALLOW = """
            define hero = Character("Held")
            // vjlint:allow(unused)
            define ghost = Character("Geist")
            label start:
                "Hallo"
            """;

    private static final String WITHOUT_ALLOW = """
            define hero = Character("Held")
            define ghost = Character("Geist")
            label start:
                "Hallo"
            """;

    @Test
    void allowCommentSuppressesOnlyTheAffectedDiagnostic(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), WITH_ALLOW, StandardCharsets.UTF_8);

        List<VJavaDiagnostic> unused = unusedCharacters(VJavaLintEngine.run(dir));

        assertEquals(1, unused.size());
        assertEquals(1, unused.get(0).span().startLine());
    }

    @Test
    void withoutAllowCommentBothUnusedCharactersAreReported(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), WITHOUT_ALLOW, StandardCharsets.UTF_8);

        assertEquals(2, unusedCharacters(VJavaLintEngine.run(dir)).size());
    }

    @Test
    void allowAcceptsDiagnosticCodeAsWell(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"),
                WITH_ALLOW.replace("allow(unused)", "allow(VJ0042)"), StandardCharsets.UTF_8);

        assertEquals(1, unusedCharacters(VJavaLintEngine.run(dir)).size());
    }

    @Test
    void configCanTurnRuleOff(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), WITHOUT_ALLOW, StandardCharsets.UTF_8);
        Files.writeString(dir.resolve(VJavaLintEngine.CONFIG_FILE), "[rules]\nunused = \"off\"\n",
                StandardCharsets.UTF_8);

        assertTrue(unusedCharacters(VJavaLintEngine.run(dir)).isEmpty());
    }

    @Test
    void configOverridesSeverityByLintCode(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), WITHOUT_ALLOW, StandardCharsets.UTF_8);
        Files.writeString(dir.resolve(VJavaLintEngine.CONFIG_FILE), "[rules]\nUNUSED_CHARACTER = \"error\"\n",
                StandardCharsets.UTF_8);

        List<VJavaDiagnostic> unused = unusedCharacters(VJavaLintEngine.run(dir));

        assertEquals(2, unused.size());
        assertTrue(unused.stream().allMatch(d -> d.severity() == VJavaLinter.Severity.ERROR));
    }

    @Test
    void configParseReadsRulesAndRejectsBadValuesWithLine() {
        VJavaLintEngine.Config config = VJavaLintEngine.Config.parse("""
                # Projektregeln
                [rules]
                unused = "warning"
                missing-jump-target = "off"
                """);

        assertEquals(VJavaLinter.Severity.WARNING, config.severities().get("unused"));
        assertTrue(config.disabledRules().contains("missing-jump-target"));

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> VJavaLintEngine.Config.parse("[rules]\nunused = \"laut\"\n"));
        assertTrue(error.getMessage().contains("Zeile 2"), error.getMessage());
    }

    @Test
    void customRuleRunsAndCanBeSuppressedOnItsOwnLine(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"),
                "// vjlint:allow(custom-rule)\nlabel start:\n    \"Hallo\"\n", StandardCharsets.UTF_8);
        VJavaLintEngine.LintRule custom = root -> List.of(new VJavaDiagnostic("VJX001", "custom-rule",
                VJavaLinter.Severity.WARNING, "Eigene Regel", "main.vjava", VJavaDiagnostic.Span.line(1),
                List.of(), List.of()));

        List<VJavaDiagnostic> found = VJavaLintEngine.run(dir, VJavaLintEngine.Config.DEFAULT, List.of(custom));

        assertTrue(found.isEmpty());
    }

    @Test
    void customRuleIsReportedWithoutSuppression(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    \"Hallo\"\n", StandardCharsets.UTF_8);
        VJavaLintEngine.LintRule custom = root -> List.of(new VJavaDiagnostic("VJX001", "custom-rule",
                VJavaLinter.Severity.INFO, "Eigene Regel", "main.vjava", VJavaDiagnostic.Span.line(1),
                List.of(), List.of()));

        List<VJavaDiagnostic> found = VJavaLintEngine.run(dir, VJavaLintEngine.Config.DEFAULT, List.of(custom));

        assertEquals(1, found.size());
        assertEquals("custom-rule", found.get(0).ruleId());
    }

    private static List<VJavaDiagnostic> unusedCharacters(List<VJavaDiagnostic> all) {
        return all.stream().filter(d -> "VJ0042".equals(d.code())).toList();
    }
}

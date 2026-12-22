package de.swfdtf.lsp;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5268}: Ein fehlender Platzhalter {@code {name}} in der Übersetzung wird gemeldet. Markup
 * wie {@code {b}} zählt nicht als Platzhalter.
 */
class LocalizationLinterTest {

    private static final String MAIN = """
            label start:
                "Willkommen, {name}!"
                "Ende"
            """;

    private static final String ENGLISH = """
            translate english strings:
                old "Willkommen, {name}!"
                new "Welcome!"
                old "Nie benutzt"
                new "Never used"
            """;

    private static final String GERMAN = """
            translate german strings:
                old "Willkommen, {name}!"
                new "Willkommen, {name}!"
                old "Ende"
                new "Ende"
            """;

    @Test
    void missingPlaceholderInTranslationIsReported() {
        List<LocalizationLinter.Finding> found = LocalizationLinter.lint(
                Map.of("main.vjava", MAIN, "tl/english.vjava", ENGLISH, "tl/german.vjava", GERMAN));
        LocalizationLinter.Finding placeholder = found.stream()
                .filter(f -> f.code().equals(LocalizationLinter.PLACEHOLDER)).findFirst().orElseThrow();
        assertEquals("tl/english.vjava", placeholder.file());
        assertEquals(2, placeholder.line(), "Zeile des old-Eintrags");
        assertTrue(placeholder.message().contains("{name}"), placeholder.message());
    }

    @Test
    void missingKeyUnusedKeyAndDiagnosticsArePublished() {
        Map<String, String> files = Map.of("main.vjava", MAIN, "tl/english.vjava", ENGLISH,
                "tl/german.vjava", GERMAN);
        List<LocalizationLinter.Finding> found = LocalizationLinter.lint(files);
        assertTrue(found.stream().anyMatch(f -> f.code().equals(LocalizationLinter.MISSING_KEY)
                && f.message().contains("Ende") && f.message().contains("english")), found.toString());
        assertTrue(found.stream().anyMatch(f -> f.code().equals(LocalizationLinter.UNUSED_KEY)
                && f.message().contains("Nie benutzt")), found.toString());

        AnalysisDatabase db = new AnalysisDatabase();
        files.forEach(db::setFileText);
        List<AnalysisDatabase.Diagnostic> diags = LocalizationLinter.diagnostics(db, "tl/english.vjava");
        assertTrue(diags.stream().anyMatch(d -> d.code().equals(LocalizationLinter.PLACEHOLDER)
                && d.severity() == AnalysisDatabase.Severity.ERROR), diags.toString());
        assertTrue(LocalizationLinter.diagnostics(db, "main.vjava").isEmpty(), "Befunde gehören zur Übersetzung");
    }

    @Test
    void markupIsNotAPlaceholder() {
        assertEquals(Set.of(), LocalizationLinter.placeholders("{b}Fett{/b} {color=#f00}rot{/color} {size=20}x"));
        assertEquals(Set.of("{name}", "[hp]"), LocalizationLinter.placeholders("{name} hat [hp] Punkte {b}"));
        assertFalse(LocalizationLinter.placeholders("{b}").contains("{b}"));
    }
}

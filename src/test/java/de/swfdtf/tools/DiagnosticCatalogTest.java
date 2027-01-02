package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link DiagnosticCatalog} (Ziel #5308): jeder Code hat Erklärung, Beispiel und Lösung. */
class DiagnosticCatalogTest {

    /** Alle Lint-Codes, die {@link VJavaLinter} und der Audio-Graph-Analysator ausgeben. */
    private static final List<String> LINT_CODES = List.of(
            "BLOCKING_CALL_IN_JAVA_BLOCK", "CASE_COLLISION", "DEPRECATED_LABEL_TARGET",
            "DUPLICATE_COLLISION_TRIGGER", "DUPLICATE_DEFINITION", "DUPLICATE_MATCH_CASE", "HIGH_POLY_MESH",
            "ICU_SCHEMA_MISMATCH", "ICU_SYNTAX_ERROR", "INCOMPLETE_TRANSLATION_COVERAGE", "INVALID_MOVE_DURATION",
            "INVALID_PHYSICS_CONFIG", "INVALID_WASD_BOUNDS", "INVALID_WASD_SPEED", "JAVA_COMPILE_ERROR",
            "MATCH_MISSING_DEFAULT", "MISSING_ASSET", "MISSING_CALL_TARGET", "MISSING_COLLIDE_TARGET",
            "MISSING_CUTSCENE_TARGET", "MISSING_ENTRY_LABEL", "MISSING_EVENT_TARGET", "MISSING_INTERACT_TARGET",
            "MISSING_JUMP_TARGET", "MISSING_MENU_TARGET", "MISSING_OVERLAP_TARGET", "MISSING_TIMEOUT_TARGET",
            "MISSING_TIMER_TARGET", "MISSING_TRIGGER_TARGET", "MISSING_TWEEN_END_TARGET", "NEGATIVE_FADE_DURATION",
            "PARSE_ERROR", "PROJECT_IO_ERROR", "PROJECT_NOT_FOUND", "TRANSLATION_PLACEHOLDER_MISMATCH", "TYPE_MISMATCH",
            "UNDEFINED_SPEAKER", "UNKNOWN_EASING", "UNKNOWN_TRANSFORM", "UNREACHABLE_LABEL",
            "UNSUPPORTED_AUDIO_FORMAT", "UNUSED_CHARACTER", "UNUSED_VARIABLE", "VJ-UI-101", "VJ-UI-102",
            "AUDIO_GRAPH_CYCLE", "STEM_DURATION_MISMATCH", "STEM_SAMPLE_RATE_MISMATCH", "MISSING_STEM_FILE",
            "UNREACHABLE_MUSIC_STATE", "SUBTITLE_CPS_EXCEEDED", "UNKNOWN_AUDIO_SNAPSHOT",
            "UNKNOWN_ACOUSTIC_MATERIAL", "INVALID_SOUND_MODIFIER", "ASSET_BUDGET_EXCEEDED");

    @Test
    void everyEntryHasTitleExplanationExampleAndSolution() {
        for (DiagnosticCatalog.Entry entry : DiagnosticCatalog.entries()) {
            assertFalse(entry.title().isBlank(), entry.code());
            assertFalse(entry.explanation().isBlank(), entry.code());
            assertFalse(entry.example().isBlank(), entry.code());
            assertFalse(entry.solution().isBlank(), entry.code());
        }
    }

    @Test
    void codesAreSequentialAndStable() {
        List<DiagnosticCatalog.Entry> entries = DiagnosticCatalog.entries();
        assertEquals(LINT_CODES.size(), entries.size());
        for (int i = 0; i < entries.size(); i++) {
            assertEquals(String.format(Locale.ROOT, "VJ%04d", i + 1), entries.get(i).code());
        }
    }

    @Test
    void everyLintCodeOfTheLinterHasAnEntry() {
        Set<String> covered = DiagnosticCatalog.entries().stream()
                .map(DiagnosticCatalog.Entry::lintCode)
                .collect(Collectors.toSet());
        for (String lintCode : LINT_CODES) {
            assertTrue(covered.contains(lintCode), lintCode);
        }
    }

    @Test
    void explainPrintsExampleAndSolution() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();

        int exit = DiagnosticCatalog.runCli(new String[] {"--explain", "VJ0042"},
                new PrintStream(out, true, StandardCharsets.UTF_8), new PrintStream(err, true, StandardCharsets.UTF_8));

        String text = out.toString(StandardCharsets.UTF_8);
        assertEquals(0, exit);
        assertTrue(text.contains("UNUSED_CHARACTER"), text);
        assertTrue(text.contains("Beispiel:"), text);
        assertTrue(text.contains("Lösung:"), text);
    }

    @Test
    void explainAcceptsLintCodes() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();

        int exit = DiagnosticCatalog.runCli(new String[] {"--explain", "UNUSED_VARIABLE"},
                new PrintStream(out, true, StandardCharsets.UTF_8), new PrintStream(out, true, StandardCharsets.UTF_8));

        assertEquals(0, exit);
        assertTrue(out.toString(StandardCharsets.UTF_8).startsWith("VJ0043"));
    }

    @Test
    void unknownCodeExitsWithOne() {
        ByteArrayOutputStream err = new ByteArrayOutputStream();

        int exit = DiagnosticCatalog.runCli(new String[] {"--explain", "VJ9999"},
                new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));

        assertEquals(1, exit);
        assertTrue(err.toString(StandardCharsets.UTF_8).contains("VJ9999"));
    }

    @Test
    void unusedCodesShareOneRule() {
        assertEquals("unused", DiagnosticCatalog.ruleIdFor("UNUSED_CHARACTER"));
        assertEquals("unused", DiagnosticCatalog.ruleIdFor("UNUSED_VARIABLE"));
        assertEquals("missing-jump-target", DiagnosticCatalog.ruleIdFor("MISSING_JUMP_TARGET"));
    }
}

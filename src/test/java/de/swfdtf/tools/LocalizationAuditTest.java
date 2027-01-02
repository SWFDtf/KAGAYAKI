package de.swfdtf.tools;

import de.swfdtf.core.ProjectDescriptor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #3262}: {@link LocalizationAudit} erkennt fehlende Keys, verwaiste Einträge, fehlende/zusätzliche
 * Platzhalter, Typfehler in Format- und ICU-Platzhaltern sowie ungültige ICU-Syntax.
 */
class LocalizationAuditTest {

    @Test
    void completeAndConsistentTranslationPassesWithZeroFindings(@TempDir Path dir) throws IOException {
        writeProject(dir,
                """
                define hero = Character("Lena", color="#58a6ff")
                default gold = 12.5
                default items = 2
                label start:
                    hero "Hallo [name], du hast [gold:.2f] Gold und {items, plural, one {# Ding} other {# Dinge}}."
                    hero "Fortschritt: %d%% in %s"
                    return
                """,
                """
                translate english start_en:
                    # hero "Hallo [name], du hast [gold:.2f] Gold und {items, plural, one {# Ding} other {# Dinge}}."
                    hero "Hello [name], you have [gold:.2f] gold and {items, plural, one {# item} other {# items}}."
                    # hero "Fortschritt: %d%% in %s"
                    hero "Progress: %d%% in %s"
                """);

        LocalizationAudit.AuditReport report = LocalizationAudit.audit(dir);
        assertTrue(report.passed(), report.findings().toString());
        assertEquals(0, report.missingKeyCount());
        assertEquals(0, report.orphanKeyCount());
        assertEquals(0, report.placeholderErrorCount());

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int exit = LocalizationAudit.runCli(new String[] {dir.toString()},
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
        assertEquals(0, exit);
    }

    @Test
    void detectsMissingKeyOrphanKeyAndPlaceholderTypeErrors(@TempDir Path dir) throws IOException {
        writeProject(dir,
                """
                define hero = Character("Lena", color="#58a6ff")
                default gold = 10.0
                default count = 1
                label start:
                    hero "Hallo [name], Gold [gold:.2f] und %d"
                    hero "Zweite Zeile."
                    hero "{count, plural, one {# Apfel} other {# Äpfel}}"
                    return
                """,
                """
                translate english start_en:
                    # hero "Hallo [name], Gold [gold:.2f] und %d"
                    hero "Hello [extra], gold [gold:%s] and %s"
                    # hero "{count, plural, one {# Apfel} other {# Äpfel}}"
                    hero "{count, select, one {apple} other {apples}}"
                    # hero "Verwaiste Altzeile."
                    hero "Orphaned old line."
                """);

        LocalizationAudit.AuditReport report = LocalizationAudit.audit(dir);
        assertFalse(report.passed());
        assertEquals(1, report.missingKeyCount(), report.findings().toString());
        assertEquals(1, report.orphanKeyCount(), report.findings().toString());
        assertTrue(report.findings().stream()
                .anyMatch(f -> f.kind() == LocalizationAudit.IssueKind.PLACEHOLDER_MISSING));
        assertTrue(report.findings().stream()
                .anyMatch(f -> f.kind() == LocalizationAudit.IssueKind.PLACEHOLDER_EXTRA));
        assertTrue(report.findings().stream()
                .anyMatch(f -> f.kind() == LocalizationAudit.IssueKind.PLACEHOLDER_TYPE_MISMATCH));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int exit = LocalizationAudit.runCli(new String[] {dir.toString()},
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
        assertEquals(1, exit);
    }

    @Test
    void detectsInvalidIcuSyntaxInTranslation(@TempDir Path dir) throws IOException {
        writeProject(dir,
                """
                default count = 2
                label start:
                    "{count, plural, one {# Buch} other {# Bücher}}"
                    return
                """,
                """
                translate english icu_bad:
                    # "{count, plural, one {# Buch} other {# Bücher}}"
                    "{count, plural, one {# book}}"
                """);

        LocalizationAudit.AuditReport report = LocalizationAudit.audit(dir);
        assertFalse(report.passed());
        assertTrue(report.findings().stream().anyMatch(f -> f.kind() == LocalizationAudit.IssueKind.ICU_ERROR),
                report.findings().toString());
    }

    private static void writeProject(Path dir, String mainScript, String translationScript) throws IOException {
        ProjectDescriptor desc = ProjectDescriptor.createDefault("L10nAuditTest");
        desc.setDefaultLanguage("deutsch");
        ProjectDescriptor.save(dir, desc);
        Files.writeString(dir.resolve("main.vjava"), mainScript, StandardCharsets.UTF_8);
        Path tlDir = dir.resolve("tl/english");
        Files.createDirectories(tlDir);
        Files.writeString(tlDir.resolve("translations.vjava"), translationScript, StandardCharsets.UTF_8);
    }
}

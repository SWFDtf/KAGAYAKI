package de.swfdtf.tools;

import de.swfdtf.tools.TemplateProjectMigrator.Report;
import de.swfdtf.tools.TemplateValidationGate.GateResult;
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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #3051}: Ein v1.0-Projekt kompiliert und lintet nach {@code migrateTemplateProject} fehlerfrei,
 * das Original liegt als Backup vor; unsichere Regeln werden abgelehnt, ohne das Projekt anzufassen.
 */
class TemplateProjectMigratorTest {

    private static final String V1_MAIN = """
            // Datei: main.vjava (v1-Dialekt)
            define narrator = Character("KAGAYAKI", color="#58a6ff")

            image bg_akademie_nacht = "assets/images/bg/bg_akademie_nacht.png"

            label start:
                scene bg_akademie_nacht with fade(0.4)
                narrator "Willkommen im v1-Projekt."
                choice:
                    "Weiter" -> weiter
                    "Ende" -> ende

            label weiter:
                narrator "Noch eine Zeile."
                goto ende

            label ende:
                narrator "Fertig."
                finish
            """;

    private static String v1Manifest(String extraRules) {
        return """
                {
                  "schema": "kagayaki.template/v1",
                  "id": "legacy_vn",
                  "name": "Altes Projekt",
                  "engine": "1.0.0",
                  "genre": "visual_novel",
                  "dsl": ["dialogue"],
                  "inputs": {
                    "advance": ["ENTER", "SPACE"],
                    "menu": ["ESCAPE"]
                  },
                  "budget": {"maxBytes": 8388608, "maxFiles": 256},
                  "migrationRules": [
                    {"id": "finish-to-return", "files": "**/*.vjava",
                     "pattern": "^([ \\\\t]*)finish[ \\\\t]*$", "replacement": "$1return"}%s
                  ]
                }
                """.formatted(extraRules);
    }

    private static Path v1Project(Path dir, String extraRules) throws IOException {
        Path project = ProjectTemplateGenerator.generate(dir.resolve("legacy"), "Altes Projekt", "2D",
                ProjectTemplateGenerator.TemplateType.MINIMAL);
        Files.writeString(project.resolve("main.vjava"), V1_MAIN, StandardCharsets.UTF_8);
        Files.writeString(project.resolve(TemplateManifest.FILE_NAME), v1Manifest(extraRules),
                StandardCharsets.UTF_8);
        return project;
    }

    @Test
    void v1ProjectLintsAndCompilesCleanAfterMigration(@TempDir Path dir) throws IOException {
        Path project = v1Project(dir, "");

        assertFalse(VJavaLinter.lint(project).isClean(), "v1-Syntax darf vor der Migration nicht fehlerfrei sein");
        assertFalse(TemplateManifestValidator.validate(project.resolve(TemplateManifest.FILE_NAME)).valid());

        Report report = TemplateProjectMigrator.migrate(project);

        assertTrue(report.migrated());
        VJavaLinter.LintReport lint = VJavaLinter.lint(project);
        assertTrue(lint.isClean(), lint.toString());
        assertTrue(TemplateManifestValidator.validate(project.resolve(TemplateManifest.FILE_NAME)).valid());
        GateResult gate = new TemplateValidationGate().validate(project);
        assertTrue(gate.passed(), gate.toString());

        String migrated = Files.readString(project.resolve("main.vjava"));
        assertTrue(migrated.contains("menu:"));
        assertTrue(migrated.contains("jump ende"));
        assertFalse(migrated.contains("goto"));
        assertFalse(migrated.contains("choice:"));
        assertFalse(migrated.contains("finish"));
        assertEquals(1, report.appliedRules().get("goto-to-jump"));
        assertEquals(1, report.appliedRules().get("choice-to-menu"));
        assertEquals(1, report.appliedRules().get("finish-to-return"));
        assertEquals(java.util.List.of("main.vjava", "template.vjava.json"), report.changedFiles());
    }

    @Test
    void backupHoldsTheUntouchedOriginal(@TempDir Path dir) throws IOException {
        Path project = v1Project(dir, "");
        String manifestBefore = Files.readString(project.resolve(TemplateManifest.FILE_NAME));

        Report report = TemplateProjectMigrator.migrate(project);

        assertEquals(dir.resolve("legacy.backup-v1"), report.backupDir());
        assertEquals(V1_MAIN, Files.readString(report.backupDir().resolve("main.vjava")));
        assertEquals(manifestBefore, Files.readString(report.backupDir().resolve(TemplateManifest.FILE_NAME)));
        assertTrue(Files.isRegularFile(report.backupDir().resolve("project.vjava.json")));
        assertTrue(Files.isRegularFile(report.backupDir().resolve("assets/icon.png")));

        // Zweiter Lauf: bereits aktuell, kein weiteres Backup.
        Report again = TemplateProjectMigrator.migrate(project);
        assertFalse(again.migrated());
        assertFalse(Files.exists(dir.resolve("legacy.backup-v1-2")));
    }

    @Test
    void existingBackupIsNeverOverwritten(@TempDir Path dir) throws IOException {
        Path project = v1Project(dir, "");
        Files.createDirectories(dir.resolve("legacy.backup-v1"));
        Files.writeString(dir.resolve("legacy.backup-v1/marker.txt"), "alt");

        Report report = TemplateProjectMigrator.migrate(project);

        assertEquals(dir.resolve("legacy.backup-v1-2"), report.backupDir());
        assertEquals("alt", Files.readString(dir.resolve("legacy.backup-v1/marker.txt")));
    }

    @Test
    void unsafeRulesAreRejectedWithoutTouchingTheProject(@TempDir Path dir) throws IOException {
        String longPattern = "a".repeat(TemplateProjectMigrator.MAX_PATTERN_LENGTH + 1);
        String[] badRules = {
            ",{\"id\":\"lang\",\"files\":\"**/*.vjava\",\"pattern\":\"" + longPattern + "\",\"replacement\":\"x\"}",
            ",{\"id\":\"json\",\"files\":\"**/*.json\",\"pattern\":\"a\",\"replacement\":\"b\"}",
            ",{\"id\":\"hoch\",\"files\":\"../x.vjava\",\"pattern\":\"a\",\"replacement\":\"b\"}",
            ",{\"id\":\"kaputt\",\"files\":\"**/*.vjava\",\"pattern\":\"(\",\"replacement\":\"b\"}"};
        for (int i = 0; i < badRules.length; i++) {
            Path root = dir.resolve("case" + i);
            Files.createDirectories(root);
            Path project = v1Project(root, badRules[i]);
            String mainBefore = Files.readString(project.resolve("main.vjava"));
            assertThrows(IllegalArgumentException.class, () -> TemplateProjectMigrator.migrate(project),
                    "Regel " + i);
            assertEquals(mainBefore, Files.readString(project.resolve("main.vjava")));
            assertFalse(Files.exists(root.resolve("legacy.backup-v1")), "kein Backup bei abgelehnter Migration");
        }
    }

    @Test
    void catastrophicBacktrackingIsStoppedByTheTimeBudget(@TempDir Path dir) throws IOException {
        Path project = v1Project(dir, ",{\"id\":\"boese\",\"files\":\"**/*.vjava\","
                + "\"pattern\":\"(x+x+)+\\\\1y\",\"replacement\":\"z\"}");
        Files.writeString(project.resolve("main.vjava"), V1_MAIN + "\n" + "x".repeat(40) + "!\n");
        long start = System.nanoTime();
        assertThrows(IllegalArgumentException.class, () -> TemplateProjectMigrator.migrate(project));
        long millis = (System.nanoTime() - start) / 1_000_000L;
        assertTrue(millis < 20_000L, "Regel muss durch das Zeitbudget abgebrochen werden: " + millis + " ms");
    }

    @Test
    void unknownSchemaAndMissingManifestAreRejected(@TempDir Path dir) throws IOException {
        Path project = Files.createDirectories(dir.resolve("p"));
        assertThrows(IllegalArgumentException.class, () -> TemplateProjectMigrator.migrate(project));
        Files.writeString(project.resolve(TemplateManifest.FILE_NAME), "{\"schema\":\"fremd\"}");
        assertThrows(IllegalArgumentException.class, () -> TemplateProjectMigrator.migrate(project));
    }

    @Test
    void cliReportsExitCodes(@TempDir Path dir) throws IOException {
        Path project = v1Project(dir, "");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        assertEquals(1, TemplateProjectMigrator.runCli(new String[0], out));
        assertEquals(0, TemplateProjectMigrator.runCli(new String[] {project.toString()}, out));
        assertTrue(bytes.toString(StandardCharsets.UTF_8).contains("Migriert"));
        assertEquals(0, TemplateProjectMigrator.runCli(new String[] {project.toString()}, out));
        assertEquals(2, TemplateProjectMigrator.runCli(new String[] {dir.toString()}, out));
    }
}

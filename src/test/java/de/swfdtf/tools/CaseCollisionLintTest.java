package de.swfdtf.tools;

import de.swfdtf.core.PathCanon;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

/**
 * Studio-Warnung {@code CASE_COLLISION} für {@code Bg.png}/{@code bg.png} ({@code #5433}).
 */
class CaseCollisionLintTest {

    @Test
    void bgAndLowercaseBgInSameFolderProduceStudioWarning() {
        List<VJavaLinter.LintIssue> issues = VJavaLinter.caseCollisionIssues(
                List.of("main.vjava", "assets/bg/Bg.png", "assets/bg/bg.png"));

        assertEquals(1, issues.size());
        VJavaLinter.LintIssue issue = issues.get(0);
        assertEquals(VJavaLinter.Severity.WARNING, issue.severity());
        assertEquals("CASE_COLLISION", issue.code());
        assertEquals(PathCanon.CASE_COLLISION, issue.code());
        assertTrue(issue.message().contains("assets/bg/Bg.png") && issue.message().contains("assets/bg/bg.png"));
    }

    @Test
    void noWarningWithoutCollision() {
        assertTrue(VJavaLinter.caseCollisionIssues(List.of("assets/bg.png", "assets/Bg2.png")).isEmpty());
    }

    @Test
    void studioLintOfProjectOnDiskReportsCaseCollision(@TempDir Path project) throws Exception {
        Files.writeString(project.resolve("main.vjava"), "label start:\n    \"Hallo.\"\n    return\n");
        Path assets = Files.createDirectories(project.resolve("assets"));
        Files.write(assets.resolve("Bg.png"), new byte[] {1});
        // Auf case-insensitiven Dateisystemen (macOS/Windows) können beide Dateien nicht koexistieren –
        // genau deshalb bleibt die Kollision dort unbemerkt; der Plattentest läuft nur auf Linux/CI.
        assumeFalse(Files.exists(assets.resolve("bg.png")), "case-insensitives Dateisystem");
        Files.write(assets.resolve("bg.png"), new byte[] {2});

        VJavaLinter.LintReport report = VJavaLinter.lint(project);

        assertTrue(report.issues().stream().anyMatch(i -> i.code().equals("CASE_COLLISION")
                && i.severity() == VJavaLinter.Severity.WARNING), report.issues()::toString);
        VJavaLinter.LintReport merged = VJavaLinter.withCaseCollisionChecks(
                new VJavaLinter.LintReport(List.of(), 0, 0), project);
        assertEquals(1, merged.warningCount());
    }
}

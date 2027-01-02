package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2770}: Zu lange Badge-Übersetzungen werden gemeldet. */
class Chapter9BadgeFitTest {

    @Test
    void longTranslationOverflowsTheBadge(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve(VJavaLinter.LINT_CONFIG_FILE), "{\"badges\": {\"SKIP\": 60, \"NEW\": 60}}");
        Files.writeString(dir.resolve("script.vjava"), """
                label start:
                    "SKIP"
                    "NEW"

                translate german strings:
                    old "SKIP"
                    new "ÜBERSPRINGEN"
                    old "NEW"
                    new "NEU"
                """);
        List<VJavaLinter.LintIssue> issues = VJavaLinter.lint(ProjectScanner.scan(dir)).issues().stream()
                .filter(i -> i.code().equals("BADGE_OVERFLOW")).toList();
        assertEquals(1, issues.size(), issues.toString());
        assertTrue(issues.get(0).message().contains("ÜBERSPRINGEN"));
    }
}

package de.swfdtf.tools;

import de.swfdtf.ui.Fixed;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.TextButton;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #3261}: {@link UiLayoutAuditGate} prüft alle eingebauten UI-Screens in 720p, 1080p,
 * 4K sowie Ultrawide und allen 5 Sprachen auf Widget-Überlappungen und abgeschnittene Labels.
 */
class UiLayoutAuditGateTest {

    @Test
    void allBuiltinScreensHaveZeroOverlapsAcrossAllResolutionsAndLanguages(@TempDir Path dir) throws IOException {
        Path project = OfficialTemplateCatalog.materialize(
                ProjectTemplateGenerator.TemplateType.FULL_DEMO, dir.resolve("demo"));
        UiLayoutAuditGate.Report report = UiLayoutAuditGate.auditProject(project);
        assertEquals(15, report.screensChecked());
        assertEquals(4, report.resolutionsChecked());
        assertEquals(5, report.languagesChecked());
        assertEquals(0, report.overlapCount(), report.findings().toString());
        assertEquals(0, report.truncationCount(), report.findings().toString());
        assertTrue(report.hasZeroOverlaps(), report.formatSummary());
    }

    @Test
    void detectsOverlappingWidgetsAndTruncatedLabels() {
        Screen screen = new Screen("broken");
        Fixed root = new Fixed();
        TextButton a = new TextButton("Alpha", () -> { });
        TextButton b = new TextButton("Beta", () -> { });
        TextButton narrow = new TextButton("Sehr langer abgeschnittener Buttontext", () -> { });
        root.addChildAt(a, 10.0f, 10.0f, 200.0f, 44.0f);
        root.addChildAt(b, 50.0f, 20.0f, 200.0f, 44.0f);
        root.addChildAt(narrow, 10.0f, 120.0f, 80.0f, 44.0f);
        screen.setRoot(root);

        UiLayoutAuditGate.Report report = UiLayoutAuditGate.audit(
                List.of(screen),
                List.of(new UiLayoutAuditGate.Resolution("1080p", 1920, 1080)),
                List.of("deutsch"),
                null
        );
        assertFalse(report.hasZeroOverlaps(), report.formatSummary());
        assertTrue(report.overlapCount() >= 1, report.findings().toString());
        assertTrue(report.truncationCount() >= 1, report.findings().toString());
    }

    @Test
    void cliReturnsZeroOnValidProjectAndTwoOnInvalidArgs(@TempDir Path dir) throws IOException {
        Path project = OfficialTemplateCatalog.materialize(
                ProjectTemplateGenerator.TemplateType.FULL_DEMO, dir.resolve("demo"));
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        assertEquals(0, UiLayoutAuditGate.runCli(
                new String[]{project.toString()},
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8)));
        assertEquals(2, UiLayoutAuditGate.runCli(
                new String[]{"a", "b"},
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8)));
    }
}

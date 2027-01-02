package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #3260}: {@link ColdBootTimerGate} misst den realen Cold-Boot einer frischen Kind-JVM
 * bis zum ersten Titelbild-Frame und prüft das Budget ({@code < 1.200 ms}).
 */
class ColdBootTimerGateTest {

    @Test
    void standaloneDemoColdBootStaysUnder1200Ms(@TempDir Path dir) throws IOException, InterruptedException {
        Path project = OfficialTemplateCatalog.materialize(
                ProjectTemplateGenerator.TemplateType.FULL_DEMO, dir.resolve("demo"));
        ColdBootTimerGate.Report report = ColdBootTimerGate.measureColdBoot(
                project, ColdBootTimerGate.DEFAULT_BUDGET_MS);
        assertEquals(0, report.exitCode(), report.formatSummary());
        assertTrue(report.engineInitMs() >= 0.0, report.formatSummary());
        assertTrue(report.firstFrameMs() >= 0.0, report.formatSummary());
        assertTrue(report.totalColdBootMs() < ColdBootTimerGate.DEFAULT_BUDGET_MS,
                "Cold-Boot überschreitet 1.200 ms: " + report.formatSummary());
        assertTrue(report.passed(), report.formatSummary());
    }

    @Test
    void impossibleBudgetFailsGate(@TempDir Path dir) throws IOException, InterruptedException {
        Path project = OfficialTemplateCatalog.materialize(
                ProjectTemplateGenerator.TemplateType.FULL_DEMO, dir.resolve("demo"));
        ColdBootTimerGate.Report report = ColdBootTimerGate.measureColdBoot(project, 1L);
        assertFalse(report.passed(), report.formatSummary());
    }

    @Test
    void cliRejectsUnknownFlag() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        assertEquals(2, ColdBootTimerGate.runCli(
                new String[]{"--unknown"},
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8)));
    }
}

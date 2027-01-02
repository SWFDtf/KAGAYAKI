package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #3254}: {@link DrawCallBatchBenchmark} fasst 1.000 gemischte Sprites, Partikel und
 * Text-Glyphen über identische Material-Layer auf höchstens 12 Draw-Calls zusammen.
 */
class DrawCallBatchBenchmarkTest {

    @Test
    void thousandMixedItemsBatchIntoAtMostTwelveDrawCalls() {
        DrawCallBatchBenchmark.Report report = DrawCallBatchBenchmark.runDefault();
        assertEquals(1_000, report.itemsPerFrame());
        assertTrue(report.batchedDrawCalls() <= DrawCallBatchBenchmark.DEFAULT_MAX_DRAW_CALLS,
                report.formatSummary());
        assertTrue(report.materialStateChanges() <= DrawCallBatchBenchmark.DEFAULT_MAX_DRAW_CALLS,
                report.formatSummary());
        assertTrue(report.atlasBindReduction() > 0.90, report.formatSummary());
        assertTrue(report.passed(), report.formatSummary());
    }

    @Test
    void exceedingMaterialBudgetFailsBenchmarkGate() {
        DrawCallBatchBenchmark.Report report = DrawCallBatchBenchmark.run(1_000, 16, 0, 0, 12, 10, 2);
        assertEquals(16, report.batchedDrawCalls());
        assertFalse(report.passed(), report.formatSummary());
    }

    @Test
    void cliReturnsExpectedExitCodes() {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        assertEquals(0, DrawCallBatchBenchmark.runCli(
                new String[]{"--max-draw-calls", "12"},
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8)));
        assertEquals(2, DrawCallBatchBenchmark.runCli(
                new String[]{"--bad"},
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8)));
    }
}

package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #5447}: Der Smoke-Lauf prüft Boot, Szene laden und Speichern innerhalb des 60-s-Budgets und scheitert
 * bei Überschreitung oder Fehler mit {@code passed == false}.
 */
class PlatformSmokeRunnerTest {

    @TempDir
    Path tempDir;

    @Test
    void defaultStepsBootLoadSceneAndSaveWithinBudgetOnThisHost() throws Exception {
        Files.createDirectories(tempDir);
        long started = System.nanoTime();
        PlatformSmokeRunner.Report report = PlatformSmokeRunner.run(
                PlatformSmokeRunner.defaultSteps(tempDir), PlatformSmokeRunner.BUDGET);
        long elapsedMillis = (System.nanoTime() - started) / 1_000_000L;

        assertTrue(report.passed(), report.toString());
        assertEquals(List.of("boot", "scene-load", "save"),
                report.steps().stream().map(PlatformSmokeRunner.StepResult::name).toList());
        assertTrue(elapsedMillis < PlatformSmokeRunner.BUDGET.toMillis(), "Lauf dauerte " + elapsedMillis + " ms");
        assertTrue(report.steps().stream().allMatch(PlatformSmokeRunner.StepResult::passed), report.toString());
    }

    @Test
    void hangingStepIsCutOffWithinBudgetAndFailsTheRun() {
        PlatformSmokeRunner.Report report = PlatformSmokeRunner.run(List.of(
                new PlatformSmokeRunner.Step("hang", () -> {
                    Thread.sleep(Duration.ofSeconds(30).toMillis());
                    return "nie";
                })), Duration.ofMillis(500));

        assertFalse(report.passed());
        assertEquals("Zeitlimit überschritten", report.steps().get(0).detail());
        assertTrue(report.steps().get(0).millis() < Duration.ofSeconds(10).toMillis());
    }

    @Test
    void failingStepStopsTheRunBeforeLaterSteps() {
        AtomicInteger laterRuns = new AtomicInteger();
        PlatformSmokeRunner.Report report = PlatformSmokeRunner.run(List.of(
                new PlatformSmokeRunner.Step("broken", () -> {
                    throw new IllegalStateException("kaputt");
                }),
                new PlatformSmokeRunner.Step("later", () -> {
                    laterRuns.incrementAndGet();
                    return "ok";
                })), Duration.ofSeconds(10));

        assertFalse(report.passed());
        assertEquals(1, report.steps().size());
        assertFalse(report.steps().get(0).passed());
        assertTrue(report.steps().get(0).detail().contains("kaputt"), report.steps().get(0).detail());
        assertEquals(0, laterRuns.get());
    }
}

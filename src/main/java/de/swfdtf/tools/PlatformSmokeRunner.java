package de.swfdtf.tools;

import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.state.SaveManager;
import de.swfdtf.state.SaveSlotData;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Plattform-Smoke-Test ({@code #5447}): führt Boot (Starterprojekt anlegen und Deskriptor laden), Szene laden
 * (Skript-Lint ohne Fehler) und Speichern (Save-Slot schreiben und zurücklesen) headless aus. Das Gesamtbudget
 * beträgt {@link #BUDGET} (60 s); überschreitet ein Schritt es, scheitert der Lauf mit Exitcode {@code 1}. Jeder
 * Schritt läuft auf einem Daemon-Thread, damit ein hängender Schritt den Prozess nicht blockiert.
 *
 * <p>Ein headless Boot startet kein Fenster und keine OpenGL-Kontexte; das ist Aufgabe der GPU-Tests.</p>
 */
public final class PlatformSmokeRunner {

    /** Gesamtbudget eines Smoke-Laufs. */
    public static final Duration BUDGET = Duration.ofSeconds(60);

    /**
     * Ein benannter Schritt des Smoke-Laufs.
     *
     * @param name Schrittname
     * @param action Aktion, liefert eine Detailzeile
     */
    public record Step(String name, Callable<String> action) {
    }

    /**
     * Ergebnis eines Schritts.
     *
     * @param name Schrittname
     * @param passed {@code true}, wenn der Schritt innerhalb des Budgets fehlerfrei endete
     * @param millis Laufzeit in Millisekunden
     * @param detail Detailzeile bzw. Fehlerbeschreibung
     */
    public record StepResult(String name, boolean passed, long millis, String detail) {
    }

    /**
     * Gesamtergebnis eines Laufs.
     *
     * @param os Betriebssystem laut {@code os.name}
     * @param passed {@code true}, wenn alle Schritte bestanden
     * @param steps Ergebnisse in Ausführungsreihenfolge
     */
    public record Report(String os, boolean passed, List<StepResult> steps) {
    }

    private PlatformSmokeRunner() {
    }

    /**
     * Führt Schritte nacheinander mit einem gemeinsamen Zeitbudget aus; der erste Fehler beendet den Lauf.
     *
     * @param steps Schritte
     * @param budget Gesamtbudget
     * @return Ergebnis
     */
    public static Report run(List<Step> steps, Duration budget) {
        long deadline = System.nanoTime() + budget.toNanos();
        ExecutorService executor = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "platform-smoke");
            thread.setDaemon(true);
            return thread;
        });
        List<StepResult> results = new ArrayList<>();
        boolean passed = true;
        try {
            for (Step step : steps) {
                long remaining = deadline - System.nanoTime();
                if (remaining <= 0) {
                    results.add(new StepResult(step.name(), false, 0, "Gesamtzeitlimit überschritten"));
                    passed = false;
                    break;
                }
                StepResult result = execute(executor, step, remaining);
                results.add(result);
                if (!result.passed()) {
                    passed = false;
                    break;
                }
            }
        } finally {
            executor.shutdownNow();
        }
        return new Report(System.getProperty("os.name", "unknown"), passed, List.copyOf(results));
    }

    /**
     * Liefert die drei Standardschritte Boot, Szene laden und Speichern in einem Arbeitsverzeichnis.
     *
     * @param workDir leeres oder neu anzulegendes Arbeitsverzeichnis
     * @return Schritte
     */
    public static List<Step> defaultSteps(Path workDir) {
        Path project = workDir.resolve("smoke-project");
        Path saves = workDir.resolve("saves");
        return List.of(
                new Step("boot", () -> {
                    ProjectTemplateGenerator.generate(project);
                    ProjectDescriptor descriptor = ProjectDescriptor.load(project);
                    return "title=" + descriptor.getTitle();
                }),
                new Step("scene-load", () -> {
                    VJavaLinter.LintReport report = VJavaLinter.lint(project);
                    if (report.hasErrors()) {
                        throw new IllegalStateException("Lint-Fehler: " + report.errorCount());
                    }
                    return "warnings=" + report.warningCount();
                }),
                new Step("save", () -> {
                    SaveManager manager = new SaveManager(saves);
                    SaveSlotData data = new SaveSlotData(
                            new SaveSlotData.SaveMetadata("smoke", "Smoke", Instant.now(), "start", "", 0.0,
                                    "1.0.0", 0, 0, new byte[0]),
                            Map.of(), null, List.of());
                    manager.saveSlot("smoke", data);
                    SaveSlotData loaded = manager.loadSlot("smoke");
                    if (!"smoke".equals(loaded.metadata().slotId())) {
                        throw new IOException("Gespeicherter Slot nicht lesbar");
                    }
                    return "slot=smoke";
                }));
    }

    /**
     * Startet den Smoke-Lauf in einem frischen Temp-Verzeichnis und beendet den Prozess mit dem Ergebnis.
     *
     * @param args nicht verwendet
     * @throws IOException wenn das Arbeitsverzeichnis nicht angelegt werden kann
     */
    public static void main(String[] args) throws IOException {
        Path workDir = Files.createTempDirectory("kagayaki-platform-smoke");
        Report report = run(defaultSteps(workDir), BUDGET);
        System.out.println("Platform smoke on " + report.os() + ": " + (report.passed() ? "PASS" : "FAIL"));
        for (StepResult step : report.steps()) {
            System.out.println("  " + step.name() + ": " + (step.passed() ? "ok" : "FAILED") + " ("
                    + step.millis() + " ms) " + step.detail());
        }
        System.exit(report.passed() ? 0 : 1);
    }

    private static StepResult execute(ExecutorService executor, Step step, long remainingNanos) {
        long started = System.nanoTime();
        Future<String> future = executor.submit(step.action());
        try {
            String detail = future.get(remainingNanos, TimeUnit.NANOSECONDS);
            return new StepResult(step.name(), true, millisSince(started), detail);
        } catch (TimeoutException ex) {
            future.cancel(true);
            return new StepResult(step.name(), false, millisSince(started), "Zeitlimit überschritten");
        } catch (ExecutionException ex) {
            Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
            return new StepResult(step.name(), false, millisSince(started),
                    cause.getClass().getSimpleName() + ": " + cause.getMessage());
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            future.cancel(true);
            return new StepResult(step.name(), false, millisSince(started), "Unterbrochen");
        }
    }

    private static long millisSince(long startedNanos) {
        return TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedNanos);
    }
}

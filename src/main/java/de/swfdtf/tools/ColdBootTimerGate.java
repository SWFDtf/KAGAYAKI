package de.swfdtf.tools;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.core.ProjectDescriptor;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Cold-Boot- und Time-to-First-Frame-Timer-Gate ({@code #3260}).
 *
 * <p>Startet eine frische Kind-JVM, misst die reale Gesamtstartzeit ab Prozessstart über
 * {@link EngineApplication#initialize()} bis zum ersten abgeschlossenen Frame des Titelbildschirms
 * ({@link EngineApplication#stepOnce(double)}) und prüft sie gegen das Budget
 * (Standard: {@code < 1.200 ms}).</p>
 *
 * <p>Hinweis: Im Headless-Modus werden Engine, Skriptlaufzeit, {@code GameRuntimeCoordinator} und das
 * logische Titelbild-Frame ohne natives GLFW-/OpenGL-Fenster initialisiert.</p>
 */
public final class ColdBootTimerGate {

    /** Standardbudget für den Cold-Boot in Millisekunden. */
    public static final long DEFAULT_BUDGET_MS = 1_200L;

    /**
     * Messbericht eines Cold-Boot-Durchlaufs.
     *
     * @param projectDir      geprüftes Projektverzeichnis
     * @param totalColdBootMs gesamte Zeit vom JVM-Prozessstart bis zum Ende des ersten Frames in ms
     * @param engineInitMs    Dauer von {@link EngineApplication#initialize()} in ms
     * @param firstFrameMs    Dauer des ersten {@link EngineApplication#stepOnce(double)}-Aufrufs in ms
     * @param budgetMs        erlaubtes Gesamtbudget in ms
     * @param exitCode        Exit-Code des Kindprozesses
     * @param passed          {@code true}, wenn {@code exitCode == 0 && totalColdBootMs < budgetMs}
     */
    public record Report(
            Path projectDir,
            double totalColdBootMs,
            double engineInitMs,
            double firstFrameMs,
            long budgetMs,
            int exitCode,
            boolean passed
    ) {
        /**
         * Formatiert eine kompakte Ergebniszeile.
         *
         * @return lesbare Kennzahlenzeile
         */
        public String formatSummary() {
            return String.format(
                    Locale.ROOT,
                    "totalColdBoot=%.1f ms (engineInit=%.1f ms firstFrame=%.1f ms) "
                            + "budget<%d ms exit=%d passed=%s project=%s",
                    totalColdBootMs, engineInitMs, firstFrameMs, budgetMs, exitCode, passed, projectDir);
        }
    }

    private ColdBootTimerGate() {
    }

    /**
     * Startet eine frische Kind-JVM für {@code projectDir} und misst den realen Cold-Boot.
     *
     * @param projectDir Projektverzeichnis mit {@code project.vjava.json}
     * @param budgetMs   maximale erlaubte Gesamtstartzeit in ms ({@code > 0})
     * @return {@link Report}
     * @throws IOException          wenn der Kindprozess nicht gestartet werden kann
     * @throws InterruptedException wenn das Warten unterbrochen wird
     */
    public static Report measureColdBoot(Path projectDir, long budgetMs)
            throws IOException, InterruptedException {
        Objects.requireNonNull(projectDir, "projectDir must not be null");
        if (budgetMs <= 0L) {
            throw new IllegalArgumentException("budgetMs muss > 0 sein: " + budgetMs);
        }
        Path normalized = projectDir.toAbsolutePath().normalize();
        boolean isWin = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("win");
        Path javaBin = Path.of(System.getProperty("java.home"), "bin", isWin ? "java.exe" : "java");
        String classpath = System.getProperty("java.class.path", "");

        List<String> cmd = List.of(
                javaBin.toAbsolutePath().toString(),
                "-cp",
                classpath,
                ColdBootTimerGate.class.getName(),
                "--probe",
                normalized.toString()
        );

        long startNanos = System.nanoTime();
        Process process = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        StringBuilder output = new StringBuilder();
        double engineInitMs = -1.0;
        double firstFrameMs = -1.0;
        double totalMs = -1.0;
        boolean sawBootOk = false;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                output.append(line).append('\n');
                if (line.startsWith("ENGINE_INIT_MS=")) {
                    engineInitMs = Double.parseDouble(line.substring("ENGINE_INIT_MS=".length()).trim());
                } else if (line.startsWith("FIRST_FRAME_MS=")) {
                    firstFrameMs = Double.parseDouble(line.substring("FIRST_FRAME_MS=".length()).trim());
                } else if (line.startsWith("BOOT_OK=true")) {
                    totalMs = (System.nanoTime() - startNanos) / 1_000_000.0;
                    sawBootOk = true;
                }
            }
        }
        int exit = process.waitFor();
        if (totalMs < 0.0) {
            totalMs = (System.nanoTime() - startNanos) / 1_000_000.0;
        }
        if (!sawBootOk || exit != 0) {
            return new Report(normalized, totalMs, Math.max(0.0, engineInitMs),
                    Math.max(0.0, firstFrameMs), budgetMs, exit == 0 ? 1 : exit, false);
        }
        boolean passed = totalMs < budgetMs;
        return new Report(normalized, totalMs, Math.max(0.0, engineInitMs),
                Math.max(0.0, firstFrameMs), budgetMs, exit, passed);
    }

    /**
     * In-Prozess-Probe für die Kind-JVM: initialisiert die Engine im Standalone-Modus und rendert
     * den ersten Titelbild-Frame.
     *
     * @param projectDir Projektverzeichnis
     * @param out        Ausgabestrom für strukturierte Zeitmarken
     * @return {@code 0} bei Erfolg, sonst {@code 1}
     */
    public static int runProbe(Path projectDir, PrintStream out) {
        Objects.requireNonNull(projectDir, "projectDir must not be null");
        Objects.requireNonNull(out, "out must not be null");
        EngineConfig config = EngineConfig.builder()
                .engineMode(EngineMode.STANDALONE_GAME)
                .projectDir(projectDir.toAbsolutePath().normalize())
                .headless(true)
                .smokeTest(true)
                .build();
        try (EngineApplication app = new EngineApplication(config)) {
            app.getApi().getLogger().setConsoleOutputEnabled(false);
            long initStart = System.nanoTime();
            app.initialize();
            double initMs = (System.nanoTime() - initStart) / 1_000_000.0;

            long frameStart = System.nanoTime();
            app.stepOnce(1.0 / 60.0);
            double firstFrameMs = (System.nanoTime() - frameStart) / 1_000_000.0;

            out.printf(Locale.ROOT, "ENGINE_INIT_MS=%.3f%n", initMs);
            out.printf(Locale.ROOT, "FIRST_FRAME_MS=%.3f%n", firstFrameMs);
            out.println("BOOT_OK=true");
            out.flush();
            return 0;
        } catch (RuntimeException ex) {
            out.println("BOOT_ERROR=" + ex.getClass().getSimpleName() + ": " + ex.getMessage());
            out.flush();
            return 1;
        }
    }

    /**
     * CLI-Einstieg ohne {@link System#exit(int)}.
     *
     * @param args {@code [--probe <dir>]} oder {@code [--project <dir>] [--budget-ms N]}
     * @param out  Standardausgabe
     * @param err  Fehlerausgabe
     * @return {@code 0} bestanden, {@code 1} Budget überschritten/Fehler, {@code 2} falscher Aufruf
     */
    public static int runCli(String[] args, PrintStream out, PrintStream err) {
        Objects.requireNonNull(out, "out must not be null");
        Objects.requireNonNull(err, "err must not be null");
        Path projectDir = null;
        long budgetMs = DEFAULT_BUDGET_MS;
        boolean probeMode = false;
        try {
            if (args != null) {
                for (int i = 0; i < args.length; i++) {
                    switch (args[i]) {
                        case "--probe" -> {
                            probeMode = true;
                            projectDir = Path.of(args[++i]);
                        }
                        case "--project" -> projectDir = Path.of(args[++i]);
                        case "--budget-ms" -> budgetMs = Long.parseLong(args[++i]);
                        default -> throw new IllegalArgumentException("Unbekanntes Argument: " + args[i]);
                    }
                }
            }
            if (probeMode) {
                if (projectDir == null) {
                    throw new IllegalArgumentException("Projektverzeichnis nach --probe fehlt");
                }
                return runProbe(projectDir, out);
            }

            Path tempDir = null;
            try {
                Path target = projectDir;
                if (target == null) {
                    Path demo = Path.of("demo/project");
                    if (Files.isRegularFile(demo.resolve(ProjectDescriptor.FILE_NAME))) {
                        target = demo;
                    } else {
                        tempDir = Files.createTempDirectory("kagayaki-cold-boot-");
                        target = OfficialTemplateCatalog.materialize(
                                ProjectTemplateGenerator.TemplateType.FULL_DEMO, tempDir.resolve("demo"));
                    }
                }
                Report report = measureColdBoot(target, budgetMs);
                out.println("ColdBootTimerGate: " + report.formatSummary());
                return report.passed() ? 0 : 1;
            } finally {
                if (tempDir != null) {
                    deleteRecursively(tempDir);
                }
            }
        } catch (ArrayIndexOutOfBoundsException | IllegalArgumentException ex) {
            err.println("Aufruf: ColdBootTimerGate [--project <dir>] [--budget-ms N] (" + ex.getMessage() + ")");
            return 2;
        } catch (IOException | InterruptedException ex) {
            if (ex instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }
            err.println("Cold-Boot-Messung fehlgeschlagen: " + ex.getMessage());
            return 1;
        }
    }

    /**
     * Startpunkt für den Gradle-Task {@code coldBootGate} und Kindprozesse.
     *
     * @param args CLI-Argumente
     */
    public static void main(String[] args) {
        int code = runCli(args, System.out, System.err);
        if (code != 0) {
            System.exit(code);
        }
    }

    private static void deleteRecursively(Path root) {
        try (var stream = Files.walk(root)) {
            stream.sorted((a, b) -> b.compareTo(a)).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException ignored) {
                    // Best-effort Cleanup.
                }
            });
        } catch (IOException ignored) {
            // Best-effort Cleanup.
        }
    }
}

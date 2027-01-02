package de.swfdtf.tools;

import com.google.gson.JsonObject;
import de.swfdtf.assets.ArtifactCacheGc;
import de.swfdtf.narrative.StoryFlowchartExtractor;
import de.swfdtf.narrative.StoryGraph;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Headless CI/CD command-line runner exposing Studio checks (lint, build, pack, test, bench,
 * preflight, flow-graph export, standalone build, release-readiness, localization audit, and HTML
 * production dashboard) with deterministic exit codes ({@code 0} on clean success, {@code != 0} on
 * validation failure) and optional {@code --json} reports conforming to
 * {@value CliReportSchema#SCHEMA_RESOURCE} ({@code #0170}, {@code #3265}).
 */
public final class StudioCliRunner {

    private static final int TEST_MAX_STEPS = 2_000;
    private static final int BENCH_FRAMES = 120;
    private static final int BENCH_WARMUP = 20;

    private StudioCliRunner() {
    }

    /**
     * CLI entrypoint delegating to {@link #run(String[], PrintStream, PrintStream)} and exiting via
     * {@link System#exit(int)} on non-zero return codes.
     *
     * @param args CLI command arguments
     */
    public static void main(String[] args) {
        int code = run(args, System.out, System.err);
        if (code != 0) {
            System.exit(code);
        }
    }

    /**
     * Executes a headless Studio command writing diagnostics to standard output streams.
     *
     * @param args command arguments (e.g., {@code lint <dir>}, {@code preflight <dir>})
     * @return {@code 0} on clean success, non-zero exit code on errors or invalid usage
     */
    public static int run(String[] args) {
        return run(args, System.out, System.err);
    }

    /**
     * Executes a headless Studio command writing diagnostics to supplied streams.
     *
     * @param args command arguments
     * @param out  standard output stream
     * @param err  error output stream
     * @return {@code 0} on clean success, non-zero on failure
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        Objects.requireNonNull(out, "out must not be null");
        Objects.requireNonNull(err, "err must not be null");
        if (args != null && args.length >= 1 && "import".equals(args[0].trim())) {
            return AssetImportCli.run(Arrays.copyOfRange(args, 1, args.length), out, err);
        }
        if (args != null && args.length >= 1 && "vjlint".equals(args[0].trim())) {
            return LintAutofixer.runCli(Arrays.copyOfRange(args, 1, args.length), out, err);
        }
        if (args != null && args.length >= 2 && "lint".equals(args[0].trim())
                && Arrays.stream(args).anyMatch("--fix"::equals)) {
            return LintAutofixer.runCli(Arrays.copyOfRange(args, 1, args.length), out, err);
        }
        if (args != null && args.length >= 1 && "cache".equals(args[0].trim())) {
            return ArtifactCacheGc.runCli(Arrays.copyOfRange(args, 1, args.length), out, err);
        }
        if (args != null && args.length >= 1 && ("--explain".equals(args[0]) || "--list".equals(args[0]))) {
            return DiagnosticCatalog.runCli(args, out, err);
        }

        boolean json = false;
        List<String> positional = new ArrayList<>();
        if (args != null) {
            for (String arg : args) {
                if ("--json".equals(arg)) {
                    json = true;
                } else {
                    positional.add(arg);
                }
            }
        }

        if (positional.size() < 2) {
            String cmd = positional.isEmpty() ? "lint" : positional.get(0).trim();
            if (json && isContractCommand(cmd)) {
                emitJson(out, cmd, 2, "error", "Missing project directory argument for " + cmd,
                        0L, "", List.of(new CliReportSchema.Finding("ERROR", "CLI_USAGE",
                                "Missing project directory argument", "", 0)), Map.of());
                return 2;
            }
            err.println("Usage: StudioCliRunner <lint|build|pack|test|bench|preflight|flow-graph"
                    + "|standalone-build|release-check|html-report|story-lint|perf-budget|l10n-audit>"
                    + " <projectDir> [outputPath] [--json]");
            return 2;
        }
        String cmd = positional.get(0).trim();
        Path projectDir = Path.of(positional.get(1)).toAbsolutePath().normalize();
        String[] posArgs = positional.toArray(String[]::new);
        long startNanos = System.nanoTime();
        try {
            return switch (cmd) {
                case "lint" -> runLint(projectDir, json, startNanos, out, err);
                case "build" -> runBuild(projectDir, posArgs, json, startNanos, out, err);
                case "pack" -> runPack(projectDir, posArgs, json, startNanos, out, err);
                case "test" -> runTest(projectDir, json, startNanos, out, err);
                case "bench" -> runBench(projectDir, json, startNanos, out, err);
                case "preflight" -> runPreflight(projectDir, out, err);
                case "flow-graph" -> runFlowGraph(projectDir, posArgs, out, err);
                case "standalone-build" -> runStandaloneBuild(projectDir, posArgs, out, err);
                case "release-check" -> runReleaseCheck(projectDir, out, err);
                case "html-report" -> runHtmlReport(projectDir, posArgs, out, err);
                case "story-lint" -> runStoryLint(projectDir, out);
                case "detective-verify" -> runDetectiveVerify(projectDir, out, err);
                case "perf-budget" -> PlaythroughBudgetCheck.run(projectDir, out, err);
                case "l10n-audit" -> LocalizationAudit.runCli(
                        json ? new String[] {projectDir.toString(), "--json"} : new String[] {projectDir.toString()},
                        out, err);
                case "mod-sdk" -> runModSdk(projectDir, posArgs, out, err);
                case "port" -> PortCli.run(projectDir, Arrays.copyOfRange(posArgs, 2, posArgs.length), out, err);
                default -> {
                    err.println("Unknown Studio CLI command: " + cmd);
                    yield 2;
                }
            };
        } catch (Exception ex) {
            long durationMs = elapsedMs(startNanos);
            if (json && isContractCommand(cmd)) {
                emitJson(out, cmd, 1, "error", "Studio CLI failed [" + cmd + "]: " + ex.getMessage(),
                        durationMs, "", List.of(new CliReportSchema.Finding("ERROR", "CLI_RUNTIME_ERROR",
                                String.valueOf(ex.getMessage()), "", 0)), Map.of());
            } else {
                err.println("Studio CLI failed [" + cmd + "]: " + ex.getMessage());
            }
            return 1;
        }
    }

    private static boolean isContractCommand(String cmd) {
        return "lint".equals(cmd) || "build".equals(cmd) || "pack".equals(cmd)
                || "test".equals(cmd) || "bench".equals(cmd);
    }

    private static int runLint(Path projectDir, boolean json, long startNanos, PrintStream out, PrintStream err) {
        VJavaLinter.LintReport report = VJavaLinter.lint(projectDir);
        int exit = report.hasErrors() ? 1 : 0;
        if (json) {
            List<CliReportSchema.Finding> findings = toCliFindings(report);
            Map<String, Object> metrics = new LinkedHashMap<>();
            metrics.put("errors", report.errorCount());
            metrics.put("warnings", report.warningCount());
            emitJson(out, "lint", exit, exit == 0 ? "ok" : "failed",
                    "Lint result: errors=" + report.errorCount() + ", warnings=" + report.warningCount(),
                    elapsedMs(startNanos), "", findings, metrics);
            return exit;
        }
        out.println("Lint result: errors=" + report.errorCount() + ", warnings=" + report.warningCount());
        if (report.hasErrors()) {
            report.issues().forEach(issue -> err.println(
                    "[" + issue.severity() + "] " + issue.code() + " (" + issue.sourceFile()
                            + ":" + issue.lineNumber() + "): " + issue.message()));
            return 1;
        }
        return 0;
    }

    private static int runBuild(
            Path projectDir, String[] args, boolean json, long startNanos, PrintStream out, PrintStream err)
            throws IOException {
        Path outputDir = args.length >= 3
                ? Path.of(args[2]).toAbsolutePath().normalize()
                : projectDir.resolve("build/standalone").normalize();
        if (!Files.isDirectory(projectDir)) {
            if (json) {
                emitJson(out, "build", 1, "failed", "Project directory not found: " + projectDir,
                        elapsedMs(startNanos), outputDir.toString(),
                        List.of(new CliReportSchema.Finding("ERROR", "PROJECT_NOT_FOUND",
                                "Project directory does not exist: " + projectDir, "", 0)), Map.of());
            } else {
                err.println("Project directory not found: " + projectDir);
            }
            return 1;
        }
        VJavaLinter.LintReport lint = VJavaLinter.lint(projectDir);
        if (lint.hasErrors()) {
            if (json) {
                emitJson(out, "build", 1, "failed",
                        "Build blocked by " + lint.errorCount() + " lint error(s)",
                        elapsedMs(startNanos), outputDir.toString(), toCliFindings(lint),
                        Map.of("errors", lint.errorCount(), "warnings", lint.warningCount()));
            } else {
                err.println("Build failed: " + lint.errorCount() + " lint error(s)");
            }
            return 1;
        }
        StandaloneBuilder.BuildResult result = StandaloneBuilder.build(projectDir, outputDir, null);
        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("packagedEntries", result.packagedEntries());
        if (json) {
            emitJson(out, "build", 0, "ok",
                    "Build complete: " + result.packagedEntries() + " entries",
                    elapsedMs(startNanos), result.vpakFile().toString(), List.of(), metrics);
        } else {
            out.println("Build complete: " + result.vpakFile()
                    + " (" + result.packagedEntries() + " entries)");
        }
        return 0;
    }

    private static int runPack(
            Path projectDir, String[] args, boolean json, long startNanos, PrintStream out, PrintStream err)
            throws IOException {
        Path outputVpak = args.length >= 3
                ? Path.of(args[2]).toAbsolutePath().normalize()
                : projectDir.resolve("build/game.vpak").normalize();
        if (!Files.isDirectory(projectDir)) {
            if (json) {
                emitJson(out, "pack", 1, "failed", "Project directory not found: " + projectDir,
                        elapsedMs(startNanos), outputVpak.toString(),
                        List.of(new CliReportSchema.Finding("ERROR", "PROJECT_NOT_FOUND",
                                "Project directory does not exist: " + projectDir, "", 0)), Map.of());
            } else {
                err.println("Project directory not found: " + projectDir);
            }
            return 1;
        }
        if (outputVpak.getParent() != null) {
            Files.createDirectories(outputVpak.getParent());
        }
        List<VpakArchiver.VpakEntryInfo> entries = VpakArchiver.pack(projectDir, outputVpak);
        long totalBytes = entries.stream().mapToLong(VpakArchiver.VpakEntryInfo::uncompressedSize).sum();
        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("entryCount", entries.size());
        metrics.put("uncompressedBytes", totalBytes);
        if (json) {
            emitJson(out, "pack", 0, "ok",
                    "Packed " + entries.size() + " entries into " + outputVpak.getFileName(),
                    elapsedMs(startNanos), outputVpak.toString(), List.of(), metrics);
        } else {
            out.println("Packed " + entries.size() + " entries to " + outputVpak);
        }
        return 0;
    }

    private static int runTest(Path projectDir, boolean json, long startNanos, PrintStream out, PrintStream err) {
        VJavaLinter.LintReport lint = VJavaLinter.lint(projectDir);
        if (lint.hasErrors()) {
            if (json) {
                emitJson(out, "test", 1, "failed",
                        "Test aborted due to " + lint.errorCount() + " lint error(s)",
                        elapsedMs(startNanos), "", toCliFindings(lint),
                        Map.of("errors", lint.errorCount()));
            } else {
                err.println("Test failed: " + lint.errorCount() + " lint error(s)");
            }
            return 1;
        }
        AutomatedPlaythroughRunner.PlaythroughReport playthrough = new AutomatedPlaythroughRunner()
                .run(projectDir, AutomatedPlaythroughRunner.ChoiceStrategy.FIRST_CHOICE, TEST_MAX_STEPS);
        int exit = playthrough.endedCleanly() ? 0 : 1;
        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("stepsExecuted", playthrough.stepsExecuted());
        metrics.put("dialogueCount", playthrough.dialogueCount());
        metrics.put("choicesTaken", playthrough.choicesTaken());
        metrics.put("labelCoveragePercent", playthrough.labelCoveragePercent());
        List<CliReportSchema.Finding> findings = new ArrayList<>();
        if (!playthrough.endedCleanly()) {
            findings.add(new CliReportSchema.Finding("ERROR", "PLAYTHROUGH_FAILED",
                    playthrough.terminationReason().orElse("Playthrough did not end cleanly"), "", 0));
        }
        String summary = playthrough.endedCleanly()
                ? "Playthrough passed in " + playthrough.stepsExecuted() + " steps"
                : "Playthrough failed: " + playthrough.terminationReason().orElse("incomplete");
        if (json) {
            emitJson(out, "test", exit, exit == 0 ? "ok" : "failed", summary,
                    elapsedMs(startNanos), "", findings, metrics);
        } else {
            out.println(summary);
        }
        return exit;
    }

    private static int runBench(Path projectDir, boolean json, long startNanos, PrintStream out, PrintStream err)
            throws IOException {
        if (!Files.isDirectory(projectDir)) {
            if (json) {
                emitJson(out, "bench", 1, "failed", "Project directory not found: " + projectDir,
                        elapsedMs(startNanos), "",
                        List.of(new CliReportSchema.Finding("ERROR", "PROJECT_NOT_FOUND",
                                "Project directory does not exist: " + projectDir, "", 0)), Map.of());
            } else {
                err.println("Project directory not found: " + projectDir);
            }
            return 1;
        }
        JsonObject report = new ShowcaseBenchmarkSuite(
                ShowcaseBenchmarkSuite.defaultScenes(), new ShowcaseBenchmarkSuite.SimulatedGpuProbe())
                .run(BENCH_FRAMES, BENCH_WARMUP);
        List<String> schemaErrors = ShowcaseBenchmarkSuite.validateReport(report);
        if (!schemaErrors.isEmpty()) {
            if (json) {
                emitJson(out, "bench", ShowcaseBenchmarkSuite.EXIT_INVALID_REPORT, "error",
                        "Benchmark report invalid: " + schemaErrors, elapsedMs(startNanos), "",
                        List.of(new CliReportSchema.Finding("ERROR", "BENCHMARK_SCHEMA_INVALID",
                                schemaErrors.toString(), "", 0)), Map.of());
            } else {
                err.println("Benchmark report invalid: " + schemaErrors);
            }
            return ShowcaseBenchmarkSuite.EXIT_INVALID_REPORT;
        }
        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("frames", BENCH_FRAMES);
        metrics.put("warmupFrames", BENCH_WARMUP);
        metrics.put("sceneCount", report.getAsJsonArray("scenes").size());
        if (json) {
            emitJson(out, "bench", 0, "ok",
                    "Benchmark completed (" + BENCH_FRAMES + " frames, "
                            + report.getAsJsonArray("scenes").size() + " scenes)",
                    elapsedMs(startNanos), "", List.of(), metrics);
        } else {
            out.println("Benchmark completed: scenes=" + report.getAsJsonArray("scenes").size()
                    + ", frames=" + BENCH_FRAMES);
        }
        return 0;
    }

    private static List<CliReportSchema.Finding> toCliFindings(VJavaLinter.LintReport report) {
        List<CliReportSchema.Finding> out = new ArrayList<>(report.issues().size());
        for (VJavaLinter.LintIssue issue : report.issues()) {
            out.add(new CliReportSchema.Finding(
                    issue.severity().name(),
                    issue.code(),
                    issue.message(),
                    issue.sourceFile(),
                    Math.max(0, issue.lineNumber())));
        }
        return out;
    }

    private static void emitJson(
            PrintStream out,
            String command,
            int exitCode,
            String status,
            String summary,
            long durationMs,
            String outputPath,
            List<CliReportSchema.Finding> findings,
            Map<String, Object> metrics
    ) {
        CliReportSchema.Report report = new CliReportSchema.Report(
                CliReportSchema.SCHEMA_VERSION,
                command,
                exitCode,
                status,
                summary,
                durationMs,
                outputPath,
                findings,
                metrics);
        out.println(report.toJson());
    }

    private static long elapsedMs(long startNanos) {
        return Math.max(0L, (System.nanoTime() - startNanos) / 1_000_000L);
    }

    /**
     * Prüft das Story-Flowchart auf Erreichbarkeit (NAR001–NAR003) und unerfüllbare Bedingungen (NAR004).
     *
     * @param projectDir Projektverzeichnis; Startlabel ist {@code start}
     * @param out        Ausgabe für Diagnosen
     * @return {@code 0} ohne Diagnosen, sonst {@code 1}
     * @throws IOException wenn Skripte nicht gelesen werden können
     */
    private static int runStoryLint(Path projectDir, PrintStream out) throws IOException {
        StoryGraph graph = StoryFlowchartExtractor.fromDirectory(projectDir);
        String entry = StoryFlowchartExtractor.labelKey("start");
        List<StoryReachabilityAnalyzer.Diagnostic> diagnostics = new ArrayList<>(
                StoryReachabilityAnalyzer.analyze(graph, entry));
        diagnostics.addAll(StoryGuardSatisfiability.analyze(graph, entry));
        for (StoryReachabilityAnalyzer.Diagnostic diagnostic : diagnostics) {
            out.println("[" + diagnostic.code() + "] " + diagnostic.nodeKey() + ": " + diagnostic.message());
        }
        out.println("Story lint result: diagnostics=" + diagnostics.size());
        return diagnostics.isEmpty() ? 0 : 1;
    }

    private static int runDetectiveVerify(Path projectDir, PrintStream out, PrintStream err) {
        DetectiveCaseVerifier.VerificationReport report = DetectiveCaseVerifier.verify(projectDir);
        for (DetectiveCaseVerifier.Diagnostic d : report.diagnostics()) {
            PrintStream target = d.severity() == DetectiveCaseVerifier.Severity.ERROR ? err : out;
            target.println("[" + d.severity() + "] " + d.code() + " (" + d.subject() + "): " + d.message());
        }
        out.println("Detective verify result: solvable=" + report.solvable()
                + ", diagnostics=" + report.diagnostics().size());
        return report.solvable() ? 0 : 1;
    }

    private static int runPreflight(Path projectDir, PrintStream out, PrintStream err) {
        ExportPreFlightChecker.PreFlightReport report = new ExportPreFlightChecker().check(projectDir);
        out.println(report.summaryMarkdown());
        if (!report.readyForRelease()) {
            err.println("Preflight checks failed.");
            return 1;
        }
        return 0;
    }

    private static int runModSdk(Path projectDir, String[] args, PrintStream out, PrintStream err)
            throws IOException {
        if (args.length < 3) {
            err.println("Missing output directory for mod-sdk");
            return 2;
        }
        ModSdkExporter.Result result = ModSdkExporter.export(projectDir, Path.of(args[2]).toAbsolutePath().normalize());
        out.println("Mod SDK written to " + result.root() + " (" + result.files().size() + " files)");
        return 0;
    }

    private static int runFlowGraph(Path projectDir, String[] args, PrintStream out, PrintStream err)
            throws IOException {
        if (args.length < 3) {
            err.println("Missing output file path for flow-graph");
            return 2;
        }
        Path outputFile = Path.of(args[2]).toAbsolutePath().normalize();
        if (outputFile.getParent() != null) {
            Files.createDirectories(outputFile.getParent());
        }
        VJavaAst.ProjectAst ast = ProjectScanner.scan(projectDir);
        ScriptFlowGraphExporter exporter = new ScriptFlowGraphExporter();
        ScriptFlowGraphExporter.FlowGraph graph = exporter.buildGraph(ast);
        String content = outputFile.toString().endsWith(".dot")
                ? exporter.toDot(graph)
                : exporter.toMermaid(graph);
        Files.writeString(outputFile, content, StandardCharsets.UTF_8);
        out.println("Exported flow graph to " + outputFile);
        return 0;
    }

    private static int runStandaloneBuild(Path projectDir, String[] args, PrintStream out, PrintStream err)
            throws IOException {
        if (args.length < 3) {
            err.println("Missing output directory path for standalone-build");
            return 2;
        }
        Path outputDir = Path.of(args[2]).toAbsolutePath().normalize();
        StandaloneBuilder.BuildResult result = StandaloneBuilder.build(projectDir, outputDir, null);
        out.println("Standalone build complete: " + result.vpakFile()
                + " (" + result.packagedEntries() + " entries)");
        return 0;
    }

    private static int runReleaseCheck(Path projectDir, PrintStream out, PrintStream err) throws IOException {
        StudioReportAndQaService.ReleaseReadinessReport report =
                new StudioReportAndQaService().evaluateReleaseReadiness(projectDir);
        out.println(report.summary());
        if (!report.ready()) {
            err.println("Release readiness check failed.");
            return 1;
        }
        return 0;
    }

    private static int runHtmlReport(Path projectDir, String[] args, PrintStream out, PrintStream err)
            throws IOException {
        if (args.length < 3) {
            err.println("Missing output HTML path for html-report");
            return 2;
        }
        Path outputHtml = Path.of(args[2]).toAbsolutePath().normalize();
        Path written = new StudioReportAndQaService().exportHtmlDashboard(projectDir, outputHtml);
        out.println("Generated HTML dashboard: " + written);
        return 0;
    }
}

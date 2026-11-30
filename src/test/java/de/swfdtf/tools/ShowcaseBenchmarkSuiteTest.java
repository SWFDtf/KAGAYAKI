package de.swfdtf.tools;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.Main;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #3026}: {@code --benchmark-suite --frames 1200} terminiert mit Exit-Code 0 und schreibt
 * einen schema-validen Report unter {@code build/reports/benchmark.json}.
 */
class ShowcaseBenchmarkSuiteTest {

    @Test
    void cliProcessWithBenchmarkSuiteAnd1200FramesExitsZeroAndWritesValidReport(@TempDir Path workDir)
            throws Exception {
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        Process process = new ProcessBuilder(java, "-cp", System.getProperty("java.class.path"),
                Main.class.getName(), "--benchmark-suite", "--frames", "1200")
                .directory(workDir.toFile()).redirectErrorStream(true).start();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        assertTrue(process.waitFor(300, TimeUnit.SECONDS), "Benchmark terminiert nicht");
        assertEquals(0, process.exitValue(), output);

        Path report = workDir.resolve("build/reports/benchmark.json");
        assertTrue(Files.isRegularFile(report), output);
        JsonObject json = JsonParser.parseString(Files.readString(report)).getAsJsonObject();
        assertEquals(List.of(), ShowcaseBenchmarkSuite.validateReport(json));
        assertEquals(1200, json.get("frames").getAsInt());
        assertEquals("headless-simulated", json.get("gpuMetricsSource").getAsString());
        assertEquals(4, json.getAsJsonArray("scenes").size());
        for (var scene : json.getAsJsonArray("scenes")) {
            JsonObject s = scene.getAsJsonObject();
            assertEquals(1200, s.get("frames").getAsInt());
            assertTrue(s.getAsJsonObject("drawCalls").get("total").getAsLong() >= 1200, s.toString());
            assertTrue(s.get("vramDeltaBytes").getAsLong() > 0, s.toString());
            assertTrue(s.getAsJsonObject("gc").has("pauseMs"));
        }
    }

    @Test
    void validatorRejectsSchemaViolations() throws Exception {
        JsonObject report = new ShowcaseBenchmarkSuite(List.of(ShowcaseBenchmarkSuite.defaultScenes().get(2)),
                new ShowcaseBenchmarkSuite.SimulatedGpuProbe()).run(60, 5);
        assertEquals(List.of(), ShowcaseBenchmarkSuite.validateReport(report));

        JsonObject broken = report.deepCopy();
        broken.addProperty("schema", "other");
        broken.getAsJsonArray("scenes").get(0).getAsJsonObject().getAsJsonObject("frameTimeMs")
                .addProperty("p99", -1);
        broken.getAsJsonArray("scenes").get(0).getAsJsonObject().remove("gc");
        List<String> errors = ShowcaseBenchmarkSuite.validateReport(broken);
        assertEquals(4, errors.size(), errors.toString());
        assertTrue(errors.stream().anyMatch(e -> e.contains("gc fehlt")), errors.toString());

        JsonObject noScenes = report.deepCopy();
        noScenes.remove("scenes");
        assertFalse(ShowcaseBenchmarkSuite.validateReport(noScenes).isEmpty());
    }

    @Test
    void frameStatsUseNearestRankPercentiles() {
        long[] nanos = new long[100];
        for (int i = 0; i < 100; i++) {
            nanos[i] = (100 - i) * 1_000_000L;
        }
        ShowcaseBenchmarkSuite.FrameStats stats = ShowcaseBenchmarkSuite.FrameStats.of(nanos);
        assertEquals(1.0, stats.min(), 1e-9);
        assertEquals(50.5, stats.avg(), 1e-9);
        assertEquals(95.0, stats.p95(), 1e-9);
        assertEquals(99.0, stats.p99(), 1e-9);
        assertEquals(100.0, stats.max(), 1e-9);
    }

    @Test
    void invalidArgumentsGiveUsageExitCode(@TempDir Path dir) {
        assertEquals(ShowcaseBenchmarkSuite.EXIT_USAGE, ShowcaseBenchmarkSuite.runCli(
                new String[] {"--benchmark-suite", "--frames", "zero"}, dir, new PrintStream(
                        OutputStream.nullOutputStream())));
        assertTrue(ShowcaseBenchmarkSuite.isRequested(new String[] {"--benchmark-suite"}));
        assertFalse(ShowcaseBenchmarkSuite.isRequested(new String[] {"--studio"}));
    }
}

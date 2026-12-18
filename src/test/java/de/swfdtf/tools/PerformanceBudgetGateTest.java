package de.swfdtf.tools;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.graphics.MultiDrawIndirectBatcher;
import de.swfdtf.tools.PerformanceBudgetGate.Baseline;
import de.swfdtf.tools.PerformanceBudgetGate.Finding;
import de.swfdtf.tools.PerformanceBudgetGate.Measurement;
import de.swfdtf.tools.PerformanceBudgetGate.Status;
import de.swfdtf.tools.PerformanceBudgetGate.Verdict;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #3232}: Die künstliche 10-%-Verlangsamung im Batch-Aufbau wird vom Benchmark-Gate zuverlässig
 * erkannt; Einbrüche über 5 % sind Build-Fehler, Schwankungen darunter nicht. Zusätzlich {@code #3231}: das
 * Varianz-Kriterium des JMH-Profils (< 3 %).
 */
class PerformanceBudgetGateTest {

    private static final String BATCH = "de.swfdtf.tools.EngineHotPathBenchmark.batchBuild";
    private static final String LEXER = "de.swfdtf.tools.EngineHotPathBenchmark.lexer";
    private static final String ENV = "Mac OS X/aarch64/8 cores/java 21";

    private static Measurement m(String name, String mode, double score, double cvPercent, double alloc) {
        return new Measurement(name, mode, "us/op", score, cvPercent, alloc);
    }

    private static String jmhJson(List<Measurement> measurements) {
        JsonArray array = new JsonArray();
        for (Measurement m : measurements) {
            JsonObject entry = new JsonObject();
            entry.addProperty("benchmark", m.benchmark());
            entry.addProperty("mode", m.mode());
            JsonObject primary = new JsonObject();
            primary.addProperty("score", m.score());
            primary.addProperty("scoreUnit", m.unit());
            double spread = m.score() * m.relativeStdDevPercent() / 100.0;
            JsonArray fork = new JsonArray();
            fork.add(m.score() - spread);
            fork.add(m.score() + spread);
            JsonArray raw = new JsonArray();
            raw.add(fork);
            primary.add("rawData", raw);
            entry.add("primaryMetric", primary);
            if (!Double.isNaN(m.allocBytesPerOp())) {
                JsonObject secondary = new JsonObject();
                JsonObject norm = new JsonObject();
                norm.addProperty("score", m.allocBytesPerOp());
                secondary.add("·gc.alloc.rate.norm", norm);
                entry.add("secondaryMetrics", secondary);
            }
            array.add(entry);
        }
        return new GsonBuilder().setPrettyPrinting().create().toJson(array);
    }

    private static Baseline baselineOf(List<Measurement> list) {
        return PerformanceBudgetGate.parseBaseline(PerformanceBudgetGate.baselineJson(list, ENV, 5.0));
    }

    private static Verdict gate(List<Measurement> baseline, List<Measurement> current) {
        return PerformanceBudgetGate.compare(PerformanceBudgetGate.parseJmh(jmhJson(current)), baselineOf(baseline),
                ENV, false);
    }

    @Test
    void parsesJmhProfileWithAllocationAndVariance() {
        List<Measurement> parsed = PerformanceBudgetGate.parseJmh(
                jmhJson(List.of(m(BATCH, "avgt", 100.0, 2.0, 48.0), m(LEXER, "thrpt", 500.0, 0.0, Double.NaN))));
        assertEquals(2, parsed.size());
        assertEquals(100.0, parsed.get(0).score(), 1e-9);
        assertEquals(48.0, parsed.get(0).allocBytesPerOp(), 1e-9);
        assertEquals(2.0 * Math.sqrt(2.0), parsed.get(0).relativeStdDevPercent(), 1e-6);
        assertTrue(Double.isNaN(parsed.get(1).allocBytesPerOp()));
        assertTrue(parsed.get(1).higherIsBetter());
        assertThrows(IllegalArgumentException.class, () -> PerformanceBudgetGate.parseJmh("{}"));
    }

    @Test
    void variancePercentBelowThreeIsAccepted() {
        List<Measurement> ok = PerformanceBudgetGate.parseJmh(jmhJson(List.of(m(BATCH, "avgt", 100.0, 2.0, 0.0))));
        assertTrue(PerformanceBudgetGate.varianceViolations(ok, PerformanceBudgetGate.MAX_VARIANCE_PERCENT)
                .isEmpty());
        List<Measurement> bad = PerformanceBudgetGate.parseJmh(jmhJson(List.of(m(BATCH, "avgt", 100.0, 3.0, 0.0))));
        assertEquals(1, PerformanceBudgetGate.varianceViolations(bad, PerformanceBudgetGate.MAX_VARIANCE_PERCENT)
                .size());
    }

    @Test
    void tenPercentSlowdownInBatchBuildFailsTheGate() {
        List<Measurement> base = List.of(m(BATCH, "avgt", 100.0, 1.0, 0.0), m(LEXER, "avgt", 50.0, 1.0, 0.0));
        List<Measurement> slowed = List.of(m(BATCH, "avgt", 110.0, 1.0, 0.0), m(LEXER, "avgt", 50.0, 1.0, 0.0));
        Verdict verdict = gate(base, slowed);
        assertFalse(verdict.passed());
        Finding finding = verdict.findings().stream().filter(f -> f.benchmark().equals(BATCH)).findFirst()
                .orElseThrow();
        assertEquals(Status.REGRESSION, finding.status());
        assertEquals(10.0, finding.regressionPercent(), 1e-6);
        assertTrue(PerformanceBudgetGate.describe(verdict).contains("FEHLGESCHLAGEN"));
    }

    @Test
    void changesWithinFivePercentPassAndImprovementsAreInformational() {
        List<Measurement> base = List.of(m(BATCH, "avgt", 100.0, 1.0, 0.0), m(LEXER, "avgt", 50.0, 1.0, 0.0));
        Verdict within = gate(base, List.of(m(BATCH, "avgt", 104.9, 1.0, 0.0), m(LEXER, "avgt", 50.0, 1.0, 0.0)));
        assertTrue(within.passed());
        Verdict over = gate(base, List.of(m(BATCH, "avgt", 105.1, 1.0, 0.0), m(LEXER, "avgt", 50.0, 1.0, 0.0)));
        assertFalse(over.passed());
        Verdict faster = gate(base, List.of(m(BATCH, "avgt", 80.0, 1.0, 0.0), m(LEXER, "avgt", 50.0, 1.0, 0.0)));
        assertTrue(faster.passed());
        assertEquals(Status.IMPROVED, faster.findings().get(0).status());
    }

    @Test
    void throughputModeFailsWhenScoreDrops() {
        List<Measurement> base = List.of(m(LEXER, "thrpt", 1000.0, 1.0, 0.0));
        assertFalse(gate(base, List.of(m(LEXER, "thrpt", 900.0, 1.0, 0.0))).passed());
        assertTrue(gate(base, List.of(m(LEXER, "thrpt", 1200.0, 1.0, 0.0))).passed());
    }

    @Test
    void allocationGrowthAndMissingBenchmarkFail() {
        List<Measurement> base = List.of(m(BATCH, "avgt", 100.0, 1.0, 10_000.0));
        Verdict alloc = gate(base, List.of(m(BATCH, "avgt", 100.0, 1.0, 12_000.0)));
        assertEquals(Status.ALLOCATION_REGRESSION, alloc.findings().get(0).status());
        assertFalse(alloc.passed());
        assertTrue(gate(base, List.of(m(BATCH, "avgt", 100.0, 1.0, 10_400.0))).passed(), "unter 5 %");
        List<Measurement> tiny = List.of(m(BATCH, "avgt", 100.0, 1.0, 256.0));
        assertTrue(gate(tiny, List.of(m(BATCH, "avgt", 100.0, 1.0, 342.0))).passed(), "Rauschen kleiner Allokationen");
        Verdict missing = gate(base, List.of(m(LEXER, "avgt", 1.0, 1.0, 0.0)));
        assertEquals(Status.MISSING, missing.findings().get(0).status());
        assertFalse(missing.passed());
    }

    @Test
    void foreignEnvironmentSkipsUnlessStrict() {
        Baseline baseline = baselineOf(List.of(m(BATCH, "avgt", 100.0, 1.0, 0.0)));
        List<Measurement> slow = PerformanceBudgetGate.parseJmh(jmhJson(List.of(m(BATCH, "avgt", 200.0, 1.0, 0.0))));
        Verdict skipped = PerformanceBudgetGate.compare(slow, baseline, "Linux/amd64/4 cores/java 21", false);
        assertTrue(skipped.skipped());
        assertTrue(skipped.passed());
        assertFalse(PerformanceBudgetGate.compare(slow, baseline, "Linux/amd64/4 cores/java 21", true).passed());
    }

    @Test
    void cliReturnsExitCodeTwoOnRegression(@TempDir Path dir) throws IOException {
        String env = PerformanceBudgetGate.environment();
        Path profile = dir.resolve("profile.json");
        Path baseline = dir.resolve("perf/baseline.json");
        Files.writeString(profile, jmhJson(List.of(m(BATCH, "avgt", 100.0, 1.0, 10.0))), StandardCharsets.UTF_8);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);
        assertEquals(0, PerformanceBudgetGate.runCli(new String[] {"update", profile.toString(),
                baseline.toString()}, out));
        assertTrue(Files.readString(baseline).contains(env));
        assertEquals(0, PerformanceBudgetGate.runCli(new String[] {"compare", profile.toString(),
                baseline.toString()}, out));
        Files.writeString(profile, jmhJson(List.of(m(BATCH, "avgt", 110.0, 1.0, 10.0))), StandardCharsets.UTF_8);
        assertEquals(PerformanceBudgetGate.EXIT_REGRESSION, PerformanceBudgetGate.runCli(
                new String[] {"compare", profile.toString(), baseline.toString()}, out));
        assertEquals(0, PerformanceBudgetGate.runCli(new String[] {"variance", profile.toString()}, out));
        assertEquals(PerformanceBudgetGate.EXIT_USAGE, PerformanceBudgetGate.runCli(new String[] {"x"}, out));
    }

    /**
     * Echte Messung: derselbe Batch-Aufbau (4096 Sprites, 8 Buckets) einmal normal und einmal mit exakt 10 % mehr
     * Arbeit (11 statt 10 Frames je Probe). Beste Zeit aus 60 Proben je Seite, 10 Wiederholungen; das Gate muss die
     * Verlangsamung jedes Mal erkennen und die unveränderte Arbeitslast nie melden. Harte Aussagen nur bei ruhiger
     * Maschine (mindestens 8 Kerne und Load-Average unter 0,5 je Kern), sonst werden nur die Messwerte ausgegeben.
     */
    @Test
    void artificialTenPercentSlowdownInRealBatchBuildIsDetectedReliably() {
        MultiDrawIndirectBatcher batcher = new MultiDrawIndirectBatcher(4_096, 8,
                new MultiDrawIndirectBatcher.RecordingBackend(64));
        for (int i = 0; i < 8; i++) {
            batcher.registerMaterial("sprite" + i, i);
        }
        long sink = 0;
        for (int i = 0; i < 300; i++) {
            sink += buildFrames(batcher, 10);
        }
        int rounds = 10;
        int detected = 0;
        int falsePositives = 0;
        List<String> lines = new ArrayList<>();
        for (int round = 0; round < rounds; round++) {
            double reference = bestOf(batcher, 10, 60);
            double unchanged = bestOf(batcher, 10, 60);
            double slowed = bestOf(batcher, 11, 60);
            Baseline baseline = baselineOf(List.of(m(BATCH, "avgt", reference / 1000.0, 1.0, Double.NaN)));
            boolean flaggedSlow = !PerformanceBudgetGate.compare(PerformanceBudgetGate.parseJmh(jmhJson(List.of(
                    m(BATCH, "avgt", slowed / 1000.0, 1.0, Double.NaN)))), baseline, ENV, false).passed();
            boolean flaggedSame = !PerformanceBudgetGate.compare(PerformanceBudgetGate.parseJmh(jmhJson(List.of(
                    m(BATCH, "avgt", unchanged / 1000.0, 1.0, Double.NaN)))), baseline, ENV, false).passed();
            detected += flaggedSlow ? 1 : 0;
            falsePositives += flaggedSame ? 1 : 0;
            lines.add(String.format("Runde %d: Referenz %.0f ns, unverändert %.0f ns (%+.2f %%), verlangsamt %.0f ns "
                    + "(%+.2f %%)", round, reference, unchanged, (unchanged / reference - 1) * 100, slowed,
                    (slowed / reference - 1) * 100));
        }
        lines.forEach(System.out::println);
        System.out.println("Batch-Aufbau +10 %: erkannt " + detected + "/" + rounds + ", Fehlalarme " + falsePositives
                + "/" + rounds + " (sink " + sink + ")");
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        if (cores >= 8 && load >= 0 && load < 0.5 * cores) {
            assertEquals(rounds, detected, "10 %-Verlangsamung nicht in jeder Runde erkannt");
            assertEquals(0, falsePositives, "Gate meldet unveränderte Arbeitslast");
        }
    }

    private static double bestOf(MultiDrawIndirectBatcher batcher, int frames, int samples) {
        double best = Double.MAX_VALUE;
        for (int s = 0; s < samples; s++) {
            long start = System.nanoTime();
            long sink = buildFrames(batcher, frames);
            long elapsed = System.nanoTime() - start;
            if (sink == Long.MIN_VALUE) {
                throw new AssertionError();
            }
            best = Math.min(best, elapsed);
        }
        return best;
    }

    private static long buildFrames(MultiDrawIndirectBatcher batcher, int frames) {
        long calls = 0;
        for (int f = 0; f < frames; f++) {
            batcher.beginFrame();
            for (int i = 0; i < 4_096; i++) {
                batcher.submit(i % 8, i, i * 0.5f, 16f, 16f, 0f, 0, 0xFFFFFFFF, 0.5f);
            }
            calls += batcher.endFrame();
        }
        return calls;
    }
}

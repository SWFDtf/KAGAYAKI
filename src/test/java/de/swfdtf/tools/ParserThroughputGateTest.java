package de.swfdtf.tools;

import de.swfdtf.tools.PerformanceBudgetGate.Finding;
import de.swfdtf.tools.PerformanceBudgetGate.Measurement;
import de.swfdtf.tools.PerformanceBudgetGate.Status;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Grenzwerte des Parser-Durchsatz-Gates ({@code #5302}): Ein Rückgang von mehr als 10 % schlägt fehl,
 * bis einschließlich 10 % besteht er; ein fehlender Benchmark wird gemeldet.
 */
class ParserThroughputGateTest {

    private static final String BENCH = "de.swfdtf.parser.ParserBenchmarks.parse";
    private static final double THRESHOLD = 10.0;

    @Test
    void dropOfTenPointOneFractionFails() {
        assertEquals(Status.REGRESSION, verdictFor(89.9).findings().get(0).status());
    }

    @Test
    void dropOfNinePointNineFractionPasses() {
        assertEquals(Status.OK, verdictFor(90.1).findings().get(0).status());
    }

    @Test
    void exactlyTenPercentDropPasses() {
        assertEquals(Status.OK, verdictFor(90.0).findings().get(0).status());
    }

    @Test
    void missingBenchmarkIsReported() {
        PerformanceBudgetGate.Baseline baseline = baseline(100.0);
        PerformanceBudgetGate.Verdict verdict = PerformanceBudgetGate.compare(
                List.of(measurement("de.swfdtf.parser.ParserBenchmarks.lexer", 300.0)), baseline,
                PerformanceBudgetGate.environment(), false);
        Finding f = verdict.findings().get(0);
        assertEquals(Status.MISSING, f.status());
        assertEquals(BENCH, f.benchmark());
    }

    private static PerformanceBudgetGate.Verdict verdictFor(double currentScore) {
        return PerformanceBudgetGate.compare(List.of(measurement(BENCH, currentScore)), baseline(100.0),
                PerformanceBudgetGate.environment(), false);
    }

    private static PerformanceBudgetGate.Baseline baseline(double score) {
        String json = PerformanceBudgetGate.baselineJson(List.of(measurement(BENCH, score)),
                PerformanceBudgetGate.environment(), THRESHOLD);
        return PerformanceBudgetGate.parseBaseline(json);
    }

    private static Measurement measurement(String name, double score) {
        return new Measurement(name, "thrpt", "ops/s", score, 0.0, Double.NaN);
    }
}

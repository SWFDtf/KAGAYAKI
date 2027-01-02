package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die Auswertungslogik von {@link GcPauseBudgetRunner} ({@code #3256}): Trennung zwischen
 * Stop-the-World-Pausen und nebenläufigen Zyklen, Budgetprüfung, Konfigurationsvalidierung sowie
 * Parsing der Kind-JVM-Ausgabe. Der maschinenabhängige 60-Sekunden-ZGC-Lauf liegt im separaten
 * Gradle-Task {@code gcPauseBudgetTest} (nicht Teil von {@code check}).
 */
class GcPauseBudgetRunnerTest {

    @Test
    void classifiesStopTheWorldPausesVersusConcurrentCycles() {
        assertTrue(GcPauseBudgetRunner.isStopTheWorldPause("ZGC Pauses"));
        assertTrue(GcPauseBudgetRunner.isStopTheWorldPause("ZGC Minor Pauses"));
        assertTrue(GcPauseBudgetRunner.isStopTheWorldPause("ZGC Major Pauses"));
        assertTrue(GcPauseBudgetRunner.isStopTheWorldPause("G1 Young Generation"));
        assertTrue(GcPauseBudgetRunner.isStopTheWorldPause("G1 Old Generation"));

        assertFalse(GcPauseBudgetRunner.isStopTheWorldPause("ZGC Cycles"));
        assertFalse(GcPauseBudgetRunner.isStopTheWorldPause("ZGC Minor Cycles"));
        assertFalse(GcPauseBudgetRunner.isStopTheWorldPause("ZGC Major Cycles"));
        assertFalse(GcPauseBudgetRunner.isStopTheWorldPause("G1 Concurrent GC"));
        assertFalse(GcPauseBudgetRunner.isStopTheWorldPause(""));
    }

    @Test
    void evaluatesPauseBudgetStrictly() {
        assertTrue(GcPauseBudgetRunner.evaluateBudget(0.45, GcPauseBudgetRunner.DEFAULT_ZGC_MAX_PAUSE_MS));
        assertTrue(GcPauseBudgetRunner.evaluateBudget(2.0, GcPauseBudgetRunner.DEFAULT_ZGC_MAX_PAUSE_MS));
        assertFalse(GcPauseBudgetRunner.evaluateBudget(2.01, GcPauseBudgetRunner.DEFAULT_ZGC_MAX_PAUSE_MS));
        assertFalse(GcPauseBudgetRunner.evaluateBudget(-0.1, 2.0));
        assertFalse(GcPauseBudgetRunner.evaluateBudget(Double.NaN, 2.0));
        assertFalse(GcPauseBudgetRunner.evaluateBudget(0.5, 0.0));
    }

    @Test
    void rejectsInvalidConfigParameters() {
        assertThrows(IllegalArgumentException.class,
                () -> new GcPauseBudgetRunner.Config(Duration.ZERO, 2.0, true));
        assertThrows(IllegalArgumentException.class,
                () -> new GcPauseBudgetRunner.Config(Duration.ofSeconds(1), 0.0, true));
        assertThrows(IllegalArgumentException.class,
                () -> new GcPauseBudgetRunner.Config(Duration.ofSeconds(1), Double.NaN, false));
    }

    @Test
    void parsesPassingAndFailingChildOutput() {
        String passOutput = "summary\n"
                + "GC_REPORT collector=ZGC elapsedMs=60012 iterations=123456 pauseCount=42 "
                + "cycles=10 maxPauseMs=0.4500 p99PauseMs=0.0360 maxSafepointMs=1.2000 passed=true\n";
        GcPauseBudgetRunner.Report pass = GcPauseBudgetRunner.parseChildOutput(
                GcPauseBudgetRunner.Collector.OTHER, 2.0, passOutput, 0);
        assertEquals(GcPauseBudgetRunner.Collector.ZGC, pass.collector());
        assertEquals(60_012L, pass.elapsedMs());
        assertEquals(123_456L, pass.iterations());
        assertEquals(42, pass.pauseCount());
        assertEquals(10, pass.concurrentCycleCount());
        assertEquals(0.45, pass.maxPauseMs(), 1e-6);
        assertEquals(0.036, pass.p99PauseMs(), 1e-6);
        assertEquals(1.2, pass.maxSafepointMs(), 1e-6);
        assertTrue(pass.passed());

        String failOutput = "GC_REPORT collector=ZGC elapsedMs=60027 iterations=35310122 pauseCount=18789 "
                + "cycles=6083 maxPauseMs=3.8800 p99PauseMs=0.0360 maxSafepointMs=30.1310 passed=false\n";
        GcPauseBudgetRunner.Report overBudget = GcPauseBudgetRunner.parseChildOutput(
                GcPauseBudgetRunner.Collector.ZGC, 2.0, failOutput, 0);
        assertFalse(overBudget.passed());

        GcPauseBudgetRunner.Report nonZeroExit = GcPauseBudgetRunner.parseChildOutput(
                GcPauseBudgetRunner.Collector.G1, 2.0, passOutput, 1);
        assertFalse(nonZeroExit.passed());

        assertThrows(IllegalStateException.class,
                () -> GcPauseBudgetRunner.parseChildOutput(GcPauseBudgetRunner.Collector.ZGC, 2.0, "no report", 1));
    }
}

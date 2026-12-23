package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Reproduzierbarer Fuzz-Lauf mit fester Iterationszahl (#1344): je Ziel genau 5.000 Ausführungen über einen festen
 * Seed. Das Zeitbudget ist bewusst großzügig, damit allein {@code maxExecutions} die Laufzeit begrenzt und der Lauf
 * unabhängig von der Last des Rechners identisch bleibt.
 */
@Timeout(300)
class DslFuzzerIterationsTest {

    private static final long FIXED_SEED = 1344L;
    private static final long ITERATIONS = 5_000L;

    @Test
    void fiveThousandIterationsPerTargetWithFixedSeedReportNoFindings() {
        for (DslFuzzer.FuzzTarget target : DslFuzzer.defaultTargets()) {
            DslFuzzer.Report report = DslFuzzer.fuzz(target, new DslFuzzer.Options(FIXED_SEED,
                    Duration.ofMinutes(10), ITERATIONS, Duration.ofSeconds(5)));
            assertEquals(ITERATIONS, report.executions(), target.name() + " Iterationszahl");
            assertTrue(report.findings().isEmpty(), target.name() + ": " + report.findings());
        }
    }
}

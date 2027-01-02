package de.swfdtf.net;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5061}: Bei steigender RTT erhöht {@link AdaptiveInputDelay} den Input-Delay automatisch,
 * sodass tiefe Rollbacks über 6 Ticks unter 1 % bleiben.
 */
class AdaptiveInputDelayTest {

    @Test
    void raisesInputDelayUnderRisingRttSoDeepRollbacksStayBelowOnePercent() {
        AdaptiveInputDelay tuner = new AdaptiveInputDelay();
        double tickMs = tuner.config().tickDurationMillis();
        Random rnd = new Random(5061);

        int totalFrames = 6_000;
        int fixedDelayDeepRollbacks = 0;
        int fixedDelay = 1;
        int initialDelay = -1;
        int highRttDelay = -1;

        for (int frame = 0; frame < totalFrames; frame++) {
            // RTT steigt über 100 s von 40 ms auf 320 ms inkl. Sprung bei Frame 2000 und realistischem Jitter
            double progress = (double) frame / totalFrames;
            double baseRtt = 40.0 + progress * 240.0 + (frame >= 2_000 ? 40.0 : 0.0);
            double jitter = Math.max(-12.0, Math.min(12.0, rnd.nextGaussian() * 5.0));
            double measuredRtt = Math.max(10.0, baseRtt + jitter);
            double actualOneWayMs = 0.5 * measuredRtt;

            // Realistisch: zuerst beobachteten Rollback dieses Frames mit aktuellem Delay verbuchen, dann RTT-Update
            int rollbackTicks = Math.max(0, (int) Math.ceil(actualOneWayMs / tickMs) - tuner.currentDelayTicks());
            tuner.recordObservedRollback(rollbackTicks);
            tuner.updateRtt(measuredRtt);

            int fixedRollback = Math.max(0, (int) Math.ceil(actualOneWayMs / tickMs) - fixedDelay);
            if (fixedRollback > 6) {
                fixedDelayDeepRollbacks++;
            }

            if (frame == 120) {
                initialDelay = tuner.currentDelayTicks();
            }
            if (frame == totalFrames - 1) {
                highRttDelay = tuner.currentDelayTicks();
            }
        }

        assertTrue(initialDelay <= 2, "Bei niedriger RTT muss der Delay klein bleiben: " + initialDelay);
        assertTrue(highRttDelay >= 5, "Bei hoher RTT muss der Delay deutlich steigen: " + highRttDelay);
        assertTrue(tuner.delayIncreases() > 0);
        assertTrue(tuner.deepRollbackRatio() < 0.01,
                "Anteil Rollbacks > 6 Ticks muss unter 1 % liegen, war: "
                        + (tuner.deepRollbackRatio() * 100.0) + " % ("
                        + tuner.deepRollbacks() + "/" + totalFrames + ")");
        assertTrue((double) fixedDelayDeepRollbacks / totalFrames > 0.25,
                "Kontrollprüfung: ohne Autotuning treten bei hoher RTT zahlreiche tiefe Rollbacks auf");
    }

    @Test
    void lowersDelayWithHysteresisWhenRttImproves() {
        AdaptiveInputDelay.Config cfg = new AdaptiveInputDelay.Config(1000.0 / 60.0, 0, 10, 3, 6, 2.0, 30);
        AdaptiveInputDelay tuner = new AdaptiveInputDelay(cfg);

        for (int i = 0; i < 60; i++) {
            tuner.updateRtt(260.0);
        }
        int peakDelay = tuner.currentDelayTicks();
        assertTrue(peakDelay >= 5);

        // Einzelner Ausreißer nach unten senkt noch nicht
        tuner.updateRtt(30.0);
        assertEquals(peakDelay, tuner.currentDelayTicks());

        // Anhaltend niedrige RTT senkt schrittweise wieder auf minDelay ab
        for (int i = 0; i < 400; i++) {
            tuner.updateRtt(30.0);
        }
        assertEquals(0, tuner.currentDelayTicks());
        assertTrue(tuner.delayDecreases() > 0);
    }

    @Test
    void rejectsInvalidConfigAndNegativeMetrics() {
        assertThrows(IllegalArgumentException.class,
                () -> new AdaptiveInputDelay.Config(0.0, 0, 8, 3, 6, 2.0, 30));
        assertThrows(IllegalArgumentException.class,
                () -> new AdaptiveInputDelay.Config(16.6, 5, 3, 2, 6, 2.0, 30));
        AdaptiveInputDelay tuner = new AdaptiveInputDelay();
        assertThrows(IllegalArgumentException.class, () -> tuner.updateRtt(-5.0));
        assertThrows(IllegalArgumentException.class, () -> tuner.recordObservedRollback(-1));
    }
}

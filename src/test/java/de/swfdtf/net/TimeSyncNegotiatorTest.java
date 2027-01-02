package de.swfdtf.net;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.Deque;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5062}: Frame-Advantage-Ausgleich hält die mittlere Frame-Advantage-Differenz zwischen zwei
 * Peers trotz Uhrdrift und Anfangsvorsprung unter 1 Tick.
 */
class TimeSyncNegotiatorTest {

    private record WirePacket(long deliverAtMicros, long tick, double localAdvantage) {
    }

    @Test
    void keepsMeanFrameAdvantageDifferenceUnderOneTickDespiteClockDrift() {
        double baseTickMs = 1000.0 / 60.0;
        long oneWayMicros = 40_000L; // 80 ms RTT

        // Peer A läuft 1,5 % schneller als Peer B und startet 4 Ticks im Voraus.
        double syncedMeanDiff = simulateSession(true, baseTickMs, oneWayMicros, 0.985, 1.0, 4, 3_600);
        double unsyncedMeanDiff = simulateSession(false, baseTickMs, oneWayMicros, 0.985, 1.0, 4, 3_600);

        assertTrue(syncedMeanDiff < 1.0,
                "Mittlere Frame-Advantage-Differenz muss unter 1 Tick bleiben, war: " + syncedMeanDiff);
        assertTrue(unsyncedMeanDiff > 15.0,
                "Kontrollprüfung: ohne Ausgleich driften Peers stark auseinander, war: " + unsyncedMeanDiff);
    }

    @Test
    void recommendsStallAboveThresholdAndResetsCleanly() {
        TimeSyncNegotiator neg = new TimeSyncNegotiator();
        for (int i = 0; i < 8; i++) {
            neg.recordObservation(100 + i, 94 + i, -2.0);
        }
        // avgLocal = 6, avgRemote = -2 -> diff = 4.0 >= stallThreshold (2.5)
        assertEquals(4.0, neg.frameAdvantageDiff(), 1.0e-9);
        assertTrue(neg.shouldStallFrame());
        neg.recordStall();
        assertEquals(1L, neg.stalledFrames());
        assertEquals(neg.config().windowSize(), neg.stallCooldownRemaining());
        assertTrue(!neg.shouldStallFrame());
        assertTrue(neg.recommendedTickScale() < 1.0);
        assertTrue(neg.slowedFrames() > 0L);

        neg.reset();
        assertEquals(0L, neg.observations());
        assertEquals(0.0, neg.frameAdvantageDiff(), 1.0e-9);
        assertEquals(1.0, neg.recommendedTickScale(), 1.0e-9);
    }

    @Test
    void rejectsInvalidConfigAndInputs() {
        assertThrows(IllegalArgumentException.class, () -> new TimeSyncNegotiator.Config(1, 0.2, 0.04, 0.05, 2.0));
        assertThrows(IllegalArgumentException.class, () -> new TimeSyncNegotiator.Config(8, 0.2, 0.04, 0.50, 2.0));
        TimeSyncNegotiator neg = new TimeSyncNegotiator();
        assertThrows(IllegalArgumentException.class, () -> neg.recordObservation(1, 0, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> neg.recommendedTickDurationMillis(0.0));
    }

    private static double simulateSession(
            boolean enabled,
            double baseTickMs,
            long oneWayMicros,
            double clockFactorA,
            double clockFactorB,
            long initialLeadA,
            int totalTicksB) {
        TimeSyncNegotiator negA = new TimeSyncNegotiator();
        TimeSyncNegotiator negB = new TimeSyncNegotiator();
        Deque<WirePacket> toB = new ArrayDeque<>();
        Deque<WirePacket> toA = new ArrayDeque<>();

        long tickA = initialLeadA;
        long tickB = 0L;
        long lastRemoteTickA = 0L;
        double lastRemoteAdvA = -initialLeadA;
        long lastRemoteTickB = initialLeadA;
        double lastRemoteAdvB = initialLeadA;

        long nextTimeA = 0L;
        long nextTimeB = 0L;
        double absDiffSum = 0.0;
        int samples = 0;

        while (tickB < totalTicksB) {
            if (nextTimeA <= nextTimeB) {
                while (!toA.isEmpty() && toA.peekFirst().deliverAtMicros() <= nextTimeA) {
                    WirePacket p = toA.removeFirst();
                    lastRemoteTickA = p.tick();
                    lastRemoteAdvA = p.localAdvantage();
                }
                negA.recordObservation(tickA, lastRemoteTickA, lastRemoteAdvA);
                if (tickB >= 60) {
                    absDiffSum += Math.abs(negA.frameAdvantageDiff());
                    samples++;
                }
                double stepMs = enabled ? negA.recommendedTickDurationMillis(baseTickMs) : baseTickMs;
                if (enabled && negA.shouldStallFrame()) {
                    // Genau einen Frame pausieren und Cooldown aktivieren, um Übersteuern zu verhindern
                    negA.recordStall();
                    nextTimeA += Math.round(baseTickMs * clockFactorA * 1000.0);
                    continue;
                }
                toB.addLast(new WirePacket(nextTimeA + oneWayMicros, tickA, negA.lastLocalAdvantage()));
                tickA++;
                nextTimeA += Math.round(stepMs * clockFactorA * 1000.0);
            } else {
                while (!toB.isEmpty() && toB.peekFirst().deliverAtMicros() <= nextTimeB) {
                    WirePacket p = toB.removeFirst();
                    lastRemoteTickB = p.tick();
                    lastRemoteAdvB = p.localAdvantage();
                }
                negB.recordObservation(tickB, lastRemoteTickB, lastRemoteAdvB);
                double stepMs = enabled ? negB.recommendedTickDurationMillis(baseTickMs) : baseTickMs;
                if (enabled && negB.shouldStallFrame()) {
                    negB.recordStall();
                    nextTimeB += Math.round(baseTickMs * clockFactorB * 1000.0);
                    continue;
                }
                toA.addLast(new WirePacket(nextTimeB + oneWayMicros, tickB, negB.lastLocalAdvantage()));
                tickB++;
                nextTimeB += Math.round(stepMs * clockFactorB * 1000.0);
            }
        }
        return samples == 0 ? 0.0 : absDiffSum / samples;
    }
}

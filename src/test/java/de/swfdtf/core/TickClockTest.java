package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.PriorityQueue;
import java.util.SplittableRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link TickClock} ({@code #5039}).
 */
class TickClockTest {

    private static final double HZ = 60.0;
    private static final double TICK_NANOS = 1e9 / HZ;
    private static final double LEAD = 3.0;

    /** Ping-Antwort unterwegs zum Client (Zeiten in echter Simulationszeit bzw. Client-Uhr). */
    private record Reply(double arrivalTrueNanos, long clientSendNanos, double serverTick) {
    }

    /**
     * Akzeptanz: Über 10 simulierte Minuten (Client-Uhr driftet um +150 ppm, 30 ms Basislatenz je Richtung,
     * asymmetrischer Jitter bis 25 ms, 5 % Paketverlust, Frame-Jitter ±2 ms) bleibt die Client-Tick-Abweichung
     * vom Soll (Server-Tick + Vorlauf) unter 1 Tick, und kein Frame-Schritt weicht um mehr als die erlaubte
     * Ratenanpassung von der Nominalrate ab (keine harten Sprünge, keine Resyncs).
     */
    @Test
    void clientTickStaysWithinOneTickForTenMinutesWithoutHardJumps() {
        SplittableRandom rnd = new SplittableRandom(5039);
        TickClock clock = new TickClock(HZ, LEAD);
        double drift = 150e-6;
        long clientEpoch = 5_000_000_000L;
        double trueNanos = 0;
        double nextPingTrue = 0;
        PriorityQueue<Reply> inFlight = new PriorityQueue<>((a, b) ->
                Double.compare(a.arrivalTrueNanos(), b.arrivalTrueNanos()));
        double maxDeviationAfterWarmup = 0;
        double maxStepRatioError = 0;
        double finalDeviation = Double.NaN;
        long frames = 0;
        double prevTick = Double.NaN;
        long prevClient = 0;
        final double tenMinutes = 600e9;
        final double warmup = 10e9;
        while (trueNanos < tenMinutes) {
            trueNanos += 16_666_667 + rnd.nextDouble(-2e6, 2e6);
            long clientNow = clientEpoch + (long) (trueNanos * (1.0 + drift));
            while (nextPingTrue <= trueNanos) {
                if (rnd.nextDouble() >= 0.05) {
                    double up = 30e6 + rnd.nextDouble(0, 25e6);
                    double down = 30e6 + rnd.nextDouble(0, 25e6);
                    double serverTick = (nextPingTrue + up) / TICK_NANOS;
                    long send = clientEpoch + (long) (nextPingTrue * (1.0 + drift));
                    inFlight.add(new Reply(nextPingTrue + up + down, send, serverTick));
                }
                nextPingTrue += 100e6;
            }
            while (!inFlight.isEmpty() && inFlight.peek().arrivalTrueNanos() <= trueNanos) {
                Reply r = inFlight.poll();
                long recv = clientEpoch + (long) (r.arrivalTrueNanos() * (1.0 + drift));
                clock.onServerSample(r.clientSendNanos(), recv, r.serverTick());
            }
            double tick = clock.advance(clientNow);
            if (!clock.synced()) {
                continue;
            }
            frames++;
            if (!Double.isNaN(prevTick)) {
                double nominal = (clientNow - prevClient) / TICK_NANOS;
                double ratio = (tick - prevTick) / nominal;
                maxStepRatioError = Math.max(maxStepRatioError, Math.abs(ratio - 1.0));
            }
            prevTick = tick;
            prevClient = clientNow;
            double deviation = tick - (trueNanos / TICK_NANOS + LEAD);
            if (trueNanos > warmup) {
                maxDeviationAfterWarmup = Math.max(maxDeviationAfterWarmup, Math.abs(deviation));
            }
            finalDeviation = deviation;
        }
        System.out.printf("TickClock: %d Frames, max |Abweichung| nach 10 s = %.4f Ticks, am Ende = %.4f Ticks,"
                + " max Ratenabweichung je Frame = %.4f%n", frames, maxDeviationAfterWarmup, finalDeviation,
                maxStepRatioError);
        assertTrue(Math.abs(finalDeviation) < 1.0, "Abweichung nach 10 min: " + finalDeviation);
        assertTrue(maxDeviationAfterWarmup < 1.0, "max Abweichung: " + maxDeviationAfterWarmup);
        assertEquals(0, clock.resyncCount(), "harte Neu-Synchronisationen");
        assertTrue(maxStepRatioError <= clock.maxRateAdjust() + 1e-9, "Sprung: " + maxStepRatioError);
    }

    @Test
    void largeInitialErrorConvergesSmoothlyWithinRateLimit() {
        TickClock clock = new TickClock(HZ, 2.0);
        double trueOffset = 105.0;
        // Erste Probe ist schlecht (6,5 Ticks daneben, große RTT)
        clock.onServerSample(0L, 50_000_000L, 100.0);
        long now = 50_000_000L;
        double prev = clock.advance(now);
        for (int i = 1; i <= 60 * 60; i++) {
            now += (long) TICK_NANOS;
            if (i % 6 == 0) {
                double serverTickAtReply = (now - 5_000_000L) / TICK_NANOS + trueOffset;
                clock.onServerSample(now - 10_000_000L, now, serverTickAtReply);
            }
            double tick = clock.advance(now);
            double step = tick - prev;
            assertTrue(step >= 1.0 - 0.02 - 1e-6 && step <= 1.0 + 0.02 + 1e-6, "step " + step);
            prev = tick;
        }
        double target = now / TICK_NANOS + trueOffset + 2.0;
        assertTrue(Math.abs(clock.currentTick() - target) < 0.1, "nicht konvergiert: "
                + (clock.currentTick() - target));
        assertEquals(0, clock.resyncCount());
    }

    @Test
    void consumeTicksCountsWholeTicksAndResyncAfterStall() {
        TickClock clock = new TickClock(HZ, 0.0);
        clock.onServerSample(0, 0, 10.0);
        assertEquals(0, clock.consumeTicks());
        long now = 0;
        long total = 0;
        for (int i = 0; i < 120; i++) {
            now += (long) TICK_NANOS;
            clock.advance(now);
            total += clock.consumeTicks();
        }
        assertTrue(total >= 119 && total <= 121, "ticks " + total);
        // Langer Hänger: viele Proben treffen ein, bevor der nächste Frame läuft → genau ein Resync
        for (int i = 0; i < 60; i++) {
            clock.onServerSample(now, now, now / TICK_NANOS + 110.0);
        }
        for (int i = 0; i < 40; i++) {
            now += (long) TICK_NANOS;
            clock.advance(now);
        }
        assertEquals(1, clock.resyncCount());
        assertFalse(clock.rateScale() > 1.02);
        assertThrows(IllegalArgumentException.class, () -> new TickClock(0, 1));
    }
}

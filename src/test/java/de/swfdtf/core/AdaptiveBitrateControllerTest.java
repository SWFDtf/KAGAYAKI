package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link AdaptiveBitrateController} ({@code #6051}).
 */
class AdaptiveBitrateControllerTest {

    private static final long MS = 1_000_000L;
    /** Standbild: länger als 100 ms (6 Frames bei 60 FPS) kein neues Bild. */
    private static final long FREEZE_THRESHOLD_MS = 100;

    /** Ergebnis eines Simulationslaufs. */
    private record SimResult(long maxGapMs, int framesEncoded, int framesDisplayed, long bitrateBeforeHalving,
                             AdaptiveBitrateController.Rung rungBeforeHalving, long bitrateAfterHalving,
                             AdaptiveBitrateController.Rung rungAfterHalving, long maxRttAfterRecoveryMs) {
    }

    private record Packet(long seq, int frame, boolean key, int frameParts, int size, long sendMs) {
    }

    private record Arrival(long atMs, Packet packet) {
    }

    private record PendingFeedback(long atMs, AdaptiveBitrateController.Feedback feedback) {
    }

    /**
     * Deterministische Streaming-Strecke: 60-FPS-Encoder → Drop-Tail-Engpass (Bandbreite halbiert sich bei 10 s)
     * → 15 ms Laufzeit je Richtung → Empfänger, der alle 50 ms berichtet. Wie bei H.264/WebRTC hängt jeder
     * P-Frame vom Vorgänger ab: Nach einem verlorenen Frame bleibt das Bild stehen, bis ein per PLI angeforderter
     * Keyframe (3-fache Größe) vollständig ankommt.
     */
    private static SimResult simulate(boolean adaptive) {
        final int durationMs = 20_000;
        final int halvingMs = 10_000;
        final int propagationMs = 15;
        final int queueLimitBytes = 100_000;
        final int mtu = 1_200;
        AdaptiveBitrateController controller = new AdaptiveBitrateController(8_000_000L, 500_000L, 12_000_000L);
        long bitrate = 8_000_000L;

        ArrayDeque<Packet> bottleneck = new ArrayDeque<>();
        long queuedBytes = 0;
        double credit = 0;
        ArrayDeque<Arrival> inFlight = new ArrayDeque<>();
        ArrayDeque<PendingFeedback> feedbackInFlight = new ArrayDeque<>();
        Map<Integer, Integer> partsReceived = new HashMap<>();
        long seq = 0;
        int frame = 0;
        long lastDisplayMs = -1;
        long maxGap = 0;
        int displayed = 0;
        // Empfängerstatistik des laufenden Berichtsintervalls
        long highestSeq = -1;
        long reportedSeq = -1;
        long intervalPackets = 0;
        long intervalBytes = 0;
        long lastPacketSendMs = 0;
        long lastPacketArrivalMs = 0;
        long bitrateBefore = 0;
        AdaptiveBitrateController.Rung rungBefore = null;
        long maxRttAfterRecovery = 0;
        boolean keyRequested = true;
        int decodedUpTo = -1;
        long lastPliMs = -1_000;
        ArrayDeque<Long> pliInFlight = new ArrayDeque<>();

        for (long t = 0; t < durationMs; t++) {
            // Encoder: Frame i zum Zeitpunkt i·1000/60 ms
            while (frame * 1000L / 60 <= t) {
                boolean key = keyRequested;
                keyRequested = false;
                int frameBytes = (int) (bitrate / 8 / 60) * (key ? 3 : 1);
                int parts = (frameBytes + mtu - 1) / mtu;
                for (int p = 0; p < parts; p++) {
                    int size = Math.min(mtu, frameBytes - p * mtu);
                    Packet packet = new Packet(seq++, frame, key, parts, size, t);
                    if (queuedBytes + size <= queueLimitBytes) {
                        bottleneck.addLast(packet);
                        queuedBytes += size;
                    }
                }
                frame++;
            }
            // Engpass: Bandbreite 10 Mbit/s, ab 10 s 5 Mbit/s
            double bytesPerMs = (t < halvingMs ? 10_000_000.0 : 5_000_000.0) / 8 / 1000;
            credit += bytesPerMs;
            while (!bottleneck.isEmpty() && credit >= bottleneck.peekFirst().size()) {
                Packet packet = bottleneck.pollFirst();
                credit -= packet.size();
                queuedBytes -= packet.size();
                inFlight.addLast(new Arrival(t + propagationMs, packet));
            }
            if (bottleneck.isEmpty()) {
                credit = Math.min(credit, bytesPerMs);
            }
            // Empfänger
            while (!inFlight.isEmpty() && inFlight.peekFirst().atMs() <= t) {
                Packet packet = inFlight.pollFirst().packet();
                highestSeq = Math.max(highestSeq, packet.seq());
                intervalPackets++;
                intervalBytes += packet.size();
                lastPacketSendMs = packet.sendMs();
                lastPacketArrivalMs = t;
                int got = partsReceived.merge(packet.frame(), 1, Integer::sum);
                if (got == packet.frameParts()) {
                    partsReceived.remove(packet.frame());
                    if (packet.key() || packet.frame() == decodedUpTo + 1) {
                        decodedUpTo = packet.frame();
                        if (lastDisplayMs >= 0 && t > 1_000) {
                            maxGap = Math.max(maxGap, t - lastDisplayMs);
                        }
                        lastDisplayMs = t;
                        displayed++;
                    } else if (t - lastPliMs >= 100) {
                        lastPliMs = t; // Referenz verloren → Keyframe anfordern (PLI)
                        pliInFlight.addLast(t + propagationMs);
                    }
                }
            }
            if (t % 50 == 49 && intervalPackets > 0) {
                AdaptiveBitrateController.Feedback feedback = new AdaptiveBitrateController.Feedback(
                        lastPacketSendMs * MS, (t - lastPacketArrivalMs) * MS, highestSeq - reportedSeq,
                        intervalPackets, intervalBytes, 50 * MS);
                feedbackInFlight.addLast(new PendingFeedback(t + propagationMs, feedback));
                reportedSeq = highestSeq;
                intervalPackets = 0;
                intervalBytes = 0;
            }
            // Sender verarbeitet Keyframe-Anforderungen und Berichte
            while (!pliInFlight.isEmpty() && pliInFlight.peekFirst() <= t) {
                pliInFlight.pollFirst();
                keyRequested = true;
            }
            while (!feedbackInFlight.isEmpty() && feedbackInFlight.peekFirst().atMs() <= t) {
                AdaptiveBitrateController.Decision decision =
                        controller.onFeedback(t * MS, feedbackInFlight.pollFirst().feedback());
                if (adaptive) {
                    bitrate = decision.bitrateBps();
                }
                if (t >= 13_000) {
                    maxRttAfterRecovery = Math.max(maxRttAfterRecovery, decision.rttNanos() / MS);
                }
            }
            if (t == halvingMs - 1) {
                bitrateBefore = bitrate;
                rungBefore = controller.rung();
            }
        }
        maxGap = Math.max(maxGap, durationMs - lastDisplayMs);
        return new SimResult(maxGap, frame, displayed, bitrateBefore, rungBefore, bitrate, controller.rung(),
                maxRttAfterRecovery);
    }

    /**
     * Akzeptanz {@code #6051}: Bei simulierter Halbierung der Bandbreite (10 → 5 Mbit/s) bleibt die Wiedergabe ohne
     * Standbild; Bitrate und Auflösung werden angepasst. Gegenprobe: feste Bitrate friert ein.
     */
    @Test
    void bandwidthHalvingKeepsPlaybackWithoutFreeze() {
        SimResult adaptive = simulate(true);
        SimResult fixed = simulate(false);
        System.out.printf("ABR #6051: adaptiv maxGap=%d ms, %d/%d Frames angezeigt, %d→%d bit/s, %dp→%dp, "
                        + "RTT nach Erholung ≤ %d ms; fest maxGap=%d ms, %d/%d Frames%n",
                adaptive.maxGapMs(), adaptive.framesDisplayed(), adaptive.framesEncoded(),
                adaptive.bitrateBeforeHalving(), adaptive.bitrateAfterHalving(),
                adaptive.rungBeforeHalving().height(), adaptive.rungAfterHalving().height(),
                adaptive.maxRttAfterRecoveryMs(), fixed.maxGapMs(), fixed.framesDisplayed(), fixed.framesEncoded());

        assertTrue(adaptive.maxGapMs() <= FREEZE_THRESHOLD_MS, "Standbild: " + adaptive.maxGapMs() + " ms");
        assertTrue(adaptive.framesDisplayed() >= adaptive.framesEncoded() - 3, "Frames verloren");
        assertEquals(1080, adaptive.rungBeforeHalving().height());
        assertTrue(adaptive.bitrateAfterHalving() <= 5_000_000L, "Bitrate über halbierter Bandbreite");
        assertTrue(adaptive.rungAfterHalving().height() < 1080, "Auflösung nicht reduziert");
        assertTrue(adaptive.maxRttAfterRecoveryMs() < 60, "Warteschlange nicht abgebaut");
        assertTrue(fixed.maxGapMs() > FREEZE_THRESHOLD_MS, "Gegenprobe ohne Anpassung muss einfrieren");
    }

    @Test
    void measuresRttAndLossAndReactsToOveruse() {
        AdaptiveBitrateController controller = new AdaptiveBitrateController(4_000_000L, 500_000L, 8_000_000L);
        AdaptiveBitrateController.Decision first = controller.onFeedback(100 * MS,
                new AdaptiveBitrateController.Feedback(60 * MS, 10 * MS, 100, 100, 25_000, 50 * MS));
        assertEquals(30 * MS, first.rttNanos());
        assertEquals(0.0, first.lossFraction());
        assertEquals(4_000_000L, first.receiveBps());
        assertEquals(AdaptiveBitrateController.Trend.INCREASE, first.trend());

        AdaptiveBitrateController.Decision lossy = controller.onFeedback(500 * MS,
                new AdaptiveBitrateController.Feedback(470 * MS, 0, 100, 70, 12_500, 50 * MS));
        assertEquals(0.3, lossy.lossFraction(), 1e-9);
        assertEquals(AdaptiveBitrateController.Trend.DECREASE, lossy.trend());
        assertEquals(1_700_000L, lossy.bitrateBps());
        assertEquals(540, lossy.rung().height());

        assertThrows(IllegalArgumentException.class, () -> new AdaptiveBitrateController(1, 0, 1));
        assertThrows(IllegalArgumentException.class, () -> controller.onFeedback(0,
                new AdaptiveBitrateController.Feedback(0, 0, 0, 0, 0, 0)));
    }
}

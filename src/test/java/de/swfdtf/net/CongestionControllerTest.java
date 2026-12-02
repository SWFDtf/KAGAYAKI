package de.swfdtf.net;

import de.swfdtf.net.NetConditionSimulator.Conditions;
import de.swfdtf.net.NetConditionSimulator.Direction;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5032}: Bei einem 1-Mbit/s-Engpass (Drop-Tail-Warteschlange) bleibt der Paketverlust
 * unter 2 % und die Latenz stabil; ein ungeregelter Sender mit doppelter Rate dient als Gegenprobe.
 * Dazu die Priorisierung nach Kanal und die Bandbreitenschätzung.
 */
class CongestionControllerTest {

    private static final int WIRE_BYTES = 1000;
    private static final long BOTTLENECK_BPS = 1_000_000;

    /** Ergebnis eines Laufs über den Engpass. */
    private static final class Run {
        final List<Double> rtts = new ArrayList<>();
        final List<Long> criticalWaits = new ArrayList<>();
        final List<Long> bulkWaits = new ArrayList<>();
        long sent;
        long delivered;
        double groundTruthLoss;
        double finalBandwidth;
        CongestionController.Mode mode;

        double percentile(double p) {
            double[] sorted = rtts.stream().mapToDouble(Double::doubleValue).sorted().toArray();
            return sorted[(int) Math.min(sorted.length - 1, Math.floor(p * sorted.length))];
        }

        double mean(List<Double> values) {
            return values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
        }
    }

    private static NetConditionSimulator bottleneck(long seed) {
        NetConditionSimulator sim = new NetConditionSimulator(seed);
        sim.setConditions(Direction.A_TO_B, Conditions.NONE.withDelay(40, 2)
                .withBottleneck(BOTTLENECK_BPS, 30_000));
        sim.setConditions(Direction.B_TO_A, Conditions.NONE.withDelay(40, 2));
        return sim;
    }

    private static Run runControlled(long seed, int seconds, boolean withCriticalChannel) {
        NetConditionSimulator sim = bottleneck(seed);
        CongestionController cc = new CongestionController(CongestionController.Config.defaults());
        Run run = new Run();
        Map<byte[], Long> submitted = new IdentityHashMap<>();
        byte[] wire = new byte[WIRE_BYTES];
        byte[] in = new byte[WIRE_BYTES];
        byte[] ack = new byte[8];
        for (long t = 0; t < seconds * 1000L; t++) {
            while (cc.queued(2) < 20) {
                byte[] payload = new byte[WIRE_BYTES - 8];
                submitted.put(payload, t);
                cc.submit(2, payload);
            }
            if (withCriticalChannel && t % 50 == 0) {
                byte[] payload = new byte[WIRE_BYTES - 8];
                submitted.put(payload, t);
                cc.submit(0, payload);
            }
            CongestionController.Packet packet;
            while ((packet = cc.poll(t)) != null) {
                ByteBuffer.wrap(wire).putLong(packet.sequence());
                sim.endpointA().send(wire, WIRE_BYTES, t);
                long wait = t - submitted.remove(packet.payload());
                (packet.channel() == 0 ? run.criticalWaits : run.bulkWaits).add(wait);
            }
            while (sim.endpointB().receive(in, t) >= 0) {
                run.delivered++;
                System.arraycopy(in, 0, ack, 0, 8);
                sim.endpointB().send(ack, 8, t);
            }
            while (sim.endpointA().receive(in, t) >= 0) {
                cc.onAck(ByteBuffer.wrap(in).getLong(), t);
                if (t > 5_000) {
                    run.rtts.add(cc.latestRttMillis());
                }
            }
        }
        NetConditionSimulator.Stats stats = sim.stats(Direction.A_TO_B);
        run.sent = stats.sent();
        run.groundTruthLoss = (double) (stats.lost() + stats.queueDropped()) / stats.sent();
        run.finalBandwidth = cc.bottleneckBytesPerSecond();
        run.mode = cc.mode();
        return run;
    }

    @Test
    void oneMbitBottleneckKeepsLossBelowTwoPercentAndLatencyStable() {
        for (long seed = 1; seed <= 5; seed++) {
            Run run = runControlled(seed, 60, false);
            double baseRtt = 80 + 8 + 1;
            double mean = run.mean(run.rtts);
            double p95 = run.percentile(0.95);
            double max = run.percentile(1.0);
            double goodput = run.delivered * WIRE_BYTES * 8 / 60.0;
            System.out.printf("Seed %d: Verlust %.3f %%, RTT Mittel %.1f p95 %.1f max %.1f ms (Basis ~%.0f), "
                            + "Durchsatz %.0f kbit/s, btlBw %.0f B/s, Modus %s%n", seed,
                    run.groundTruthLoss * 100, mean, p95, max, baseRtt, goodput / 1000, run.finalBandwidth,
                    run.mode);
            assertTrue(run.groundTruthLoss < 0.02, "Verlust " + run.groundTruthLoss);
            assertTrue(p95 <= 1.75 * baseRtt, "p95 " + p95);
            assertTrue(max <= 2.0 * baseRtt, "max " + max);
            // Stabil: erste und zweite Hälfte der Messphase unterscheiden sich nicht systematisch.
            int half = run.rtts.size() / 2;
            double first = run.mean(run.rtts.subList(0, half));
            double second = run.mean(run.rtts.subList(half, run.rtts.size()));
            assertTrue(Math.abs(second - first) <= 0.15 * first, "Trend " + first + " → " + second);
            assertTrue(goodput >= 0.8 * BOTTLENECK_BPS, "Engpass nutzen: " + goodput);
            assertTrue(run.mode == CongestionController.Mode.PROBE_BW
                    || run.mode == CongestionController.Mode.PROBE_RTT,
                    "Startphase verlassen: " + run.mode);
        }
    }

    @Test
    void unregulatedSenderAtDoubleRateExceedsTheLossLimit() {
        NetConditionSimulator sim = bottleneck(1);
        byte[] wire = new byte[WIRE_BYTES];
        for (long t = 0; t < 30_000; t++) {
            if (t % 4 == 0) {
                sim.endpointA().send(wire, WIRE_BYTES, t);
            }
        }
        NetConditionSimulator.Stats stats = sim.stats(Direction.A_TO_B);
        assertTrue((double) stats.queueDropped() / stats.sent() > 0.3, "Gegenprobe ohne Kontrolle");
    }

    @Test
    void channelPriorityServesCriticalPacketsBeforeBulk() {
        Run run = runControlled(7, 30, true);
        double critical = run.criticalWaits.stream().mapToLong(Long::longValue).average().orElse(1e9);
        double bulk = run.bulkWaits.stream().mapToLong(Long::longValue).average().orElse(0);
        System.out.printf("Wartezeit im Sender: Kanal 0 %.1f ms, Kanal 2 %.1f ms%n", critical, bulk);
        assertTrue(critical < 25, "kritischer Kanal wartet höchstens kurz: " + critical);
        assertTrue(bulk > 5 * critical, "Bulk wartet deutlich länger: " + bulk);
        assertTrue(run.groundTruthLoss < 0.02);
    }

    @Test
    void pollReturnsHighestPriorityChannelFirst() {
        CongestionController cc = new CongestionController(CongestionController.Config.defaults());
        cc.submit(2, new byte[100]);
        cc.submit(1, new byte[100]);
        cc.submit(0, new byte[100]);
        cc.submit(1, new byte[100]);
        int[] order = new int[4];
        for (int i = 0; i < 4; i++) {
            CongestionController.Packet p = cc.poll(0);
            assertTrue(p != null, "Burst-Budget reicht für 4 kleine Pakete");
            order[i] = p.channel();
        }
        assertEquals("[0, 1, 1, 2]", Arrays.toString(order));
        assertNull(cc.poll(0));
        assertEquals(4, cc.sentPackets());
    }

    @Test
    void budgetBlocksSendingUntilCreditOrWindowAllows() {
        CongestionController cc = new CongestionController(CongestionController.Config.defaults());
        for (int i = 0; i < 100; i++) {
            cc.submit(1, new byte[1200]);
        }
        int immediately = 0;
        while (cc.poll(0) != null) {
            immediately++;
        }
        assertTrue(immediately >= 1 && immediately <= 2, "Burst höchstens zwei Pakete: " + immediately);
        // 16 kB/s Startrate · 2,885 → in 100 ms ≈ 4,6 kB ≈ 3-4 weitere Pakete
        int later = 0;
        while (cc.poll(100) != null) {
            later++;
        }
        assertTrue(later >= 2 && later <= 6, "Pacing nach 100 ms: " + later);
    }

    @Test
    void lostPacketsAreDetectedViaGapsAndTimeouts() {
        CongestionController cc = new CongestionController(CongestionController.Config.defaults());
        for (int i = 0; i < 10; i++) {
            cc.submit(0, new byte[100]);
        }
        List<CongestionController.Packet> sent = new ArrayList<>();
        for (long t = 0; sent.size() < 10 && t < 2_000; t++) {
            CongestionController.Packet p;
            while ((p = cc.poll(t)) != null) {
                sent.add(p);
            }
        }
        assertEquals(10, sent.size());
        cc.onAck(sent.get(4).sequence(), 3_000);
        assertEquals(2, cc.lostPackets(), "Pakete 0 und 1 liegen um mindestens 3 hinter der bestätigten Sequenz 4");
        cc.poll(10_000);
        assertEquals(9, cc.lostPackets(), "Rest wird per Timeout als verloren erkannt");
        assertEquals(1, cc.ackedPackets());
        assertEquals(0, cc.inFlightBytes());
    }
}

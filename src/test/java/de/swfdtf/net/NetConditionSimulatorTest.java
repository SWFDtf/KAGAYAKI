package de.swfdtf.net;

import de.swfdtf.net.NetConditionSimulator.Conditions;
import de.swfdtf.net.NetConditionSimulator.Direction;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5033}: Die im Test gemessene Verteilung (Latenz-Mittelwert und -Streuung, Verlust-,
 * Duplikat- und Neuordnungsrate, Engpassrate) entspricht den konfigurierten Parametern auf 5 % genau (relativ);
 * dazu Richtungsunabhängigkeit, Pfad-MTU, Steuerung per Text und Determinismus.
 */
class NetConditionSimulatorTest {

    private static final int PACKETS = 300_000;
    private static final double TOLERANCE = 0.05;

    /** Ergebnis eines Messlaufs auf der Empfängerseite. */
    private static final class Measurement {
        long received;
        long distinct;
        long duplicates;
        long late;
        double delaySum;
        double delaySquares;
        long maxSeen = -1;
        final boolean[] seen;

        Measurement(int n) {
            seen = new boolean[n];
        }

        double meanDelay() {
            return delaySum / received;
        }

        double stdDelay() {
            double mean = meanDelay();
            return Math.sqrt(delaySquares / received - mean * mean);
        }
    }

    /** Sendet {@code n} Pakete im Abstand von 1 ms von A nach B und misst am Empfänger. */
    private static Measurement run(NetConditionSimulator sim, int n, int size) {
        DatagramLink a = sim.endpointA();
        DatagramLink b = sim.endpointB();
        Measurement m = new Measurement(n);
        byte[] buf = new byte[size];
        byte[] in = new byte[size];
        long horizon = n + 2_000L;
        for (long t = 0; t < horizon; t++) {
            if (t < n) {
                ByteBuffer.wrap(buf).putInt((int) t).putLong(t);
                a.send(buf, size, t);
            }
            int len;
            while ((len = b.receive(in, t)) >= 0) {
                assertEquals(size, len);
                ByteBuffer bb = ByteBuffer.wrap(in);
                int seq = bb.getInt();
                long sentAt = bb.getLong();
                m.received++;
                double delay = t - sentAt;
                m.delaySum += delay;
                m.delaySquares += delay * delay;
                if (m.seen[seq]) {
                    m.duplicates++;
                } else {
                    m.seen[seq] = true;
                    m.distinct++;
                    if (seq < m.maxSeen) {
                        m.late++;
                    }
                    m.maxSeen = Math.max(m.maxSeen, seq);
                }
            }
        }
        return m;
    }

    private static void assertRelative(double expected, double actual, String what) {
        assertTrue(Math.abs(actual - expected) <= TOLERANCE * expected,
                what + ": erwartet " + expected + " gemessen " + actual);
    }

    @Test
    void latencyAndJitterDistributionMatchesConfiguration() {
        NetConditionSimulator sim = new NetConditionSimulator(11);
        sim.setConditions(Direction.A_TO_B, Conditions.NONE.withDelay(100, 30));
        Measurement m = run(sim, PACKETS, 32);
        assertEquals(PACKETS, m.received);
        // Gleichverteilung auf {-30 … +30}: Varianz ((2·30+1)² − 1) / 12
        double expectedStd = Math.sqrt((61.0 * 61.0 - 1) / 12);
        assertRelative(100, m.meanDelay(), "Latenz-Mittelwert");
        assertRelative(expectedStd, m.stdDelay(), "Jitter-Streuung");
        System.out.printf("Latenz: Mittel %.3f ms (soll 100), Streuung %.3f ms (soll %.3f)%n", m.meanDelay(),
                m.stdDelay(), expectedStd);
    }

    @Test
    void lossRateMatchesConfiguration() {
        for (double loss : new double[] {0.02, 0.05, 0.2}) {
            NetConditionSimulator sim = new NetConditionSimulator(5033);
            sim.setConditions(Direction.A_TO_B, Conditions.NONE.withDelay(10, 0).withLoss(loss));
            Measurement m = run(sim, PACKETS, 16);
            double measured = 1.0 - (double) m.distinct / PACKETS;
            assertRelative(loss, measured, "Verlustrate");
            assertEquals(PACKETS - m.distinct, sim.stats(Direction.A_TO_B).lost());
            System.out.printf("Verlust: soll %.4f gemessen %.4f%n", loss, measured);
        }
    }

    @Test
    void duplicateRateMatchesConfiguration() {
        NetConditionSimulator sim = new NetConditionSimulator(77);
        sim.setConditions(Direction.A_TO_B, Conditions.NONE.withDelay(20, 5).withDuplicates(0.03));
        Measurement m = run(sim, PACKETS, 16);
        assertEquals(PACKETS, m.distinct);
        assertRelative(0.03, (double) m.duplicates / PACKETS, "Duplikatrate");
        assertEquals(m.duplicates, sim.stats(Direction.A_TO_B).duplicated());
    }

    @Test
    void reorderRateMatchesConfiguration() {
        NetConditionSimulator sim = new NetConditionSimulator(91);
        sim.setConditions(Direction.A_TO_B, Conditions.NONE.withDelay(50, 0).withReorder(0.1, 25));
        Measurement m = run(sim, PACKETS, 16);
        assertEquals(PACKETS, m.distinct);
        assertRelative(0.1, (double) m.late / PACKETS, "Neuordnungsrate");
        assertEquals(sim.stats(Direction.A_TO_B).reordered(), m.late);
    }

    @Test
    void conditionsApplyPerDirectionIndependently() {
        NetConditionSimulator sim = new NetConditionSimulator(3);
        sim.setConditions(Direction.A_TO_B, Conditions.NONE.withDelay(40, 0).withLoss(0.5));
        sim.setConditions(Direction.B_TO_A, Conditions.NONE.withDelay(5, 0));
        byte[] data = new byte[8];
        byte[] in = new byte[8];
        for (int i = 0; i < 2_000; i++) {
            sim.endpointA().send(data, 8, 0);
            sim.endpointB().send(data, 8, 0);
        }
        int atA = 0;
        while (sim.endpointA().receive(in, 5) >= 0) {
            atA++;
        }
        int atB = 0;
        while (sim.endpointB().receive(in, 5) >= 0) {
            atB++;
        }
        assertEquals(2_000, atA, "B nach A: 5 ms, kein Verlust");
        assertEquals(0, atB, "A nach B: 40 ms Latenz noch nicht erreicht");
        while (sim.endpointB().receive(in, 40) >= 0) {
            atB++;
        }
        assertTrue(atB > 800 && atB < 1_200, "ca. 50 % Verlust: " + atB);
        assertEquals(0, sim.stats(Direction.B_TO_A).lost());
    }

    @Test
    void bottleneckLimitsRateAndDropsTail() {
        NetConditionSimulator sim = new NetConditionSimulator(8);
        sim.setConditions(Direction.A_TO_B, Conditions.NONE.withDelay(20, 0).withBottleneck(1_000_000, 20_000));
        byte[] data = new byte[1000];
        byte[] in = new byte[1000];
        long delivered = 0;
        int seconds = 20;
        for (long t = 0; t < seconds * 1000L + 1000; t++) {
            if (t < seconds * 1000L && t % 4 == 0) {
                sim.endpointA().send(data, 1000, t);
            }
            while (sim.endpointB().receive(in, t) >= 0) {
                delivered++;
            }
        }
        // Angebot 2 Mbit/s, Engpass 1 Mbit/s = 125 Pakete/s zu 1000 Byte
        assertRelative(125.0 * seconds, delivered, "Engpass-Durchsatz");
        assertTrue(sim.stats(Direction.A_TO_B).queueDropped() > 0);
    }

    @Test
    void pathMtuDropsOversizedPacketsAndCountsThem() {
        NetConditionSimulator sim = new NetConditionSimulator(1);
        sim.setConditions(Direction.A_TO_B, Conditions.NONE.withPathMtu(1280));
        byte[] in = new byte[2000];
        sim.endpointA().send(new byte[1280 - NetConditionSimulator.IP_UDP_OVERHEAD], 1252, 0);
        sim.endpointA().send(new byte[1253], 1253, 0);
        assertEquals(1252, sim.endpointB().receive(in, 0));
        assertEquals(-1, sim.endpointB().receive(in, 0));
        assertEquals(1, sim.stats(Direction.A_TO_B).mtuExceeded());
    }

    @Test
    void textCommandChangesConditionsAtRuntime() {
        NetConditionSimulator sim = new NetConditionSimulator(2);
        sim.apply("a2b latency=80 jitter=20 loss=0.05 duplicate=0.01 reorder=0.02 reorderDelay=30");
        Conditions c = sim.conditions(Direction.A_TO_B);
        assertEquals(80, c.latencyMillis());
        assertEquals(20, c.jitterMillis());
        assertEquals(0.05, c.lossRate());
        assertEquals(0.01, c.duplicateRate());
        assertEquals(0.02, c.reorderRate());
        assertEquals(30, c.reorderDelayMillis());
        assertEquals(Conditions.NONE, sim.conditions(Direction.B_TO_A));
        sim.apply("both mtu=1280 bandwidth=1000000 queue=5000");
        assertEquals(1280, sim.conditions(Direction.B_TO_A).pathMtu());
        assertEquals(80, sim.conditions(Direction.A_TO_B).latencyMillis(), "nicht genannte Felder bleiben");
        assertThrows(IllegalArgumentException.class, () -> sim.apply("a2b speed=3"));
        assertThrows(IllegalArgumentException.class, () -> sim.apply("a2b loss=abc"));
        assertThrows(IllegalArgumentException.class, () -> sim.apply("up loss=0.1"));
        assertThrows(IllegalArgumentException.class, () -> sim.apply("a2b loss=1.5"));
    }

    @Test
    void sameSeedYieldsIdenticalStatistics() {
        NetConditionSimulator.Stats[] stats = new NetConditionSimulator.Stats[2];
        for (int i = 0; i < 2; i++) {
            NetConditionSimulator sim = new NetConditionSimulator(424_242);
            sim.setBoth(Conditions.NONE.withDelay(30, 10).withLoss(0.1).withDuplicates(0.05)
                    .withReorder(0.05, 15));
            run(sim, 20_000, 24);
            stats[i] = sim.stats(Direction.A_TO_B);
        }
        assertEquals(stats[0], stats[1]);
    }
}

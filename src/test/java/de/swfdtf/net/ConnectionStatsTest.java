package de.swfdtf.net;

import de.swfdtf.net.NetConditionSimulator.Conditions;
import de.swfdtf.net.NetConditionSimulator.Direction;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5046}: Die von {@link ConnectionStats} gemessenen Werte (RTT, Jitter, Verlust, Duplikate,
 * Bandbreite) stimmen mit dem konfigurierten {@link NetConditionSimulator} auf 5 % (relativ) genau überein.
 */
class ConnectionStatsTest {

    private static final double TOLERANCE = 0.05;
    private static final ConnectionStats.Config LONG_WINDOW = new ConnectionStats.Config(400_000, 1_000, 1_000, 64);

    /** Gemessene Seiten eines Laufs: A sendet nummerierte Pakete, B bestätigt jedes empfangene. */
    private record Run(ConnectionStats a, ConnectionStats b, NetConditionSimulator sim) {
    }

    private static Run run(NetConditionSimulator sim, ConnectionStats.Config cfg, long packets, int intervalMillis,
                           int size, long endMillis) {
        ConnectionStats a = new ConnectionStats(cfg);
        ConnectionStats b = new ConnectionStats(cfg);
        DatagramLink linkA = sim.endpointA();
        DatagramLink linkB = sim.endpointB();
        byte[] out = new byte[size];
        byte[] in = new byte[size];
        byte[] ack = new byte[8];
        long seq = 0;
        for (long t = 0; t <= endMillis; t++) {
            if (t % intervalMillis == 0 && seq < packets) {
                ByteBuffer.wrap(out).putLong(seq);
                linkA.send(out, size, t);
                a.onSent(seq, size, t);
                seq++;
            }
            int len;
            while ((len = linkB.receive(in, t)) >= 0) {
                long s = ByteBuffer.wrap(in).getLong();
                b.onReceived(s, len, t);
                ByteBuffer.wrap(ack).putLong(s);
                linkB.send(ack, 8, t);
            }
            while (linkA.receive(in, t) >= 0) {
                a.onAck(ByteBuffer.wrap(in).getLong(), t);
            }
        }
        a.update(endMillis);
        b.update(endMillis);
        return new Run(a, b, sim);
    }

    private static void assertRelative(double expected, double actual, String what) {
        assertTrue(Math.abs(actual - expected) <= TOLERANCE * expected,
                what + ": erwartet " + expected + " gemessen " + actual);
        System.out.printf("%s: soll %.4f gemessen %.4f (Abweichung %.2f %%)%n", what, expected, actual,
                100 * Math.abs(actual - expected) / expected);
    }

    private static double uniformVariance(long jitter) {
        double n = 2.0 * jitter + 1;
        return (n * n - 1) / 12;
    }

    @Test
    void rttAndJitterMatchSimulatorConfiguration() {
        NetConditionSimulator sim = new NetConditionSimulator(5046);
        sim.setConditions(Direction.A_TO_B, Conditions.NONE.withDelay(40, 10));
        sim.setConditions(Direction.B_TO_A, Conditions.NONE.withDelay(25, 5));
        Run r = run(sim, LONG_WINDOW, 100_000, 1, 64, 100_300);
        assertEquals(100_000, r.a().totalAcked());
        assertRelative(65, r.a().rttMillis(), "RTT");
        // RTT = Hin- plus Rückweg, je gleichverteilt: Varianzen addieren sich
        assertRelative(Math.sqrt(uniformVariance(10) + uniformVariance(5)), r.a().jitterMillis(), "Jitter");
    }

    @Test
    void lossMatchesSimulatorConfigurationOnBothSides() {
        NetConditionSimulator sim = new NetConditionSimulator(11);
        sim.setConditions(Direction.A_TO_B, Conditions.NONE.withDelay(20, 5).withLoss(0.10));
        sim.setConditions(Direction.B_TO_A, Conditions.NONE.withDelay(20, 5));
        Run r = run(sim, LONG_WINDOW, 200_000, 1, 64, 202_000);
        assertRelative(0.10, r.a().sendLossRate(), "Sendeverlust (ACK-basiert)");
        assertRelative(0.10, r.b().receiveLossRate(), "Empfangsverlust (Lücken)");
        NetConditionSimulator.Stats truth = sim.stats(Direction.A_TO_B);
        assertEquals(truth.lost(), r.a().totalLost(), "gleiche Zahl verlorener Pakete wie im Simulator");
    }

    @Test
    void duplicatesMatchSimulatorConfiguration() {
        NetConditionSimulator sim = new NetConditionSimulator(77);
        sim.setConditions(Direction.A_TO_B, Conditions.NONE.withDelay(20, 5).withDuplicates(0.05));
        sim.setConditions(Direction.B_TO_A, Conditions.NONE.withDelay(20, 5));
        Run r = run(sim, LONG_WINDOW, 200_000, 1, 64, 202_000);
        assertRelative(0.05, r.b().duplicateRate(), "Duplikatrate");
        assertEquals(sim.stats(Direction.A_TO_B).duplicated(), r.b().totalDuplicates());
    }

    @Test
    void bandwidthMatchesBottleneckAndSendRate() {
        NetConditionSimulator sim = new NetConditionSimulator(3);
        // Engpass 1 Mbit/s = 125 000 B/s, gesendet werden 1000 B alle 4 ms = 250 000 B/s
        sim.setConditions(Direction.A_TO_B, Conditions.NONE.withDelay(10, 0).withBottleneck(1_000_000, 50_000));
        sim.setConditions(Direction.B_TO_A, Conditions.NONE.withDelay(10, 0));
        Run r = run(sim, ConnectionStats.Config.defaults(), 1_000_000, 4, 1000, 30_000);
        assertRelative(250_000, r.a().outBytesPerSecond(), "Sendebandbreite");
        assertRelative(125_000, r.b().inBytesPerSecond(), "Empfangsbandbreite am Engpass");
    }

    @Test
    void windowSlidesOverChangingConditions() {
        NetConditionSimulator sim = new NetConditionSimulator(9);
        sim.setBoth(Conditions.NONE.withDelay(20, 0));
        ConnectionStats stats = new ConnectionStats(ConnectionStats.Config.defaults());
        byte[] buf = new byte[16];
        byte[] in = new byte[16];
        long seq = 0;
        for (long t = 0; t <= 60_000; t++) {
            if (t == 30_000) {
                sim.setConditions(Direction.A_TO_B, Conditions.NONE.withDelay(20, 0).withLoss(0.2));
            }
            ByteBuffer.wrap(buf).putLong(seq++);
            sim.endpointA().send(buf, 16, t);
            int len;
            while ((len = sim.endpointB().receive(in, t)) >= 0) {
                stats.onReceived(ByteBuffer.wrap(in).getLong(), len, t);
            }
        }
        double loss = stats.receiveLossRate();
        assertTrue(Math.abs(loss - 0.2) <= 0.02, "Fenster zeigt nur die letzten 10 s: " + loss);
        assertEquals(0, stats.duplicateRate(), 0);
    }

    @Test
    void emptyStatsAreNaNAndConfigIsValidated() {
        ConnectionStats stats = new ConnectionStats(ConnectionStats.Config.defaults());
        assertTrue(Double.isNaN(stats.rttMillis()));
        assertTrue(Double.isNaN(stats.sendLossRate()));
        assertEquals(0, stats.inBytesPerSecond(), 0);
        assertThrows(IllegalArgumentException.class, () -> new ConnectionStats.Config(100, 100, 10, 8));
        assertThrows(IllegalArgumentException.class, () -> new ConnectionStats.Config(1000, 100, 10, 0));
    }
}

package de.swfdtf.net;

import de.swfdtf.net.NetConditionSimulator.Conditions;
import de.swfdtf.net.NetConditionSimulator.Direction;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5030}: Eine 1-MiB-Nachricht wird bei 5 % Paketverlust (in beide Richtungen) vollständig
 * und in unter 2 s (Protokollzeit auf der virtuellen Uhr des Netzsimulators) übertragen; dazu Timeout-Verwerfen,
 * Duplikate/Neuordnung, dynamische Paketgröße und ein Lauf über echte UDP-Kanäle.
 */
class MessageFragmenterTest {

    private static final int MIB = 1024 * 1024;

    /** Dekorator, der die größte gesendete Paketgröße und die Paketzahl erfasst. */
    private static final class RecordingLink implements DatagramLink {
        private final DatagramLink inner;
        int maxSent;
        int sent;

        RecordingLink(DatagramLink inner) {
            this.inner = inner;
        }

        @Override
        public void send(byte[] data, int length, long nowMillis) {
            maxSent = Math.max(maxSent, length);
            sent++;
            inner.send(data, length, nowMillis);
        }

        @Override
        public int receive(byte[] dst, long nowMillis) {
            return inner.receive(dst, nowMillis);
        }

        @Override
        public void close() {
            inner.close();
        }
    }

    private static byte[] randomBytes(int n, long seed) {
        byte[] data = new byte[n];
        new Random(seed).nextBytes(data);
        return data;
    }

    /** Überträgt eine Nachricht A → B; liefert die virtuelle Dauer in ms (oder -1 bei Abbruch nach 20 s). */
    private static long transfer(NetConditionSimulator sim, MessageFragmenter.Config config, byte[] message,
                                 List<byte[]> received) {
        MessageFragmenter sender = new MessageFragmenter(sim.endpointA(), config);
        MessageFragmenter receiver = new MessageFragmenter(sim.endpointB(), config);
        int id = sender.send(message, 0);
        for (long t = 0; t < 20_000; t++) {
            sender.update(t);
            receiver.update(t, received::add);
            if (sender.state(id) == MessageFragmenter.SendState.DELIVERED && !received.isEmpty()) {
                return t;
            }
        }
        return -1;
    }

    private static NetConditionSimulator lossyNetwork(long seed, double loss) {
        NetConditionSimulator sim = new NetConditionSimulator(seed);
        sim.setBoth(Conditions.NONE.withDelay(25, 10).withLoss(loss));
        return sim;
    }

    @Test
    void oneMibMessageSurvivesFivePercentLossInUnderTwoSeconds() {
        byte[] message = randomBytes(MIB, 5030);
        long worst = 0;
        for (long seed = 1; seed <= 25; seed++) {
            List<byte[]> received = new ArrayList<>();
            long elapsed = transfer(lossyNetwork(seed, 0.05), MessageFragmenter.Config.defaults(), message,
                    received);
            assertTrue(elapsed >= 0, "Seed " + seed + ": nicht vollständig übertragen");
            assertEquals(1, received.size(), "genau einmal ausgeliefert");
            assertArrayEquals(message, received.get(0));
            assertTrue(elapsed < 2_000, "Seed " + seed + ": " + elapsed + " ms");
            worst = Math.max(worst, elapsed);
        }
        System.out.println("1 MiB bei 5 % Verlust (25 Seeds): schlechteste Protokollzeit " + worst + " ms");
    }

    @Test
    void duplicatesReorderingAndHeavyLossStillReassembleExactly() {
        NetConditionSimulator sim = new NetConditionSimulator(99);
        sim.setBoth(Conditions.NONE.withDelay(20, 15).withLoss(0.2).withDuplicates(0.2).withReorder(0.2, 40));
        byte[] message = randomBytes(300_000, 7);
        List<byte[]> received = new ArrayList<>();
        assertTrue(transfer(sim, MessageFragmenter.Config.defaults(), message, received) >= 0);
        assertEquals(1, received.size());
        assertArrayEquals(message, received.get(0));
    }

    @Test
    void smallAndEmptyMessagesUseOneFragment() {
        for (int size : new int[] {0, 1, 1187}) {
            byte[] message = randomBytes(size, size);
            List<byte[]> received = new ArrayList<>();
            assertTrue(transfer(lossyNetwork(size + 1, 0.05), MessageFragmenter.Config.defaults(), message,
                    received) >= 0);
            assertArrayEquals(message, received.get(0));
        }
    }

    @Test
    void messageThatNeverCompletesIsDiscardedAfterTimeoutOnBothSides() {
        NetConditionSimulator sim = new NetConditionSimulator(4);
        sim.setBoth(Conditions.NONE.withDelay(5, 0));
        int[] budget = {5};
        DatagramLink cut = new DatagramLink() {
            @Override
            public void send(byte[] data, int length, long nowMillis) {
                if (budget[0] > 0) {
                    budget[0]--;
                    sim.endpointA().send(data, length, nowMillis);
                }
            }

            @Override
            public int receive(byte[] dst, long nowMillis) {
                return sim.endpointA().receive(dst, nowMillis);
            }

            @Override
            public void close() {
            }
        };
        MessageFragmenter.Config config = new MessageFragmenter.Config(1200, 256, 100, 1_000, MIB, 16);
        MessageFragmenter sender = new MessageFragmenter(cut, config);
        MessageFragmenter receiver = new MessageFragmenter(sim.endpointB(), config);
        int id = sender.send(randomBytes(100_000, 1), 0);
        List<byte[]> received = new ArrayList<>();
        for (long t = 0; t < 900; t++) {
            sender.update(t);
            receiver.update(t, received::add);
        }
        assertEquals(1, receiver.pendingIncoming(), "Teilnachricht wird noch gehalten");
        for (long t = 900; t < 2_500; t++) {
            sender.update(t);
            receiver.update(t, received::add);
        }
        assertEquals(0, receiver.pendingIncoming());
        assertEquals(1, receiver.incomingExpired());
        assertEquals(MessageFragmenter.SendState.FAILED, sender.state(id));
        assertEquals(1, sender.messagesFailed());
        assertTrue(received.isEmpty());
    }

    @Test
    void lowerPacketSizeAfterMtuChangeIsRespectedByNewMessages() {
        NetConditionSimulator sim = new NetConditionSimulator(6);
        sim.setBoth(Conditions.NONE.withDelay(10, 0));
        RecordingLink link = new RecordingLink(sim.endpointA());
        MessageFragmenter.Config config = new MessageFragmenter.Config(1472, 256, 150, 5_000, MIB, 16);
        MessageFragmenter sender = new MessageFragmenter(link, config);
        MessageFragmenter receiver = new MessageFragmenter(sim.endpointB(), config);
        List<byte[]> received = new ArrayList<>();
        byte[] first = randomBytes(50_000, 2);
        sender.send(first, 0);
        for (long t = 0; t < 500; t++) {
            sender.update(t);
            receiver.update(t, received::add);
        }
        assertEquals(1472, link.maxSent);
        sender.setMaxPacketSize(1252);
        link.maxSent = 0;
        byte[] second = randomBytes(50_000, 3);
        sender.send(second, 500);
        for (long t = 500; t < 1_000; t++) {
            sender.update(t);
            receiver.update(t, received::add);
        }
        assertEquals(2, received.size());
        assertArrayEquals(first, received.get(0));
        assertArrayEquals(second, received.get(1));
        assertTrue(link.maxSent <= 1252, "größtes Paket " + link.maxSent);
    }

    @Test
    void inconsistentPacketsAreCountedAndDoNotCorruptState() {
        NetConditionSimulator sim = new NetConditionSimulator(10);
        MessageFragmenter receiver = new MessageFragmenter(sim.endpointB(), MessageFragmenter.Config.defaults());
        byte[] bogus = new byte[40];
        bogus[0] = (byte) 0xF1;
        bogus[6] = 9;
        bogus[4] = 20;
        sim.endpointA().send(bogus, bogus.length, 0);
        sim.endpointA().send(new byte[] {(byte) 0xF1, 1}, 2, 0);
        List<byte[]> received = new ArrayList<>();
        receiver.update(0, received::add);
        assertEquals(1, receiver.malformedPackets());
        assertEquals(0, receiver.pendingIncoming());
        assertTrue(received.isEmpty());
    }

    @Test
    void oneMibTravelsOverRealUdpSockets() throws Exception {
        UdpDatagramLink[] pair = UdpDatagramLink.loopbackPair(2048);
        MessageFragmenter.Config config = new MessageFragmenter.Config(1200, 64, 50, 10_000, 4 * MIB, 4);
        MessageFragmenter sender = new MessageFragmenter(pair[0], config);
        MessageFragmenter receiver = new MessageFragmenter(pair[1], config);
        byte[] message = randomBytes(MIB, 31);
        List<byte[]> received = new ArrayList<>();
        int id = sender.send(message, System.currentTimeMillis());
        long deadline = System.nanoTime() + 15_000_000_000L;
        while (sender.state(id) != MessageFragmenter.SendState.DELIVERED && System.nanoTime() < deadline) {
            long now = System.currentTimeMillis();
            sender.update(now);
            receiver.update(now, received::add);
            Thread.sleep(1);
        }
        sender.close();
        receiver.close();
        assertEquals(1, received.size());
        assertTrue(Arrays.equals(message, received.get(0)));
    }

    @Test
    void networkSimulatorStatsReflectFivePercentLossDuringTransfer() {
        NetConditionSimulator sim = lossyNetwork(2024, 0.05);
        List<byte[]> received = new ArrayList<>();
        assertTrue(transfer(sim, MessageFragmenter.Config.defaults(), randomBytes(MIB, 9), received) >= 0);
        NetConditionSimulator.Stats forward = sim.stats(Direction.A_TO_B);
        double measured = (double) forward.lost() / forward.sent();
        assertTrue(Math.abs(measured - 0.05) < 0.015, "gemessener Verlust " + measured);
    }
}

package de.swfdtf.net;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5022}: Bei simuliertem 10 % Paketverlust und 200 ms Jitter kommen alle Reliable-Nachrichten
 * vollständig an, die geordneten zusätzlich in Sendereihenfolge; dazu Sequenz-Wraparound, Selective-ACK, RTT nach
 * RFC 6298 und ein Lauf über echte {@code DatagramChannel}s auf Loopback.
 */
class KagTransportTest {

    private static final class Inbox implements KagTransport.MessageHandler {
        final List<Integer> ordered = new ArrayList<>();
        final Set<Integer> unordered = new HashSet<>();
        int unorderedDuplicates;
        int unreliable;

        @Override
        public void onMessage(KagTransport.Channel channel, byte[] payload) {
            int value = ByteBuffer.wrap(payload).getInt();
            switch (channel) {
                case RELIABLE_ORDERED -> ordered.add(value);
                case RELIABLE_UNORDERED -> {
                    if (!unordered.add(value)) {
                        unorderedDuplicates++;
                    }
                }
                default -> unreliable++;
            }
        }
    }

    private static byte[] message(int value, int size) {
        return ByteBuffer.allocate(size).putInt(value).array();
    }

    @Test
    void tenPercentLossAnd200msJitterDeliverAllReliableMessagesCompleteAndOrdered() {
        runLossyExchange(KagTransport.Config.defaults(), 3000, 0x5022);
    }

    @Test
    void sequenceWraparoundIsHandledUnderLoss() {
        runLossyExchange(KagTransport.Config.defaults().withInitialSequence(65_000), 2500, 77);
        assertTrue(KagTransport.sequenceGreaterThan(3, 65_530));
        assertFalse(KagTransport.sequenceGreaterThan(65_530, 3));
        assertFalse(KagTransport.sequenceGreaterThan(7, 7));
        assertEquals(9, KagTransport.sequenceDistance(3, 65_530));
        assertEquals(-9, KagTransport.sequenceDistance(65_530, 3));
    }

    private static void runLossyExchange(KagTransport.Config config, int messages, long seed) {
        LoopbackDatagramLink[] wires = LoopbackDatagramLink.pair();
        SimulatedNetworkLink linkA = new SimulatedNetworkLink(wires[0], seed, 0.10, 40, 200);
        SimulatedNetworkLink linkB = new SimulatedNetworkLink(wires[1], seed * 31 + 1, 0.10, 40, 200);
        KagTransport a = new KagTransport(linkA, config);
        KagTransport b = new KagTransport(linkB, config);
        Inbox inboxA = new Inbox();
        Inbox inboxB = new Inbox();
        long now = 0;
        int sent = 0;
        while (now < 600_000) {
            for (int burst = 0; burst < 6 && sent < messages; burst++, sent++) {
                a.send(KagTransport.Channel.RELIABLE_ORDERED, message(sent, 4 + sent % 200));
                a.send(KagTransport.Channel.RELIABLE_UNORDERED, message(sent, 8));
                b.send(KagTransport.Channel.RELIABLE_ORDERED, message(sent, 16));
                a.send(KagTransport.Channel.UNRELIABLE, message(sent, 4));
            }
            a.update(now, inboxA);
            b.update(now, inboxB);
            if (sent == messages && a.pendingReliable() == 0 && b.pendingReliable() == 0
                    && inboxB.ordered.size() == messages && inboxA.ordered.size() == messages) {
                break;
            }
            now += 16;
        }
        System.out.printf("KagTransport: %d ms virtuell, verworfen A→B %d/%d, Retransmits %d, SRTT %.1f ms, "
                        + "RTTVAR %.1f ms, RTO %d ms, unreliable angekommen %d/%d%n", now, linkA.droppedPackets(),
                linkA.sentPackets(), a.retransmissions(), a.srttMillis(), a.rttVarMillis(), a.rtoMillis(),
                inboxB.unreliable, messages);
        assertTrue(linkA.droppedPackets() > linkA.sentPackets() / 20, "Verlust wurde simuliert");
        List<Integer> expected = new ArrayList<>();
        for (int i = 0; i < messages; i++) {
            expected.add(i);
        }
        assertEquals(messages, inboxB.ordered.size(), "A→B vollständig");
        assertEquals(messages, inboxA.ordered.size(), "B→A vollständig");
        assertTrue(expected.equals(inboxB.ordered), "A→B in Sendereihenfolge");
        assertTrue(expected.equals(inboxA.ordered), "B→A in Sendereihenfolge");
        assertEquals(messages, inboxB.unordered.size(), "A→B ungeordnet vollständig");
        assertEquals(0, inboxB.unorderedDuplicates);
        assertTrue(inboxB.unreliable < messages, "Unreliable-Kanal verliert Nachrichten");
        assertTrue(a.retransmissions() > 0);
        assertTrue(a.srttMillis() >= 40 && a.srttMillis() < 600, "SRTT " + a.srttMillis());
        assertTrue(a.rtoMillis() >= 100, "RTO " + a.rtoMillis());
    }

    @Test
    void rttEstimationFollowsRfc6298() {
        LoopbackDatagramLink[] wires = LoopbackDatagramLink.pair();
        SimulatedNetworkLink linkA = new SimulatedNetworkLink(wires[0], 1, 0, 50, 0);
        SimulatedNetworkLink linkB = new SimulatedNetworkLink(wires[1], 2, 0, 50, 0);
        KagTransport a = new KagTransport(linkA);
        KagTransport b = new KagTransport(linkB);
        Inbox sink = new Inbox();
        assertEquals(1000, a.rtoMillis(), "initialer RTO nach RFC 6298");
        a.send(KagTransport.Channel.RELIABLE_ORDERED, message(1, 4));
        for (long now = 0; now <= 200; now += 10) {
            linkA.pump(now);
            linkB.pump(now);
            a.update(now, sink);
            b.update(now, sink);
        }
        assertEquals(1, a.rttSamples());
        assertEquals(100.0, a.srttMillis(), 1e-9);
        assertEquals(50.0, a.rttVarMillis(), 1e-9);
        assertEquals(300, a.rtoMillis(), "RTO = SRTT + max(G, 4·RTTVAR)");
        assertEquals(0, a.pendingReliable());
    }

    @Test
    void selectiveAckBitsAcknowledgeOutOfOrderPacketsWithoutRetransmission() {
        LoopbackDatagramLink[] wires = LoopbackDatagramLink.pair();
        SimulatedNetworkLink jittery = new SimulatedNetworkLink(wires[0], 9, 0, 0, 60);
        KagTransport a = new KagTransport(jittery);
        KagTransport b = new KagTransport(wires[1]);
        Inbox inbox = new Inbox();
        for (int i = 0; i < 30; i++) {
            a.send(KagTransport.Channel.RELIABLE_ORDERED, message(i, 4));
            a.flush(i);
        }
        for (long now = 30; now < 400; now += 5) {
            a.update(now, inbox);
            b.update(now, inbox);
        }
        List<Integer> expected = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            expected.add(i);
        }
        assertEquals(expected, inbox.ordered);
        assertEquals(0, a.pendingReliable());
        assertEquals(0, a.retransmissions(), "alle Pakete per ack/ackBits bestätigt");
    }

    @Test
    void worksOverRealDatagramChannelsOnLoopbackWithSimulatedLoss() throws Exception {
        UdpDatagramLink[] udp = UdpDatagramLink.loopbackPair(1200);
        assertTrue(udp[0].localAddress().getPort() > 0);
        int messages = 400;
        CountDownLatch done = new CountDownLatch(1);
        Inbox inbox = new Inbox();
        try (KagTransport a = new KagTransport(new SimulatedNetworkLink(udp[0], 3, 0.10, 0, 30));
             KagTransport b = new KagTransport(udp[1])) {
            for (int i = 0; i < messages; i++) {
                a.send(KagTransport.Channel.RELIABLE_ORDERED, message(i, 32));
            }
            KagTransport.MessageHandler handler = (channel, payload) -> {
                inbox.onMessage(channel, payload);
                if (inbox.ordered.size() == messages) {
                    done.countDown();
                }
            };
            long start = System.nanoTime();
            long virtual = 0;
            while (done.getCount() > 0 && System.nanoTime() - start < TimeUnit.SECONDS.toNanos(20)) {
                a.update(virtual, inbox);
                b.update(virtual, handler);
                virtual += 5;
                Thread.onSpinWait();
            }
            assertTrue(done.await(1, TimeUnit.SECONDS), "Nicht alle UDP-Nachrichten angekommen: "
                    + inbox.ordered.size());
        }
        for (int i = 0; i < messages; i++) {
            assertEquals(i, inbox.ordered.get(i));
        }
    }

    @Test
    void rejectsOversizedMessagesAndInvalidConfig() {
        KagTransport t = new KagTransport(LoopbackDatagramLink.pair()[0]);
        assertThrows(IllegalArgumentException.class,
                () -> t.send(KagTransport.Channel.RELIABLE_ORDERED, new byte[t.maxPayloadBytes() + 1]));
        assertThrows(IllegalArgumentException.class, () -> new KagTransport.Config(10, 0, 1000, 100, 60_000, 4));
        assertThrows(IllegalArgumentException.class,
                () -> new SimulatedNetworkLink(LoopbackDatagramLink.pair()[0], 1, 1.0, 0, 0));
    }
}

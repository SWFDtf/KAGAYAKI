package de.swfdtf.core;

import de.swfdtf.core.StreamControlBackchannel.ControlEvent;
import de.swfdtf.core.StreamControlBackchannel.EventKind;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link StreamControlBackchannel} ({@code #6050}).
 */
class StreamControlBackchannelTest {

    private static final long MS = 1_000_000L;

    /**
     * Simulierter unzuverlässiger Datagrammkanal (wie ein WebRTC-Datenkanal mit {@code ordered=false,
     * maxRetransmits=0}): Verlust, Zufallsverzögerung (→ Umordnung), Duplikate und Bitfehler.
     */
    private static final class LossyLink implements StreamControlBackchannel.DatagramSink {
        private record InTransit(long deliverAt, long order, byte[] datagram) {
        }

        private final Random random;
        private final double loss;
        private final PriorityQueue<InTransit> queue = new PriorityQueue<>((a, b) -> a.deliverAt != b.deliverAt
                ? Long.compare(a.deliverAt, b.deliverAt) : Long.compare(a.order, b.order));
        private Consumer<byte[]> target;
        private long now;
        private long counter;
        private int sent;

        LossyLink(long seed, double loss) {
            this.random = new Random(seed);
            this.loss = loss;
        }

        @Override
        public void send(byte[] datagram) {
            sent++;
            if (random.nextDouble() < loss) {
                return;
            }
            int copies = random.nextDouble() < 0.05 ? 2 : 1;
            for (int c = 0; c < copies; c++) {
                byte[] copy = datagram.clone();
                if (random.nextDouble() < 0.02) {
                    copy[random.nextInt(copy.length)] ^= (byte) (1 << random.nextInt(8));
                }
                queue.add(new InTransit(now + (5 + random.nextInt(56)) * MS, counter++, copy));
            }
        }

        void advanceTo(long time) {
            now = time;
            while (!queue.isEmpty() && queue.peek().deliverAt <= time) {
                target.accept(queue.poll().datagram);
            }
        }
    }

    /**
     * Akzeptanz {@code #6050}: 600 Klicks (Down/Up-Paare) plus Bewegungen und Befehle erreichen den Host über einen
     * Kanal mit 25 % Verlust, Umordnung, Duplikaten und Bitfehlern vollständig und in Reihenfolge.
     */
    @Test
    void clicksReachHostCompletelyAndInOrderOverLossyChannel() {
        LossyLink upstream = new LossyLink(6050L, 0.25);
        LossyLink downstream = new LossyLink(6051L, 0.25);
        List<ControlEvent> received = new ArrayList<>();
        StreamControlBackchannel.ClientSender client =
                new StreamControlBackchannel.ClientSender(upstream, 32, 80 * MS);
        StreamControlBackchannel.HostReceiver host = new StreamControlBackchannel.HostReceiver(downstream,
                received::add);
        upstream.target = host::onDatagram;
        downstream.target = client::onDatagram;

        List<ControlEvent> sent = new ArrayList<>();
        Random input = new Random(42);
        for (int i = 0; i < 600; i++) {
            int x = input.nextInt(1920);
            int y = input.nextInt(1080);
            sent.add(new ControlEvent(EventKind.POINTER_MOVE, x, y, 0, ""));
            sent.add(new ControlEvent(EventKind.POINTER_DOWN, x, y, i % 3, ""));
            sent.add(new ControlEvent(EventKind.POINTER_UP, x, y, i % 3, ""));
            if (i % 100 == 0) {
                sent.add(new ControlEvent(EventKind.COMMAND, 0, 0, 0, "pause ⏸ " + i));
            }
        }

        int next = 0;
        long time = 0;
        while ((next < sent.size() || client.outstanding() > 0) && time < 120_000 * MS) {
            time += MS;
            if (next < sent.size() && time % (4 * MS) == 0) {
                client.offer(sent.get(next++)); // Klickrate 250 Ereignisse/s
            }
            upstream.advanceTo(time);
            downstream.advanceTo(time);
            client.poll(time);
        }

        assertEquals(0, client.outstanding(), "Client hat unbestätigte Ereignisse");
        assertEquals(sent, received, "Ereignisse fehlen oder sind umgeordnet");
        assertEquals(sent.size(), host.delivered());
        assertTrue(client.retransmissions() > 0, "Verlustkanal muss Wiederholungen erzwingen");
        System.out.printf("BACKCHANNEL #6050: %d Ereignisse vollständig/geordnet, %d Wiederholungen, "
                + "%d Duplikate verworfen, %.1f s simuliert%n", received.size(), client.retransmissions(),
                host.duplicates(), time / 1e9);
    }

    @Test
    void foreignAndCorruptDatagramsAreIgnored() {
        List<ControlEvent> received = new ArrayList<>();
        List<byte[]> acks = new ArrayList<>();
        StreamControlBackchannel.HostReceiver host = new StreamControlBackchannel.HostReceiver(acks::add,
                received::add);
        host.onDatagram(new byte[] {1, 2, 3});
        host.onDatagram(new PortableBinaryWriter("other", 1).writeU8(1).toByteArray());
        host.onDatagram(new PortableBinaryWriter(StreamControlBackchannel.SCHEMA_TAG, 1).writeU8(1).toByteArray());
        assertTrue(received.isEmpty());
        assertTrue(acks.isEmpty());

        List<byte[]> wire = new ArrayList<>();
        StreamControlBackchannel.ClientSender client = new StreamControlBackchannel.ClientSender(wire::add, 4, MS);
        client.offer(new ControlEvent(EventKind.KEY_DOWN, 0, 0, 32, null));
        client.poll(0);
        host.onDatagram(wire.get(0));
        host.onDatagram(wire.get(0));
        assertEquals(List.of(new ControlEvent(EventKind.KEY_DOWN, 0, 0, 32, "")), received);
        assertEquals(1, host.duplicates());
        client.onDatagram(acks.get(0));
        assertEquals(0, client.outstanding());
    }
}

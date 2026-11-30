package de.swfdtf.net;

import java.util.Arrays;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * In-Memory-Datagramm-Link ({@code #5022}): zwei über {@link #pair()} verbundene Enden tauschen Datagramme
 * verlustfrei und in Reihenfolge über thread-sichere Warteschlangen aus. Basis für deterministische Tests (meist
 * zusammen mit {@link SimulatedNetworkLink}).
 */
public final class LoopbackDatagramLink implements DatagramLink {

    private final Queue<byte[]> inbox;
    private final Queue<byte[]> outbox;
    private volatile boolean closed;

    private LoopbackDatagramLink(Queue<byte[]> inbox, Queue<byte[]> outbox) {
        this.inbox = inbox;
        this.outbox = outbox;
    }

    /**
     * Erzeugt zwei miteinander verbundene Enden.
     *
     * @return Array der Länge 2 ({@code [a, b]})
     */
    public static LoopbackDatagramLink[] pair() {
        Queue<byte[]> ab = new ConcurrentLinkedQueue<>();
        Queue<byte[]> ba = new ConcurrentLinkedQueue<>();
        return new LoopbackDatagramLink[] {new LoopbackDatagramLink(ba, ab), new LoopbackDatagramLink(ab, ba)};
    }

    @Override
    public void send(byte[] data, int length, long nowMillis) {
        if (!closed) {
            outbox.add(Arrays.copyOf(data, length));
        }
    }

    @Override
    public int receive(byte[] dst, long nowMillis) {
        if (closed) {
            return -1;
        }
        byte[] packet = inbox.poll();
        if (packet == null) {
            return -1;
        }
        int length = Math.min(packet.length, dst.length);
        System.arraycopy(packet, 0, dst, 0, length);
        return length;
    }

    @Override
    public void close() {
        closed = true;
    }
}

package de.swfdtf.ai;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Studio-Seite des Behavior-Tree-Live-Debuggers ({@code #4431}): empfängt Status-Deltas und Pausenmeldungen auf einem
 * Lese-Thread und steuert Breakpoints. Befehle gehören zu einem einzigen Aufrufer-Thread.
 */
public final class BtDebugClient implements AutoCloseable {

    private static final long ACK_TIMEOUT_MILLIS = 5_000;

    /** Meldung der Engine. */
    public sealed interface Event permits Delta, Paused {
    }

    /**
     * Zustandsänderung eines Knotens.
     *
     * @param node   Knotenindex in Vorordnung
     * @param status neues Ergebnis oder {@code null} bei Abbruch
     */
    public record Change(int node, BtStatus status) {
    }

    /**
     * Änderungen seit der letzten Meldung.
     *
     * @param agent         Agentenindex
     * @param tick          Tick-Nummer des Servers
     * @param tickNanos     Dauer des Ticks ({@code 0} vor einer Pause)
     * @param changes       geänderte Knoten
     * @param sentNanos     {@link System#nanoTime()} beim Senden
     * @param receivedNanos {@link System#nanoTime()} beim Empfang (nur im selben Prozess vergleichbar)
     */
    public record Delta(int agent, long tick, long tickNanos, List<Change> changes, long sentNanos,
                        long receivedNanos) implements Event {
    }

    /**
     * Der Tick steht vor der Auswertung eines Knotens.
     *
     * @param agent         Agentenindex
     * @param node          Knotenindex
     * @param sentNanos     Sendezeit
     * @param receivedNanos Empfangszeit
     */
    public record Paused(int agent, int node, long sentNanos, long receivedNanos) implements Event {
    }

    private final Socket socket;
    private final DataOutputStream out;
    private final BlockingQueue<Event> events = new LinkedBlockingQueue<>();
    private final BlockingQueue<Integer> acks = new LinkedBlockingQueue<>();

    /**
     * Verbindet sich mit einem lokalen {@link BtDebugServer}.
     *
     * @param port Port
     * @throws IOException wenn die Verbindung scheitert
     */
    public BtDebugClient(int port) throws IOException {
        socket = new Socket(InetAddress.getLoopbackAddress(), port);
        socket.setTcpNoDelay(true);
        out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
        DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
        Thread reader = new Thread(() -> readLoop(in), "bt-debug-client");
        reader.setDaemon(true);
        reader.start();
    }

    /**
     * Holt die nächste Meldung.
     *
     * @param timeoutMillis Höchstwartezeit
     * @return Meldung oder {@code null} bei Zeitablauf
     * @throws InterruptedException bei Unterbrechung
     */
    public Event poll(long timeoutMillis) throws InterruptedException {
        return events.poll(timeoutMillis, TimeUnit.MILLISECONDS);
    }

    /**
     * Setzt einen Breakpoint und wartet auf die Bestätigung.
     *
     * @param node Knotenindex
     * @throws IOException          wenn keine Bestätigung eintrifft
     * @throws InterruptedException bei Unterbrechung
     */
    public void setBreakpoint(int node) throws IOException, InterruptedException {
        breakpoint(BtDebugProtocol.SET_BREAKPOINT, node);
    }

    /**
     * Entfernt einen Breakpoint und wartet auf die Bestätigung.
     *
     * @param node Knotenindex
     * @throws IOException          wenn keine Bestätigung eintrifft
     * @throws InterruptedException bei Unterbrechung
     */
    public void clearBreakpoint(int node) throws IOException, InterruptedException {
        breakpoint(BtDebugProtocol.CLEAR_BREAKPOINT, node);
    }

    /**
     * Setzt einen angehaltenen Tick fort.
     *
     * @throws IOException bei Verbindungsfehlern
     */
    public void resume() throws IOException {
        BtDebugProtocol.write(out, BtDebugProtocol.RESUME, new byte[0]);
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }

    private void breakpoint(int type, int node) throws IOException, InterruptedException {
        acks.clear();
        BtDebugProtocol.write(out, type, ByteBuffer.allocate(2).putShort((short) node).array());
        Integer ack = acks.poll(ACK_TIMEOUT_MILLIS, TimeUnit.MILLISECONDS);
        if (ack == null || ack != node) {
            throw new IOException("breakpoint not acknowledged: " + node);
        }
    }

    private void readLoop(DataInputStream in) {
        try {
            while (true) {
                ByteBuffer frame = ByteBuffer.wrap(BtDebugProtocol.read(in));
                long received = System.nanoTime();
                int type = frame.get();
                if (type == BtDebugProtocol.DELTA) {
                    events.add(delta(frame, received));
                } else if (type == BtDebugProtocol.PAUSED) {
                    events.add(new Paused(frame.getInt(), frame.getShort() & 0xFFFF, frame.getLong(), received));
                } else if (type == BtDebugProtocol.ACK) {
                    acks.add(frame.getShort() & 0xFFFF);
                }
            }
        } catch (IOException e) {
            // Verbindung beendet: es folgen keine Meldungen mehr
        }
    }

    private static Delta delta(ByteBuffer frame, long received) {
        int agent = frame.getInt();
        long tick = frame.getLong();
        long sentNanos = frame.getLong();
        long tickNanos = frame.getLong();
        int count = frame.getInt();
        List<Change> changes = new ArrayList<>(count);
        BtStatus[] statuses = BtStatus.values();
        for (int i = 0; i < count; i++) {
            int node = frame.getShort() & 0xFFFF;
            int status = frame.get();
            changes.add(new Change(node, status == BtDebugProtocol.ABORTED ? null : statuses[status]));
        }
        return new Delta(agent, tick, tickNanos, List.copyOf(changes), sentNanos, received);
    }
}

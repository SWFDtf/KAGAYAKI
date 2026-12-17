package de.swfdtf.ai;

import java.io.BufferedOutputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicIntegerArray;

/**
 * Engine-Seite des Behavior-Tree-Live-Debuggers ({@code #4431}): lauscht nur auf Loopback, streamt je Tick die
 * geänderten Knotenzustände samt Tick-Dauer und hält den Tick-Thread unmittelbar <em>vor</em> der Auswertung eines
 * Knotens mit Breakpoint an, bis der Client fortsetzt oder die Verbindung endet. Wird als {@link BtTracer} an eine
 * {@link BehaviorTreeRuntime} gehängt; die Tracer-Methoden gehören zu genau einem Tick-Thread. Genau ein Client.
 */
public final class BtDebugServer implements BtTracer, AutoCloseable {

    private static final byte UNKNOWN = -1;

    private final ServerSocket server;
    private final int nodeCount;
    private final AtomicIntegerArray breakpoints;
    private final Semaphore resume = new Semaphore(0);
    private final CountDownLatch connected = new CountDownLatch(1);
    private final Map<Integer, byte[]> sent = new HashMap<>();
    private final ByteArrayOutputStream changes = new ByteArrayOutputStream();
    private final Thread reader;
    private volatile Socket client;
    private volatile DataOutputStream out;
    private volatile boolean resync;
    private long tick;

    /**
     * Öffnet den Server.
     *
     * @param nodeCount Knotenzahl des Baums (höchstens 65535)
     * @param port      TCP-Port, {@code 0} = beliebig
     * @throws IOException wenn der Port nicht geöffnet werden kann
     */
    public BtDebugServer(int nodeCount, int port) throws IOException {
        if (nodeCount < 1 || nodeCount > 0xFFFF) {
            throw new IllegalArgumentException("nodeCount out of range");
        }
        this.nodeCount = nodeCount;
        this.breakpoints = new AtomicIntegerArray(nodeCount);
        this.server = new ServerSocket(port, 1, InetAddress.getLoopbackAddress());
        this.reader = new Thread(this::serve, "bt-debug-server");
        reader.setDaemon(true);
        reader.start();
    }

    /**
     * Lokaler Port.
     *
     * @return Port
     */
    public int port() {
        return server.getLocalPort();
    }

    /**
     * Wartet auf den ersten Client.
     *
     * @param timeoutMillis Höchstwartezeit
     * @return {@code true}, wenn verbunden
     * @throws InterruptedException bei Unterbrechung
     */
    public boolean awaitClient(long timeoutMillis) throws InterruptedException {
        return connected.await(timeoutMillis, TimeUnit.MILLISECONDS);
    }

    @Override
    public void beforeNode(int agent, int node) {
        if (out == null || breakpoints.get(node) == 0) {
            return;
        }
        resume.drainPermits();
        flush(agent, 0);
        send(BtDebugProtocol.PAUSED, ByteBuffer.allocate(14).putInt(agent).putShort((short) node)
                .putLong(System.nanoTime()).array());
        if (out == null) {
            return;
        }
        try {
            resume.acquire();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void afterNode(int agent, int node, BtStatus status) {
        record(agent, node, status.ordinal());
    }

    @Override
    public void aborted(int agent, int node) {
        record(agent, node, BtDebugProtocol.ABORTED);
    }

    @Override
    public void tickFinished(int agent, long durationNanos) {
        tick++;
        flush(agent, durationNanos);
    }

    @Override
    public void close() throws IOException {
        server.close();
        drop();
        try {
            reader.join(2_000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private void record(int agent, int node, int status) {
        if (out == null) {
            return;
        }
        if (resync) {
            resync = false;
            sent.clear();
            changes.reset();
        }
        byte[] last = sent.computeIfAbsent(agent, a -> {
            byte[] fresh = new byte[nodeCount];
            Arrays.fill(fresh, UNKNOWN);
            return fresh;
        });
        if (last[node] != status) {
            last[node] = (byte) status;
            changes.write(node >>> 8);
            changes.write(node);
            changes.write(status);
        }
    }

    private void flush(int agent, long durationNanos) {
        if (out == null) {
            return;
        }
        byte[] body = changes.toByteArray();
        changes.reset();
        send(BtDebugProtocol.DELTA, ByteBuffer.allocate(32 + body.length).putInt(agent).putLong(tick)
                .putLong(System.nanoTime()).putLong(durationNanos).putInt(body.length / 3).put(body).array());
    }

    private void send(int type, byte[] payload) {
        DataOutputStream target = out;
        if (target == null) {
            return;
        }
        try {
            BtDebugProtocol.write(target, type, payload);
        } catch (IOException e) {
            drop();
        }
    }

    private void serve() {
        while (!server.isClosed()) {
            try (Socket socket = server.accept()) {
                socket.setTcpNoDelay(true);
                DataInputStream in = new DataInputStream(socket.getInputStream());
                client = socket;
                resync = true;
                out = new DataOutputStream(new BufferedOutputStream(socket.getOutputStream()));
                connected.countDown();
                while (true) {
                    handle(ByteBuffer.wrap(BtDebugProtocol.read(in)));
                }
            } catch (IOException e) {
                // Client getrennt oder Server geschlossen
                drop();
            }
        }
    }

    private void handle(ByteBuffer frame) throws IOException {
        int type = frame.get();
        if (type == BtDebugProtocol.RESUME) {
            resume.release();
            return;
        }
        if ((type != BtDebugProtocol.SET_BREAKPOINT && type != BtDebugProtocol.CLEAR_BREAKPOINT)
                || frame.remaining() < 2) {
            throw new IOException("unknown frame " + type);
        }
        int node = frame.getShort() & 0xFFFF;
        if (node < nodeCount) {
            breakpoints.set(node, type == BtDebugProtocol.SET_BREAKPOINT ? 1 : 0);
        }
        send(BtDebugProtocol.ACK, ByteBuffer.allocate(2).putShort((short) node).array());
    }

    private void drop() {
        out = null;
        Socket socket = client;
        client = null;
        for (int i = 0; i < nodeCount; i++) {
            breakpoints.set(i, 0);
        }
        resume.release();
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException e) {
                // bereits geschlossen
            }
        }
    }
}

package de.swfdtf.net;

import de.swfdtf.core.LocalWebSocketServer;

import java.io.IOException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Desktop-Seite des WebSocket-Transports für Browser-Clients ({@code #5079}). Eine Binärnachricht trägt genau ein
 * Datagramm;
 * darüber läuft unverändert {@link KagTransport}, dessen drei Kanäle damit dieselbe Semantik wie über UDP
 * haben. Die Browser-Seite ist {@code de.swfdtf.web.online.BrowserWebSocketTransport}.
 */
public final class WebSocketTransport implements DatagramLink {

    private static final int QUEUE_LIMIT = 1024;

    private final LocalWebSocketServer.Connection connection;
    private final BlockingQueue<byte[]> inbox = new LinkedBlockingQueue<>(QUEUE_LIMIT);

    private WebSocketTransport(LocalWebSocketServer.Connection connection) {
        this.connection = connection;
    }

    /** Annahmestelle für Browser-Clients auf dem Loopback-Interface. */
    public static final class Host implements AutoCloseable {

        private final BlockingQueue<WebSocketTransport> accepted = new LinkedBlockingQueue<>();
        private final LocalWebSocketServer server;

        /**
         * Startet die Annahmestelle.
         *
         * @param port Port; {@code 0} wählt einen freien Port
         * @throws IOException wenn der Port nicht gebunden werden kann
         */
        public Host(int port) throws IOException {
            server = new LocalWebSocketServer(port, connection -> {
                WebSocketTransport transport = new WebSocketTransport(connection);
                accepted.add(transport);
                transport.pump();
            });
        }

        /**
         * Gebundener Port.
         *
         * @return Port
         */
        public int port() {
            return server.port();
        }

        /**
         * Wartet auf den nächsten Client.
         *
         * @param timeoutMillis Wartezeit
         * @return Transport oder {@code null} nach Ablauf
         * @throws InterruptedException bei Unterbrechung
         */
        public WebSocketTransport accept(long timeoutMillis) throws InterruptedException {
            return accepted.poll(timeoutMillis, TimeUnit.MILLISECONDS);
        }

        @Override
        public void close() throws IOException {
            server.close();
        }
    }

    private void pump() {
        try {
            LocalWebSocketServer.Message message;
            while ((message = connection.receive()) != null) {
                if (!message.text()) {
                    // Voller Puffer verwirft wie ein UDP-Socket; KagTransport wiederholt Zuverlässiges.
                    inbox.offer(message.payload());
                }
            }
        } catch (IOException gone) {
            // Verbindung beendet.
        }
    }

    @Override
    public void send(byte[] data, int length, long nowMillis) {
        try {
            connection.sendBinary(data, length);
        } catch (IOException lost) {
            // Wie ein verlorenes Datagramm.
        }
    }

    @Override
    public int receive(byte[] dst, long nowMillis) {
        byte[] next;
        while ((next = inbox.poll()) != null) {
            if (next.length <= dst.length) {
                System.arraycopy(next, 0, dst, 0, next.length);
                return next.length;
            }
        }
        return -1;
    }

    @Override
    public void close() {
        try {
            connection.close();
        } catch (IOException ignored) {
            // Bereits geschlossen.
        }
    }
}

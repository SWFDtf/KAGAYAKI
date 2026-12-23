package de.swfdtf.core;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Kleiner WebSocket-Server (RFC 6455) in reinem Java für Browser-Gegenstellen ({@code #5079}, {@code #5080},
 * {@code #2015}). Normale {@code GET}-Anfragen können zusätzlich eine eingebettete Seite ausliefern.
 *
 * <p>Verbindungen mit fremdem {@code Origin} werden abgewiesen: erlaubt sind Aufrufer ohne {@code Origin}
 * (keine Browser), Seiten von Loopback-Adressen und Seiten, die dieser Server selbst ausgeliefert hat. Jede
 * Verbindung läuft in einem eigenen virtuellen Thread.</p>
 */
public final class LocalWebSocketServer implements AutoCloseable {

    /** Größte angenommene Nachricht in Bytes. */
    public static final int MAX_MESSAGE_BYTES = 1 << 20;

    private static final String GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";
    private static final int MAX_HEAD_BYTES = 8192;
    private static final int OP_CONTINUATION = 0x0;
    private static final int OP_TEXT = 0x1;
    private static final int OP_BINARY = 0x2;
    private static final int OP_CLOSE = 0x8;
    private static final int OP_PING = 0x9;
    private static final int OP_PONG = 0xA;

    /**
     * Ausgelieferte Datei.
     *
     * @param contentType MIME-Typ
     * @param body        Inhalt
     */
    public record Resource(String contentType, byte[] body) {
    }

    /**
     * Empfangene Nachricht.
     *
     * @param text    {@code true} für Textnachrichten
     * @param payload Nutzdaten
     */
    public record Message(boolean text, byte[] payload) {

        /**
         * Nutzdaten als UTF-8-Text.
         *
         * @return Text
         */
        public String asText() {
            return new String(payload, StandardCharsets.UTF_8);
        }
    }

    /** Eine offene Verbindung. Senden ist thread-sicher, Empfangen erfolgt von genau einem Thread. */
    public static final class Connection implements AutoCloseable {

        private final Socket socket;
        private final DataInputStream in;
        private final OutputStream out;

        private Connection(Socket socket, InputStream in) throws IOException {
            this.socket = socket;
            this.in = new DataInputStream(in);
            this.out = socket.getOutputStream();
        }

        /**
         * Sendet eine Textnachricht.
         *
         * @param text Text
         * @throws IOException bei Schreibfehlern
         */
        public void sendText(String text) throws IOException {
            byte[] data = text.getBytes(StandardCharsets.UTF_8);
            send(OP_TEXT, data, data.length);
        }

        /**
         * Sendet eine Binärnachricht.
         *
         * @param data   Puffer
         * @param length Anzahl Bytes ab Index 0
         * @throws IOException bei Schreibfehlern
         */
        public void sendBinary(byte[] data, int length) throws IOException {
            send(OP_BINARY, data, length);
        }

        private synchronized void send(int opcode, byte[] data, int length) throws IOException {
            ByteArrayOutputStream frame = new ByteArrayOutputStream(length + 10);
            frame.write(0x80 | opcode);
            if (length < 126) {
                frame.write(length);
            } else if (length <= 0xFFFF) {
                frame.write(126);
                frame.write(length >>> 8);
                frame.write(length);
            } else {
                frame.write(127);
                for (int shift = 56; shift >= 0; shift -= 8) {
                    frame.write((int) ((long) length >>> shift));
                }
            }
            frame.write(data, 0, length);
            out.write(frame.toByteArray());
            out.flush();
        }

        /**
         * Wartet auf die nächste Nachricht; Ping und Fragmente werden intern behandelt.
         *
         * @return Nachricht oder {@code null} nach dem Schließen
         * @throws IOException bei Protokoll- oder Lesefehlern
         */
        public Message receive() throws IOException {
            ByteArrayOutputStream message = new ByteArrayOutputStream();
            int type = -1;
            while (true) {
                int b0;
                try {
                    b0 = in.readUnsignedByte();
                } catch (EOFException closed) {
                    return null;
                }
                int b1 = in.readUnsignedByte();
                long length = b1 & 0x7F;
                if (length == 126) {
                    length = in.readUnsignedShort();
                } else if (length == 127) {
                    length = in.readLong();
                }
                if ((b1 & 0x80) == 0 || length < 0 || length > MAX_MESSAGE_BYTES - message.size()) {
                    throw new IOException("Ungültiger WebSocket-Frame");
                }
                byte[] mask = new byte[4];
                in.readFully(mask);
                byte[] payload = new byte[(int) length];
                in.readFully(payload);
                for (int i = 0; i < payload.length; i++) {
                    payload[i] ^= mask[i & 3];
                }
                int opcode = b0 & 0x0F;
                if (opcode == OP_CLOSE) {
                    return null;
                }
                if (opcode == OP_PING) {
                    send(OP_PONG, payload, payload.length);
                    continue;
                }
                if (opcode == OP_PONG) {
                    continue;
                }
                if (opcode != OP_CONTINUATION) {
                    type = opcode;
                }
                message.writeBytes(payload);
                if ((b0 & 0x80) != 0 && (type == OP_TEXT || type == OP_BINARY)) {
                    return new Message(type == OP_TEXT, message.toByteArray());
                }
            }
        }

        @Override
        public void close() throws IOException {
            socket.close();
        }
    }

    private final ServerSocket server;
    private final Function<String, Resource> pages;
    private final Consumer<Connection> handler;
    private final Set<Socket> clients = ConcurrentHashMap.newKeySet();

    /**
     * Startet den Server auf dem Loopback-Interface ohne eingebettete Seite.
     *
     * @param port    Port; {@code 0} wählt einen freien Port
     * @param handler Sitzung je Verbindung; endet mit der Rückkehr
     * @throws IOException wenn der Port nicht gebunden werden kann
     */
    public LocalWebSocketServer(int port, Consumer<Connection> handler) throws IOException {
        this(InetAddress.getLoopbackAddress(), port, path -> null, handler);
    }

    /**
     * Startet den Server.
     *
     * @param bind    Adresse; außerhalb von Loopback muss der Aufrufer selbst authentifizieren
     * @param port    Port; {@code 0} wählt einen freien Port
     * @param pages   Datei zu einem Pfad (beginnt mit {@code /}) oder {@code null}
     * @param handler Sitzung je Verbindung
     * @throws IOException wenn der Port nicht gebunden werden kann
     */
    public LocalWebSocketServer(InetAddress bind, int port, Function<String, Resource> pages,
                                Consumer<Connection> handler) throws IOException {
        this.pages = pages;
        this.handler = handler;
        server = new ServerSocket();
        server.bind(new InetSocketAddress(bind, port));
        Thread.ofVirtual().name("kagayaki-ws-accept").start(this::acceptLoop);
    }

    /**
     * Gebundener Port.
     *
     * @return Port
     */
    public int port() {
        return server.getLocalPort();
    }

    private void acceptLoop() {
        while (!server.isClosed()) {
            try {
                Socket socket = server.accept();
                clients.add(socket);
                Thread.ofVirtual().name("kagayaki-ws-client").start(() -> serve(socket));
            } catch (IOException closed) {
                return;
            }
        }
    }

    private void serve(Socket socket) {
        try (socket) {
            socket.setTcpNoDelay(true);
            InputStream in = socket.getInputStream();
            String head = readHead(in);
            if (head == null) {
                return;
            }
            String[] lines = head.split("\r\n");
            String[] request = lines[0].split(" ");
            if (request.length < 3 || !request[0].equals("GET")) {
                return;
            }
            Map<String, String> headers = new HashMap<>();
            for (int i = 1; i < lines.length; i++) {
                int colon = lines[i].indexOf(':');
                if (colon > 0) {
                    headers.put(lines[i].substring(0, colon).strip().toLowerCase(Locale.ROOT),
                            lines[i].substring(colon + 1).strip());
                }
            }
            OutputStream out = socket.getOutputStream();
            String key = headers.get("sec-websocket-key");
            if (key == null || !"websocket".equalsIgnoreCase(headers.get("upgrade"))) {
                respond(out, pages.apply(request[1]));
            } else if (!originAllowed(headers.get("origin"), headers.get("host"))) {
                out.write("HTTP/1.1 403 Forbidden\r\nConnection: close\r\n\r\n".getBytes(StandardCharsets.US_ASCII));
            } else {
                out.write(("HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n"
                        + "Sec-WebSocket-Accept: " + acceptKey(key) + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
                out.flush();
                handler.accept(new Connection(socket, in));
            }
        } catch (IOException gone) {
            // Gegenstelle getrennt: Sitzung endet.
        } finally {
            clients.remove(socket);
        }
    }

    private static void respond(OutputStream out, Resource resource) throws IOException {
        byte[] body = resource == null ? new byte[0] : resource.body();
        String head = resource == null ? "HTTP/1.1 404 Not Found\r\n"
                : "HTTP/1.1 200 OK\r\nContent-Type: " + resource.contentType() + "\r\nCache-Control: no-store\r\n";
        out.write((head + "Content-Length: " + body.length + "\r\nConnection: close\r\n\r\n")
                .getBytes(StandardCharsets.US_ASCII));
        out.write(body);
        out.flush();
    }

    /**
     * Prüft die Herkunft eines Browser-Aufrufs.
     *
     * @param origin Header {@code Origin} oder {@code null}
     * @param host   Header {@code Host} oder {@code null}
     * @return {@code true}, wenn die Verbindung erlaubt ist
     */
    static boolean originAllowed(String origin, String host) {
        if (origin == null) {
            return true;
        }
        try {
            URI uri = URI.create(origin);
            String name = uri.getHost();
            if (name == null) {
                return false;
            }
            return name.equals("127.0.0.1") || name.equals("localhost") || name.equals("[::1]")
                    || uri.getRawAuthority().equalsIgnoreCase(host);
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    private static String acceptKey(String key) {
        try {
            return Base64.getEncoder().encodeToString(MessageDigest.getInstance("SHA-1")
                    .digest((key + GUID).getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-1 nicht verfügbar", ex);
        }
    }

    private static String readHead(InputStream in) throws IOException {
        ByteArrayOutputStream head = new ByteArrayOutputStream();
        int matched = 0;
        while (head.size() < MAX_HEAD_BYTES) {
            int b = in.read();
            if (b < 0) {
                return null;
            }
            head.write(b);
            if (b == "\r\n\r\n".charAt(matched)) {
                matched++;
            } else {
                matched = b == '\r' ? 1 : 0;
            }
            if (matched == 4) {
                return head.toString(StandardCharsets.ISO_8859_1);
            }
        }
        return null;
    }

    @Override
    public void close() throws IOException {
        server.close();
        for (Socket socket : clients) {
            socket.close();
        }
    }
}

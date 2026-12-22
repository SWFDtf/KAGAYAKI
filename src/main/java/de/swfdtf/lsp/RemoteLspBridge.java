package de.swfdtf.lsp;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InterruptedIOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Arrays;
import java.util.Base64;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;

/**
 * Remote-Language-Server über WebSocket ({@code #5326}) für Browser-Editoren und Remote-Entwicklung.
 *
 * <p>Der Server nimmt WebSocket-Verbindungen (RFC 6455) auf dem Loopback-Interface an. Jede Verbindung führt eine
 * eigene Instanz von {@link VJavaLanguageServer} aus. Ein Textframe trägt genau eine JSON-RPC-Nachricht; intern
 * wird diese in das LSP-Basisprotokoll ({@code Content-Length}-Header) übersetzt, damit der bestehende
 * Nachrichtenpfad unverändert bleibt. Diagnosen und andere Benachrichtigungen gehen als Textframes zurück.</p>
 *
 * <p>Nur reines Java: Handshake über {@link MessageDigest} (SHA-1) und {@link Base64}, Framing über Streams.</p>
 */
public final class RemoteLspBridge implements AutoCloseable {

    /** Magische GUID aus RFC 6455 für den Accept-Schlüssel. */
    static final String WEBSOCKET_GUID = "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";

    private static final int OP_TEXT = 0x1;
    private static final int OP_BINARY = 0x2;
    private static final int OP_CLOSE = 0x8;
    private static final int OP_PING = 0x9;
    private static final int OP_PONG = 0xA;
    private static final int MAX_HEAD_BYTES = 8192;
    private static final int MAX_FRAME_BYTES = 16 * 1024 * 1024;
    private static final byte[] HEADER_END = "\r\n\r\n".getBytes(StandardCharsets.US_ASCII);

    private final ServerSocket server;
    private final Set<Socket> clients = ConcurrentHashMap.newKeySet();

    /**
     * Startet den Bridge-Server auf dem Loopback-Interface.
     *
     * @param port Port; {@code 0} wählt einen freien Port
     * @throws IOException wenn der Port nicht gebunden werden kann
     */
    public RemoteLspBridge(int port) throws IOException {
        server = new ServerSocket();
        server.setReuseAddress(true);
        server.bind(new InetSocketAddress(InetAddress.getLoopbackAddress(), port));
        Thread.ofVirtual().name("kagayaki-lsp-ws-accept").start(this::acceptLoop);
    }

    /**
     * Liefert den tatsächlich gebundenen Port.
     *
     * @return Port
     */
    public int port() {
        return server.getLocalPort();
    }

    /**
     * Berechnet den {@code Sec-WebSocket-Accept}-Wert zu einem Client-Schlüssel (RFC 6455, Abschnitt 4.2.2).
     *
     * @param clientKey Wert des Headers {@code Sec-WebSocket-Key}
     * @return Accept-Wert
     */
    public static String acceptKey(String clientKey) {
        try {
            MessageDigest sha1 = MessageDigest.getInstance("SHA-1");
            byte[] digest = sha1.digest((clientKey + WEBSOCKET_GUID).getBytes(StandardCharsets.US_ASCII));
            return Base64.getEncoder().encodeToString(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-1 nicht verfügbar", e);
        }
    }

    /**
     * Kodiert einen Serverframe (unmaskiert, FIN gesetzt).
     *
     * @param opcode  Opcode, z. B. {@code 0x1} für Text
     * @param payload Nutzlast
     * @return vollständiger Frame
     */
    public static byte[] encodeFrame(int opcode, byte[] payload) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(payload.length + 10);
        out.write(0x80 | opcode);
        if (payload.length < 126) {
            out.write(payload.length);
        } else if (payload.length <= 0xFFFF) {
            out.write(126);
            out.write(payload.length >>> 8);
            out.write(payload.length);
        } else {
            out.write(127);
            long len = payload.length;
            for (int shift = 56; shift >= 0; shift -= 8) {
                out.write((int) (len >>> shift));
            }
        }
        out.write(payload, 0, payload.length);
        return out.toByteArray();
    }

    /**
     * Liest einen Frame vom Client (maskiert, RFC 6455 Abschnitt 5.3) und entfernt die Maske.
     *
     * @param in Eingabestrom
     * @return Frame; {@code null} bei Verbindungsende
     * @throws IOException bei Protokollfehlern
     */
    static Frame readFrame(InputStream in) throws IOException {
        DataInputStream din = new DataInputStream(in);
        int b0;
        try {
            b0 = din.readUnsignedByte();
        } catch (java.io.EOFException e) {
            return null;
        }
        int b1 = din.readUnsignedByte();
        int opcode = b0 & 0x0F;
        boolean masked = (b1 & 0x80) != 0;
        long len = b1 & 0x7F;
        if (len == 126) {
            len = din.readUnsignedShort();
        } else if (len == 127) {
            len = din.readLong();
        }
        if (len < 0 || len > MAX_FRAME_BYTES) {
            throw new IOException("WebSocket-Frame zu groß: " + len);
        }
        byte[] mask = new byte[4];
        if (masked) {
            din.readFully(mask);
        }
        byte[] payload = new byte[(int) len];
        din.readFully(payload);
        if (masked) {
            for (int i = 0; i < payload.length; i++) {
                payload[i] ^= mask[i & 3];
            }
        }
        return new Frame(opcode, payload);
    }

    /**
     * Ein gelesener WebSocket-Frame.
     *
     * @param opcode  Opcode
     * @param payload unmaskierte Nutzlast
     */
    record Frame(int opcode, byte[] payload) {
    }

    private void acceptLoop() {
        while (!server.isClosed()) {
            try {
                Socket socket = server.accept();
                Thread.ofVirtual().name("kagayaki-lsp-ws-client").start(() -> serveClient(socket));
            } catch (IOException e) {
                return;
            }
        }
    }

    private void serveClient(Socket socket) {
        clients.add(socket);
        try (socket) {
            if (!handshake(socket)) {
                return;
            }
            WebSocketTransport transport = new WebSocketTransport(socket);
            new VJavaLanguageServer().run(transport);
        } catch (IOException e) {
            // Verbindung vom Client beendet oder fehlerhaft: Sitzung endet still.
        } finally {
            clients.remove(socket);
        }
    }

    private static boolean handshake(Socket socket) throws IOException {
        InputStream in = socket.getInputStream();
        byte[] head = readHead(in);
        if (head == null) {
            return false;
        }
        String key = null;
        boolean upgrade = false;
        for (String line : new String(head, StandardCharsets.ISO_8859_1).split("\r\n")) {
            int colon = line.indexOf(':');
            if (colon < 0) {
                continue;
            }
            String name = line.substring(0, colon).strip().toLowerCase(Locale.ROOT);
            String value = line.substring(colon + 1).strip();
            if (name.equals("sec-websocket-key")) {
                key = value;
            } else if (name.equals("upgrade") && value.equalsIgnoreCase("websocket")) {
                upgrade = true;
            }
        }
        if (key == null || !upgrade) {
            socket.getOutputStream().write(
                    "HTTP/1.1 400 Bad Request\r\nConnection: close\r\n\r\n".getBytes(StandardCharsets.US_ASCII));
            return false;
        }
        String response = "HTTP/1.1 101 Switching Protocols\r\n"
                + "Upgrade: websocket\r\n"
                + "Connection: Upgrade\r\n"
                + "Sec-WebSocket-Accept: " + acceptKey(key) + "\r\n\r\n";
        socket.getOutputStream().write(response.getBytes(StandardCharsets.US_ASCII));
        socket.getOutputStream().flush();
        return true;
    }

    private static byte[] readHead(InputStream in) throws IOException {
        ByteArrayOutputStream head = new ByteArrayOutputStream();
        int matched = 0;
        while (head.size() < MAX_HEAD_BYTES) {
            int b = in.read();
            if (b < 0) {
                return null;
            }
            head.write(b);
            matched = b == HEADER_END[matched] ? matched + 1 : (b == HEADER_END[0] ? 1 : 0);
            if (matched == HEADER_END.length) {
                return head.toByteArray();
            }
        }
        return null;
    }

    @Override
    public void close() throws IOException {
        server.close();
        for (Socket s : clients) {
            s.close();
        }
    }

    /** LSP-Transport über eine WebSocket-Verbindung: Textframes ↔ {@code Content-Length}-Nachrichten. */
    private static final class WebSocketTransport implements LspTransport {
        private final Socket socket;
        private final ChunkInputStream input = new ChunkInputStream();
        private final FrameSink output;

        WebSocketTransport(Socket socket) throws IOException {
            this.socket = socket;
            this.output = new FrameSink(socket.getOutputStream());
            Thread.ofVirtual().name("kagayaki-lsp-ws-reader").start(this::pump);
        }

        private void pump() {
            try {
                InputStream in = socket.getInputStream();
                while (true) {
                    Frame f = readFrame(in);
                    if (f == null || f.opcode() == OP_CLOSE) {
                        break;
                    }
                    if (f.opcode() == OP_PING) {
                        output.sendFrame(OP_PONG, f.payload());
                    } else if (f.opcode() == OP_TEXT || f.opcode() == OP_BINARY) {
                        byte[] header = ("Content-Length: " + f.payload().length + "\r\n\r\n")
                                .getBytes(StandardCharsets.US_ASCII);
                        byte[] message = new byte[header.length + f.payload().length];
                        System.arraycopy(header, 0, message, 0, header.length);
                        System.arraycopy(f.payload(), 0, message, header.length, f.payload().length);
                        input.offer(message);
                    }
                }
            } catch (IOException e) {
                // Verbindung abgebrochen: Eingabe endet unten.
            } finally {
                input.offer(new byte[0]);
            }
        }

        @Override
        public InputStream input() {
            return input;
        }

        @Override
        public OutputStream output() {
            return output;
        }

        @Override
        public void close() throws IOException {
            socket.close();
        }
    }

    /** Eingabestrom aus Chunks; ein leeres Chunk markiert das Ende. */
    private static final class ChunkInputStream extends InputStream {
        private final BlockingQueue<byte[]> chunks = new LinkedBlockingQueue<>();
        private byte[] current = new byte[0];
        private int pos;
        private boolean eof;

        void offer(byte[] chunk) {
            chunks.add(chunk);
        }

        @Override
        public int read() throws IOException {
            if (eof) {
                return -1;
            }
            while (pos >= current.length) {
                try {
                    current = chunks.take();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new InterruptedIOException("Lesen unterbrochen");
                }
                pos = 0;
                if (current.length == 0) {
                    eof = true;
                    return -1;
                }
            }
            return current[pos++] & 0xFF;
        }

        @Override
        public int read(byte[] b, int off, int len) throws IOException {
            if (len == 0) {
                return 0;
            }
            int first = read();
            if (first < 0) {
                return -1;
            }
            b[off] = (byte) first;
            int n = 1;
            while (n < len && pos < current.length) {
                b[off + n++] = current[pos++];
            }
            return n;
        }
    }

    /** Ausgabestrom, der Content-Length-Nachrichten einsammelt und je Nachricht als Textframe sendet. */
    private static final class FrameSink extends OutputStream {
        private final OutputStream socketOut;
        private final ByteArrayOutputStream pending = new ByteArrayOutputStream();

        FrameSink(OutputStream socketOut) {
            this.socketOut = socketOut;
        }

        @Override
        public synchronized void write(int b) throws IOException {
            pending.write(b);
            drain();
        }

        @Override
        public synchronized void write(byte[] b, int off, int len) throws IOException {
            pending.write(b, off, len);
            drain();
        }

        @Override
        public void flush() throws IOException {
            socketOut.flush();
        }

        private void drain() throws IOException {
            while (true) {
                byte[] data = pending.toByteArray();
                int split = indexOf(data, HEADER_END);
                if (split < 0) {
                    return;
                }
                int length = contentLength(new String(data, 0, split, StandardCharsets.US_ASCII));
                int bodyStart = split + HEADER_END.length;
                if (data.length - bodyStart < length) {
                    return;
                }
                byte[] body = Arrays.copyOfRange(data, bodyStart, bodyStart + length);
                pending.reset();
                pending.write(data, bodyStart + length, data.length - bodyStart - length);
                sendFrame(OP_TEXT, body);
            }
        }

        synchronized void sendFrame(int opcode, byte[] payload) throws IOException {
            socketOut.write(encodeFrame(opcode, payload));
            socketOut.flush();
        }

        private static int indexOf(byte[] data, byte[] pattern) {
            outer:
            for (int i = 0; i <= data.length - pattern.length; i++) {
                for (int j = 0; j < pattern.length; j++) {
                    if (data[i + j] != pattern[j]) {
                        continue outer;
                    }
                }
                return i;
            }
            return -1;
        }

        private static int contentLength(String header) throws IOException {
            for (String line : header.split("\r\n")) {
                int colon = line.indexOf(':');
                if (colon > 0 && line.substring(0, colon).strip().equalsIgnoreCase("Content-Length")) {
                    try {
                        return Integer.parseInt(line.substring(colon + 1).strip());
                    } catch (NumberFormatException e) {
                        throw new IOException("Ungültiger Content-Length: " + line, e);
                    }
                }
            }
            throw new IOException("Content-Length fehlt im LSP-Header");
        }
    }
}

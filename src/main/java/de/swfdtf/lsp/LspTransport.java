package de.swfdtf.lsp;

import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;

/**
 * Transport-SPI des Language-Servers ({@code #5222}): ein Paar aus Ein- und Ausgabestrom.
 *
 * <p>Referenz-Implementierungen in reinem Java: {@link #stdio()} (Standard-Ein-/Ausgabe des Prozesses),
 * {@link #socket(Socket)} / {@link #connect(String, int)} / {@link #accept(ServerSocket)} (TCP) und
 * {@link #of(InputStream, OutputStream)} (beliebige Streams, z. B. Pipes in Tests). Weitere Transporte (Named
 * Pipes, WebSocket) implementieren dieselbe Schnittstelle.</p>
 */
public interface LspTransport extends AutoCloseable {

    /**
     * Liefert den Eingabestrom (Client → Server).
     *
     * @return Eingabestrom
     */
    InputStream input();

    /**
     * Liefert den Ausgabestrom (Server → Client).
     *
     * @return Ausgabestrom
     */
    OutputStream output();

    /**
     * Schließt den Transport.
     *
     * @throws IOException bei Fehlern
     */
    @Override
    void close() throws IOException;

    /**
     * Transport über beliebige Streams.
     *
     * @param in  Eingabestrom
     * @param out Ausgabestrom
     * @return Transport
     */
    static LspTransport of(InputStream in, OutputStream out) {
        return new StreamTransport(in, out, null);
    }

    /**
     * Transport über {@link System#in}/{@link System#out}; {@link #close()} schließt die Prozess-Streams nicht.
     *
     * @return stdio-Transport
     */
    static LspTransport stdio() {
        OutputStream out = new FilterOutputStream(System.out) {
            @Override
            public void write(byte[] b, int off, int len) throws IOException {
                out.write(b, off, len);
            }

            @Override
            public void close() throws IOException {
                flush();
            }
        };
        return new StreamTransport(System.in, out, null);
    }

    /**
     * Transport über einen verbundenen Socket.
     *
     * @param socket Socket
     * @return Socket-Transport (schließt den Socket)
     * @throws IOException bei Socket-Fehlern
     */
    static LspTransport socket(Socket socket) throws IOException {
        return new StreamTransport(socket.getInputStream(), socket.getOutputStream(), socket);
    }

    /**
     * Verbindet sich als Server mit einem lauschenden Client (LSP {@code --socket}-Modus von Editoren).
     *
     * @param host Host
     * @param port Port
     * @return Socket-Transport
     * @throws IOException bei Verbindungsfehlern
     */
    static LspTransport connect(String host, int port) throws IOException {
        Socket s = new Socket();
        s.connect(new InetSocketAddress(host, port));
        return socket(s);
    }

    /**
     * Wartet auf genau einen Client.
     *
     * @param server lauschender Server-Socket
     * @return Socket-Transport
     * @throws IOException bei Fehlern
     */
    static LspTransport accept(ServerSocket server) throws IOException {
        return socket(server.accept());
    }

    /** Stream-basierte Referenz-Implementierung. */
    final class StreamTransport implements LspTransport {
        private final InputStream in;
        private final OutputStream out;
        private final Socket socket;

        StreamTransport(InputStream in, OutputStream out, Socket socket) {
            this.in = in;
            this.out = out;
            this.socket = socket;
        }

        @Override
        public InputStream input() {
            return in;
        }

        @Override
        public OutputStream output() {
            return out;
        }

        @Override
        public void close() throws IOException {
            try {
                out.flush();
            } finally {
                if (socket != null) {
                    socket.close();
                }
            }
        }
    }
}

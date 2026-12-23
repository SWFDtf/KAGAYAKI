package de.swfdtf.ui;

import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;
import de.swfdtf.core.PieceTable;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

/**
 * Live-Präsenz im Editor ({@code #1317}): farbige Cursor, Markierungen und geöffnete Labels verbundener Autoren
 * sowie ein Follow-Modus. Übertragung als JSON-Zeilen über TCP mit gemeinsamem Token.
 */
public final class CollaborationPresence extends UiNode implements AutoCloseable {

    /**
     * Präsenzmeldung.
     *
     * @param author    Name
     * @param color     Farbe {@code #rrggbb}
     * @param file      offene Datei
     * @param cursor    Cursor-Offset
     * @param selection Beginn der Markierung (gleich {@code cursor} = keine)
     * @param label     geöffnetes Label oder leer
     */
    public record Presence(String author, String color, String file, int cursor, int selection, String label) {
    }

    /** Vermittler zwischen den Teilnehmern. */
    public static final class Relay implements AutoCloseable {
        private final ServerSocket server;
        private final String token;
        private final List<Socket> sockets = new CopyOnWriteArrayList<>();
        private final List<PrintWriter> peers = new CopyOnWriteArrayList<>();

        /**
         * Öffnet den Vermittler.
         *
         * @param bind  Adresse, z. B. Loopback
         * @param port  Port, 0 = frei
         * @param token gemeinsames Geheimnis
         * @throws IOException falls der Port nicht geöffnet werden kann
         */
        public Relay(InetAddress bind, int port, String token) throws IOException {
            this.server = new ServerSocket(port, 16, bind);
            this.token = token;
            daemon(this::accept);
        }

        /**
         * Liefert den Port.
         *
         * @return Port
         */
        public int port() {
            return server.getLocalPort();
        }

        private void accept() {
            while (!server.isClosed()) {
                try {
                    Socket socket = server.accept();
                    socket.setTcpNoDelay(true);
                    sockets.add(socket);
                    daemon(() -> serve(socket));
                } catch (IOException closed) {
                    return;
                }
            }
        }

        private void serve(Socket socket) {
            PrintWriter out = null;
            try (socket; BufferedReader in = reader(socket)) {
                if (!token.equals(in.readLine())) {
                    return;
                }
                out = writer(socket);
                peers.add(out);
                out.println("ok");
                for (String line = in.readLine(); line != null; line = in.readLine()) {
                    for (PrintWriter peer : peers) {
                        if (peer != out) {
                            peer.println(line);
                        }
                    }
                }
            } catch (IOException gone) {
                // Teilnehmer hat die Verbindung getrennt.
            } finally {
                if (out != null) {
                    peers.remove(out);
                }
                sockets.remove(socket);
            }
        }

        @Override
        public void close() throws IOException {
            server.close();
            for (Socket socket : sockets) {
                socket.close();
            }
        }
    }

    private static final Gson GSON = new Gson();

    private final Socket socket;
    private final PrintWriter out;
    private final Queue<Presence> inbox = new ConcurrentLinkedQueue<>();
    private final Map<String, Presence> others = new LinkedHashMap<>();
    private final SplitEditorManager editors;
    private final Function<String, SplitEditorDocument> loader;
    private final Map<String, SplitEditorDocument> documents = new LinkedHashMap<>();
    private String following;

    /**
     * Verbindet mit einem Vermittler.
     *
     * @param host    Adresse
     * @param port    Port
     * @param token   gemeinsames Geheimnis
     * @param editors eigene Editorfläche
     * @param loader  öffnet ein Dokument zum Pfad
     * @throws IOException bei Verbindungsfehlern oder falschem Token
     */
    public CollaborationPresence(InetAddress host, int port, String token, SplitEditorManager editors,
                                 Function<String, SplitEditorDocument> loader) throws IOException {
        this.editors = editors;
        this.loader = loader;
        this.socket = new Socket(host, port);
        socket.setTcpNoDelay(true);
        socket.setSoTimeout(5_000);
        this.out = writer(socket);
        BufferedReader in = reader(socket);
        out.println(token);
        if (!"ok".equals(in.readLine())) {
            socket.close();
            throw new IOException("Vermittler hat die Anmeldung abgelehnt");
        }
        socket.setSoTimeout(0);
        daemon(() -> receive(in));
    }

    private static void daemon(Runnable task) {
        Thread thread = new Thread(task, "kagayaki-presence");
        thread.setDaemon(true);
        thread.start();
    }

    private static BufferedReader reader(Socket socket) throws IOException {
        return new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
    }

    private static PrintWriter writer(Socket socket) throws IOException {
        return new PrintWriter(socket.getOutputStream(), true, StandardCharsets.UTF_8);
    }

    private void receive(BufferedReader in) {
        try {
            for (String line = in.readLine(); line != null; line = in.readLine()) {
                Presence presence = GSON.fromJson(line, Presence.class);
                if (presence != null && presence.author != null && presence.color != null
                        && presence.color.matches("#[0-9a-fA-F]{6}") && presence.file != null) {
                    inbox.add(presence);
                }
            }
        } catch (IOException | JsonSyntaxException closed) {
            // Verbindung beendet oder Gegenstelle sendet Unsinn: keine weiteren Meldungen.
        }
    }

    /**
     * Sendet die eigene Präsenz.
     *
     * @param presence Meldung
     */
    public void publish(Presence presence) {
        out.println(GSON.toJson(presence));
    }

    /**
     * Folgt einem Autor oder beendet das Folgen.
     *
     * @param author Name, {@code null} = aus
     */
    public void follow(String author) {
        following = author;
        Presence known = author == null ? null : others.get(author);
        if (known != null) {
            jumpTo(known);
        }
    }

    /**
     * Liefert die bekannten Teilnehmer.
     *
     * @return Name zu letzter Meldung
     */
    public Map<String, Presence> others() {
        return Map.copyOf(others);
    }

    /** Wendet eingegangene Meldungen an; gehört in jeden Frame. */
    public void pump() {
        for (Presence p = inbox.poll(); p != null; p = inbox.poll()) {
            others.put(p.author, p);
            if (p.author.equals(following)) {
                jumpTo(p);
            }
        }
    }

    @Override
    public void update(double dt) {
        pump();
        super.update(dt);
    }

    private void jumpTo(Presence p) {
        SplitEditorManager.Tab tab = editors.open(documents.computeIfAbsent(p.file, loader), false);
        SplitEditorPane pane = tab.pane();
        pane.setCursor(p.cursor);
        PieceTable table = pane.document().table();
        double line = table.lineOfOffset(pane.cursor()) * (double) SplitEditorPane.LINE_HEIGHT;
        pane.scrollTo(0, line - pane.getBounds().height() / 2);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        SplitEditorManager.Tab tab = editors.activeTab(editors.activeGroup()).orElse(null);
        if (tab == null) {
            return;
        }
        SplitEditorPane pane = tab.pane();
        PieceTable table = pane.document().table();
        Rect2f b = pane.getBounds();
        for (Presence p : others.values()) {
            if (!p.file.equals(pane.document().path())) {
                continue;
            }
            int cursor = Math.clamp(p.cursor, 0, table.length());
            int line = table.lineOfOffset(cursor);
            float y = b.y() + line * SplitEditorPane.LINE_HEIGHT - (float) pane.scrollY();
            float x = b.x() + 44 + (cursor - table.lineStart(line)) * 8.0f - (float) pane.scrollX();
            int selected = Math.clamp(p.selection, 0, table.length());
            if (selected != cursor && table.lineOfOffset(selected) == line) {
                float from = b.x() + 44 + (selected - table.lineStart(line)) * 8.0f - (float) pane.scrollX();
                UiRenderSupport.drawRect(pipeline, Math.min(x, from), y, Math.abs(x - from),
                        SplitEditorPane.LINE_HEIGHT, p.color, 0.3f);
            }
            UiRenderSupport.drawRect(pipeline, x, y, 2, SplitEditorPane.LINE_HEIGHT, p.color, 1.0f);
            StudioWidgetPaint.text(pipeline, fontManager, textureManager,
                    p.label == null || p.label.isEmpty() ? p.author : p.author + " @ " + p.label,
                    x + 4, y - 12, 11.0f, p.color, false);
        }
    }

    @Override
    public void close() throws IOException {
        socket.close();
    }
}

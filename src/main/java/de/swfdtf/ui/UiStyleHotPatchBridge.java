package de.swfdtf.ui;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.HexFormat;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Lokale Socket-Brücke, die Tokens, Abstände und Flex-Eigenschaften in das laufende Vorschau-Spiel patcht
 * ({@code #1937}). Nur Loopback, mit Einmal-Schlüssel. Empfang im Hintergrund, Anwenden auf dem Render-Thread, ohne
 * Neubau der Szene.
 */
public final class UiStyleHotPatchBridge implements AutoCloseable {

    private static final int MAX_LINE = 4096;
    private static final int TIMEOUT_MILLIS = 200;

    /**
     * Ein Patch.
     *
     * @param nodeId   Knoten-ID, leer für Theme-Tokens
     * @param property Token ({@code --name}) oder Eigenschaft
     * @param value    Wert
     */
    public record Patch(String nodeId, String property, String value) {
    }

    private final ServerSocket server;
    private final String key;
    private final Queue<Patch> pending = new ConcurrentLinkedQueue<>();
    private final Runnable wake;
    private final Thread thread;
    private volatile boolean running = true;

    /**
     * Startet die Spielseite auf einem freien Port.
     *
     * @param wake wird bei jedem Empfang aufgerufen, z. B. {@code GLFW::glfwPostEmptyEvent}
     * @throws IOException wenn kein Socket geöffnet werden kann
     */
    public UiStyleHotPatchBridge(Runnable wake) throws IOException {
        this.wake = wake;
        this.server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress());
        this.server.setSoTimeout(TIMEOUT_MILLIS);
        byte[] random = new byte[16];
        new SecureRandom().nextBytes(random);
        this.key = HexFormat.of().formatHex(random);
        this.thread = new Thread(this::serve, "ui-hot-patch");
        thread.setDaemon(true);
        thread.start();
    }

    /**
     * Port.
     *
     * @return Loopback-Port
     */
    public int port() {
        return server.getLocalPort();
    }

    /**
     * Schlüssel, den das Studio vorlegen muss.
     *
     * @return Hex-Text
     */
    public String key() {
        return key;
    }

    private void serve() {
        while (running) {
            try (Socket socket = server.accept()) {
                socket.setSoTimeout(TIMEOUT_MILLIS);
                receive(socket.getInputStream());
            } catch (SocketTimeoutException ex) {
                continue;
            } catch (IOException ex) {
                // Verbindung abgebrochen: auf die nächste warten
                continue;
            }
        }
    }

    private void receive(InputStream in) throws IOException {
        StringBuilder line = new StringBuilder();
        byte[] chunk = new byte[1024];
        java.io.ByteArrayOutputStream bytes = new java.io.ByteArrayOutputStream();
        boolean authorised = false;
        while (running) {
            int n;
            try {
                n = in.read(chunk);
            } catch (SocketTimeoutException ex) {
                if (!authorised) {
                    return;
                }
                continue;
            }
            if (n < 0) {
                return;
            }
            for (int i = 0; i < n; i++) {
                if (chunk[i] != '\n') {
                    bytes.write(chunk[i]);
                    if (bytes.size() > MAX_LINE) {
                        return;
                    }
                    continue;
                }
                line.setLength(0);
                line.append(bytes.toString(StandardCharsets.UTF_8));
                bytes.reset();
                if (!authorised) {
                    if (!key.contentEquals(line)) {
                        return;
                    }
                    authorised = true;
                    continue;
                }
                String[] parts = line.toString().split("\t", 3);
                if (parts.length == 3) {
                    pending.add(new Patch(parts[0], parts[1], parts[2]));
                    wake.run();
                }
            }
        }
    }

    /**
     * Wendet alle empfangenen Patches an (Render-Thread) und layoutet neu.
     *
     * @param root   laufender Widget-Baum
     * @param themes Token-Sheet des Baums
     * @return Anzahl angewandter Patches
     */
    public int applyPending(UiNode root, UiThemeTokenSheet themes) {
        return applyPending(java.util.List.of(root), themes);
    }

    /**
     * Wie {@link #applyPending(UiNode, UiThemeTokenSheet)} für mehrere Bäume, etwa alle sichtbaren Screens.
     *
     * @param roots  Widget-Bäume
     * @param themes Token-Sheet
     * @return Anzahl angewandter Patches
     */
    public int applyPending(java.util.List<UiNode> roots, UiThemeTokenSheet themes) {
        int applied = 0;
        Patch patch;
        while ((patch = pending.poll()) != null) {
            for (UiNode root : roots) {
                if (apply(patch, root, themes)) {
                    applied++;
                    root.layout(root.getBounds());
                    break;
                }
            }
        }
        return applied;
    }

    private static boolean apply(Patch p, UiNode root, UiThemeTokenSheet themes) {
        if (p.property().startsWith("--")) {
            themes.setToken(p.property(), p.value());
            return true;
        }
        UiNode node = find(root, p.nodeId());
        if (node == null) {
            return false;
        }
        try {
            switch (p.property()) {
                case "padding" -> node.setPadding(Float.parseFloat(p.value()));
                case "width" -> node.setPreferredWidth(Float.parseFloat(p.value()));
                case "height" -> node.setPreferredHeight(Float.parseFloat(p.value()));
                case "alpha" -> node.setAlpha(Float.parseFloat(p.value()));
                case "corner_radius" -> node.setCornerRadius(Float.parseFloat(p.value()));
                case "background" -> node.setBackgroundColorHex(p.value());
                case "spacing" -> {
                    if (node instanceof VBox box) {
                        box.setSpacing(Float.parseFloat(p.value()));
                    } else if (node instanceof HBox box) {
                        box.setSpacing(Float.parseFloat(p.value()));
                    } else {
                        return false;
                    }
                }
                case "gap" -> {
                    if (!(node instanceof FlexBox flex)) {
                        return false;
                    }
                    float gap = Float.parseFloat(p.value());
                    flex.getStyle().gap(gap, gap);
                }
                case "flex_grow" -> {
                    FlexBox parent = parentFlex(root, node);
                    if (parent == null) {
                        return false;
                    }
                    parent.itemStyle(node).grow(Float.parseFloat(p.value()));
                }
                default -> {
                    return false;
                }
            }
            return true;
        } catch (IllegalArgumentException ex) {
            return false;
        }
    }

    private static UiNode find(UiNode node, String id) {
        if (id.equals(node.getId())) {
            return node;
        }
        for (UiNode child : node.getChildren()) {
            UiNode hit = find(child, id);
            if (hit != null) {
                return hit;
            }
        }
        return null;
    }

    private static FlexBox parentFlex(UiNode node, UiNode wanted) {
        for (UiNode child : node.getChildren()) {
            if (child == wanted) {
                return node instanceof FlexBox flex ? flex : null;
            }
            FlexBox hit = parentFlex(child, wanted);
            if (hit != null) {
                return hit;
            }
        }
        return null;
    }

    @Override
    public void close() throws IOException {
        running = false;
        server.close();
        try {
            thread.join(2000L);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }

    /** Studio-Seite: hält eine Verbindung offen. */
    public static final class Client implements AutoCloseable {

        private final Socket socket;
        private final OutputStream out;

        /**
         * Verbindet mit dem Spiel.
         *
         * @param port Port
         * @param key  Schlüssel
         * @throws IOException bei Verbindungsfehlern
         */
        public Client(int port, String key) throws IOException {
            this.socket = new Socket(InetAddress.getLoopbackAddress(), port);
            socket.setTcpNoDelay(true);
            this.out = socket.getOutputStream();
            write(key);
        }

        private void write(String line) throws IOException {
            out.write((line + "\n").getBytes(StandardCharsets.UTF_8));
            out.flush();
        }

        /**
         * Sendet eine Änderung.
         *
         * @param nodeId   Knoten-ID oder leer
         * @param property Eigenschaft oder Token
         * @param value    Wert (ohne Zeilenumbruch und Tab)
         * @throws IOException bei Verbindungsfehlern
         */
        public void send(String nodeId, String property, String value) throws IOException {
            write(nodeId + "\t" + property + "\t" + value.replace('\n', ' ').replace('\t', ' '));
        }

        @Override
        public void close() throws IOException {
            socket.close();
        }
    }
}

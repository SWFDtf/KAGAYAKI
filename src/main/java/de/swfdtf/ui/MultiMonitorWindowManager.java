package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Multi-Monitor-Fenstermanager für abgedockte Studio-Panels ({@code #1223}).
 *
 * <p>Das Studio-Hauptfenster besitzt den Primärkontext, in dem geteilte Ressourcen (Texturen, Vertex-Puffer,
 * Font-Atlanten) einmalig angelegt werden. Abgedockte Panels erhalten über {@link NativeWindowBackend} eigene
 * native Fenster, deren Kontexte in derselben Share-Group liegen; kontextgebundene VAOs werden je Fenster
 * beim ersten Frame aus den geteilten Puffern neu aufgebaut (isolierte VAOs). Der Viewport folgt stets der
 * Framebuffer-Größe des Monitors, auf dem das Fenster liegt (DPI-Faktor). Beim Abdocken wird das Panel aus dem
 * {@link DockLayoutEngine}-Baum entfernt und beim Zurückdocken wieder als Reiter in seinen ursprünglichen
 * Tab-Container (bzw. den ersten verfügbaren) eingefügt.</p>
 */
public final class MultiMonitorWindowManager {

    /** Art einer geteilten Ressource. */
    public enum SharedKind {
        /** Textur (z. B. Panel-Inhalt, Icon-Atlas). */
        TEXTURE,
        /** Vertex-Puffer. */
        VERTEX_BUFFER,
        /** Font-Atlas-Textur. */
        FONT_ATLAS
    }

    /**
     * Ergebnis eines gerenderten Panel-Frames.
     *
     * @param panelId           Panel
     * @param frameIndex        1-basierte Frame-Nummer des Fensters
     * @param framebufferWidth  Framebuffer-Breite in Pixeln
     * @param framebufferHeight Framebuffer-Höhe in Pixeln
     * @param glError           erster in diesem Frame aufgetretener GL-Fehler oder
     *                          {@link NativeWindowBackend#GL_NO_ERROR}
     * @param vaosCreated       in diesem Frame neu angelegte kontextlokale VAOs
     */
    public record FrameReport(String panelId, long frameIndex, int framebufferWidth, int framebufferHeight,
                              int glError, int vaosCreated) {
    }

    /**
     * Zustand eines abgedockten Panel-Fensters.
     *
     * @param panelId      Panel
     * @param window       natives Handle
     * @param monitorIndex Zielmonitor
     * @param x            linke Kante
     * @param y            obere Kante
     * @param width        Breite in Bildschirmkoordinaten
     * @param height       Höhe in Bildschirmkoordinaten
     */
    public record PanelWindow(String panelId, long window, int monitorIndex, int x, int y, int width, int height) {
    }

    /** Zeichenbefehl eines Panels: welche geteilten Ressourcen mit wie vielen Vertices gezeichnet werden. */
    public interface PanelPainter {

        /**
         * Zeichnet den Panelinhalt.
         *
         * @param frame Frame-Kontext
         */
        void paint(PanelFrame frame);
    }

    /** Zugriff eines {@link PanelPainter} auf den aktuellen Fensterkontext. */
    public interface PanelFrame {

        /**
         * Zeichnet einen geteilten Vertex-Puffer über das kontextlokale VAO mit einer geteilten Textur.
         *
         * @param vertexBufferKey Schlüssel eines {@link SharedKind#VERTEX_BUFFER}
         * @param textureKey      Schlüssel einer {@link SharedKind#TEXTURE} oder {@link SharedKind#FONT_ATLAS}
         * @param vertexCount     Vertexanzahl
         */
        void draw(String vertexBufferKey, String textureKey, int vertexCount);

        /**
         * Liefert die Framebuffer-Breite.
         *
         * @return Breite in Pixeln
         */
        int framebufferWidth();

        /**
         * Liefert die Framebuffer-Höhe.
         *
         * @return Höhe in Pixeln
         */
        int framebufferHeight();
    }

    private record Shared(SharedKind kind, int name) {
    }

    private static final class WindowState {
        private PanelWindow info;
        private final Map<String, Integer> vaos = new HashMap<>();
        private long frames;
        private String originWell;

        WindowState(PanelWindow info) {
            this.info = info;
        }
    }

    private static final int TITLE_BAR = 32;

    private final NativeWindowBackend backend;
    private final long primaryWindow;
    private final boolean ownsPrimary;
    private final Map<String, Shared> shared = new LinkedHashMap<>();
    private final Map<String, WindowState> panels = new LinkedHashMap<>();

    /**
     * Erzeugt den Manager und das Studio-Hauptfenster (Primärkontext) auf Monitor 0.
     *
     * @param backend Fenster-Backend
     * @param title   Titel des Hauptfensters
     * @param width   Breite
     * @param height  Höhe
     */
    public MultiMonitorWindowManager(NativeWindowBackend backend, String title, int width, int height) {
        this.backend = Objects.requireNonNull(backend, "backend");
        this.ownsPrimary = true;
        NativeWindowBackend.MonitorDescriptor m = monitor(0);
        this.primaryWindow = backend.createWindow(title, m.x() + 32, m.y() + 32, width, height, 0L);
        backend.setMonitorListener(this::reattachOrphanedWindows);
    }

    /**
     * Verwaltet Panel-Fenster zu einem schon vorhandenen Hauptfenster; es wird von {@link #dispose()} nicht
     * geschlossen ({@code #1920}).
     *
     * @param backend       Fenster-Backend
     * @param primaryWindow Handle des Hauptfensters
     */
    public MultiMonitorWindowManager(NativeWindowBackend backend, long primaryWindow) {
        this.backend = Objects.requireNonNull(backend, "backend");
        this.primaryWindow = primaryWindow;
        this.ownsPrimary = false;
    }

    /**
     * Macht eine im Hauptkontext angelegte Textur für die Panel-Fenster unter {@code key} zeichenbar.
     *
     * @param key  Schlüssel
     * @param name GL-Name
     */
    public void shareTexture(String key, int name) {
        shared.put(key, new Shared(SharedKind.TEXTURE, name));
    }

    /**
     * Holt abgedockte Fenster zurück, die nicht mehr vollständig in einem Arbeitsbereich liegen ({@code #1252}):
     * sie werden auf den primären Monitor geschoben und bei Bedarf verkleinert, mit Platz für die Titelleiste.
     * Wird bei Monitoränderungen automatisch aufgerufen.
     *
     * @return verschobene Panels
     */
    public List<String> reattachOrphanedWindows() {
        List<NativeWindowBackend.MonitorDescriptor> monitors = backend.monitors();
        NativeWindowBackend.MonitorDescriptor primary = monitor(0);
        List<String> moved = new ArrayList<>();
        for (WindowState st : panels.values()) {
            PanelWindow w = st.info;
            NativeWindowBackend.MonitorDescriptor home = monitors.stream()
                    .filter(m -> w.x() >= m.x() && w.y() >= m.y() && w.x() + w.width() <= m.x() + m.width()
                            && w.y() + w.height() <= m.y() + m.height())
                    .findFirst().orElse(null);
            if (home != null) {
                st.info = new PanelWindow(w.panelId(), w.window(), home.index(), w.x(), w.y(), w.width(), w.height());
                continue;
            }
            int width = Math.min(w.width(), primary.width());
            int height = Math.min(w.height(), primary.height() - TITLE_BAR);
            int cascade = moved.size() * TITLE_BAR;
            int x = primary.x() + Math.min((primary.width() - width) / 2 + cascade, primary.width() - width);
            int y = primary.y() + Math.max(TITLE_BAR,
                    Math.min((primary.height() - height) / 2 + cascade, primary.height() - height));
            backend.setWindowSize(w.window(), width, height);
            backend.setWindowPosition(w.window(), x, y);
            st.info = new PanelWindow(w.panelId(), w.window(), primary.index(), x, y, width, height);
            moved.add(w.panelId());
        }
        return moved;
    }

    /**
     * Liefert das Handle des Hauptfensters.
     *
     * @return Handle
     */
    public long primaryWindow() {
        return primaryWindow;
    }

    /**
     * Legt eine Textur bzw. einen Font-Atlas im Primärkontext (Share-Group) an.
     *
     * @param key    Schlüssel
     * @param kind   {@link SharedKind#TEXTURE} oder {@link SharedKind#FONT_ATLAS}
     * @param width  Breite
     * @param height Höhe
     * @return GL-Name
     */
    public int registerSharedTexture(String key, SharedKind kind, int width, int height) {
        if (kind == SharedKind.VERTEX_BUFFER) {
            throw new IllegalArgumentException("Für Vertex-Puffer registerSharedBuffer verwenden");
        }
        backend.makeContextCurrent(primaryWindow);
        int name = backend.createTexture(width, height);
        requireNoError("Textur " + key);
        shared.put(key, new Shared(kind, name));
        return name;
    }

    /**
     * Legt einen Vertex-Puffer im Primärkontext (Share-Group) an.
     *
     * @param key  Schlüssel
     * @param data Vertexdaten (vec2)
     * @return GL-Name
     */
    public int registerSharedBuffer(String key, float[] data) {
        backend.makeContextCurrent(primaryWindow);
        int name = backend.createBuffer(data);
        requireNoError("Puffer " + key);
        shared.put(key, new Shared(SharedKind.VERTEX_BUFFER, name));
        return name;
    }

    /**
     * Löst ein Panel aus dem Docking-Baum und öffnet es zentriert auf dem Zielmonitor in einem eigenen Fenster.
     *
     * @param dock         Docking-Baum ({@code null} = ohne Baum)
     * @param panelId      Panel
     * @param monitorIndex Zielmonitor (wird geklemmt)
     * @param width        Breite in Bildschirmkoordinaten
     * @param height       Höhe in Bildschirmkoordinaten
     * @return Fensterzustand
     */
    public PanelWindow undock(DockLayoutEngine dock, String panelId, int monitorIndex, int width, int height) {
        if (panels.containsKey(panelId)) {
            throw new IllegalStateException("Panel bereits abgedockt: " + panelId);
        }
        String origin = null;
        if (dock != null) {
            origin = dock.wellOf(panelId).map(DockNode::id).orElse(null);
            dock.removePanel(panelId);
        }
        NativeWindowBackend.MonitorDescriptor m = monitor(monitorIndex);
        int w = Math.min(width, m.width());
        int h = Math.min(height, m.height());
        int x = m.x() + (m.width() - w) / 2;
        int y = m.y() + (m.height() - h) / 2;
        long window = backend.createWindow("KAGAYAKI Studio - " + panelId, x, y, w, h, primaryWindow);
        WindowState st = new WindowState(new PanelWindow(panelId, window, m.index(), x, y, w, h));
        st.originWell = origin;
        panels.put(panelId, st);
        return st.info;
    }

    /**
     * Verschiebt ein abgedocktes Fenster auf einen anderen Monitor (Framebuffer folgt dem DPI-Faktor).
     *
     * @param panelId      Panel
     * @param monitorIndex Zielmonitor
     * @return neuer Fensterzustand
     */
    public PanelWindow moveToMonitor(String panelId, int monitorIndex) {
        WindowState st = require(panelId);
        NativeWindowBackend.MonitorDescriptor m = monitor(monitorIndex);
        int x = m.x() + Math.max(0, (m.width() - st.info.width()) / 2);
        int y = m.y() + Math.max(0, (m.height() - st.info.height()) / 2);
        backend.setWindowPosition(st.info.window(), x, y);
        st.info = new PanelWindow(panelId, st.info.window(), m.index(), x, y, st.info.width(), st.info.height());
        return st.info;
    }

    /**
     * Rendert einen Frame eines abgedockten Panels in dessen Kontext: Kontext aktivieren, Viewport auf die
     * aktuelle Framebuffer-Größe setzen, fehlende VAOs aus geteilten Puffern anlegen, zeichnen, präsentieren.
     *
     * @param panelId Panel
     * @param painter Zeichenlogik
     * @return Frame-Bericht inkl. erstem GL-Fehler
     */
    public FrameReport renderFrame(String panelId, PanelPainter painter) {
        WindowState st = require(panelId);
        long window = st.info.window();
        backend.makeContextCurrent(window);
        drainErrors();
        int[] fb = backend.framebufferSize(window);
        backend.viewport(0, 0, fb[0], fb[1]);
        int[] created = {0};
        painter.paint(new PanelFrame() {
            @Override
            public void draw(String vertexBufferKey, String textureKey, int vertexCount) {
                Shared buffer = shared.get(vertexBufferKey);
                Shared texture = shared.get(textureKey);
                if (buffer == null || buffer.kind() != SharedKind.VERTEX_BUFFER) {
                    throw new IllegalArgumentException("Unbekannter Vertex-Puffer " + vertexBufferKey);
                }
                if (texture == null || texture.kind() == SharedKind.VERTEX_BUFFER) {
                    throw new IllegalArgumentException("Unbekannte Textur " + textureKey);
                }
                Integer vao = st.vaos.get(vertexBufferKey);
                if (vao == null) {
                    vao = backend.createVertexArray(buffer.name());
                    st.vaos.put(vertexBufferKey, vao);
                    created[0]++;
                }
                backend.drawTextured(vao, texture.name(), vertexCount);
            }

            @Override
            public int framebufferWidth() {
                return fb[0];
            }

            @Override
            public int framebufferHeight() {
                return fb[1];
            }
        });
        int error = drainErrors();
        backend.swapBuffers(window);
        st.frames++;
        return new FrameReport(panelId, st.frames, fb[0], fb[1], error, created[0]);
    }

    /**
     * Schließt das Fenster eines Panels (kontextlokale VAOs verfallen) und dockt es wieder als Reiter an.
     *
     * @param dock    Docking-Baum ({@code null} = ohne Baum)
     * @param panelId Panel
     * @return ID des Tab-Containers, in den zurückgedockt wurde, oder leer ohne Baum
     */
    public Optional<String> redock(DockLayoutEngine dock, String panelId) {
        WindowState st = panels.remove(panelId);
        if (st == null) {
            throw new IllegalStateException("Panel nicht abgedockt: " + panelId);
        }
        backend.destroyWindow(st.info.window());
        if (dock == null) {
            return Optional.empty();
        }
        String target = st.originWell != null && dock.find(st.originWell).filter(TabWellNode.class::isInstance)
                .isPresent() ? st.originWell : firstWell(dock.root());
        return Optional.of(dock.dock(panelId, target, DockLayoutEngine.DockSide.CENTER));
    }

    /**
     * Liefert die abgedockten Fenster.
     *
     * @return Fensterzustände
     */
    public List<PanelWindow> undockedWindows() {
        List<PanelWindow> out = new ArrayList<>();
        panels.values().forEach(s -> out.add(s.info));
        return Collections.unmodifiableList(out);
    }

    /**
     * Schließt alle abgedockten Fenster und das Hauptfenster.
     */
    public void dispose() {
        for (WindowState st : panels.values()) {
            backend.destroyWindow(st.info.window());
        }
        panels.clear();
        if (ownsPrimary) {
            backend.destroyWindow(primaryWindow);
        }
    }

    private static String firstWell(DockNode node) {
        DockNode n = node;
        while (n instanceof SplitNode s) {
            n = s.first();
        }
        return n.id();
    }

    private int drainErrors() {
        int first = NativeWindowBackend.GL_NO_ERROR;
        for (int i = 0; i < 32; i++) {
            int e = backend.getError();
            if (e == NativeWindowBackend.GL_NO_ERROR) {
                break;
            }
            if (first == NativeWindowBackend.GL_NO_ERROR) {
                first = e;
            }
        }
        return first;
    }

    private void requireNoError(String what) {
        int e = drainErrors();
        if (e != NativeWindowBackend.GL_NO_ERROR) {
            throw new IllegalStateException(what + ": GL-Fehler 0x" + Integer.toHexString(e));
        }
    }

    private NativeWindowBackend.MonitorDescriptor monitor(int index) {
        List<NativeWindowBackend.MonitorDescriptor> ms = backend.monitors();
        if (ms.isEmpty()) {
            return new NativeWindowBackend.MonitorDescriptor(0, "headless", 0, 0, 1920, 1080, 1f, 1f);
        }
        return ms.get(Math.clamp(index, 0, ms.size() - 1));
    }

    private WindowState require(String panelId) {
        WindowState st = panels.get(panelId);
        if (st == null) {
            throw new IllegalStateException("Panel nicht abgedockt: " + panelId);
        }
        return st;
    }
}

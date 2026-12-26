package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Ausdocken von Studio-Panels in eigene GLFW-Fenster auf einem zweiten Monitor ({@code #1920}), aufbauend auf
 * {@link MultiMonitorWindowManager} (geteilter GPU-Kontext). Ein mit {@link #register} angemeldetes Widget verlässt
 * beim Herausziehen seinen Container; schließt der Nutzer das Fenster, wandert es beim nächsten {@link #poll()} an
 * denselben Platz zurück.
 */
public final class DetachedWindowManager {

    private static final String QUAD = "detached.quad";
    private static final float[] QUAD_VERTICES = {-1, -1, 1, -1, 1, 1, -1, -1, 1, 1, -1, 1};

    private static final class Panel {
        private final UiNode node;
        private UiNode home;
        private int index;
        private RenderPipeline2D pipeline;
        private int width;
        private int height;
        private boolean down;

        Panel(UiNode node) {
            this.node = node;
        }
    }

    private final NativeWindowBackend backend;
    private final MultiMonitorWindowManager windows;
    private final DockLayoutEngine dock;
    private final Map<String, Panel> panels = new LinkedHashMap<>();
    private final Map<String, Integer> textures = new HashMap<>();
    private String dragging;
    private boolean wasDown;

    /**
     * Erzeugt den Manager.
     *
     * @param backend Fenster-Backend
     * @param windows Fensterverwaltung (dasselbe Backend)
     * @param dock    Docking-Baum des Haupt-Containers
     */
    public DetachedWindowManager(NativeWindowBackend backend, MultiMonitorWindowManager windows,
                                 DockLayoutEngine dock) {
        this.backend = backend;
        this.windows = windows;
        this.dock = dock;
    }

    /**
     * Meldet das Widget eines Panels an; ohne Anmeldung wird nur der Docking-Baum geändert.
     *
     * @param panelId Panel-ID im Docking-Baum
     * @param node    Widget mit Elternknoten
     */
    public void register(String panelId, UiNode node) {
        panels.put(panelId, new Panel(node));
    }

    /**
     * Zieht ein Panel heraus: Liegt der Loslasspunkt außerhalb des Hauptfensters, entsteht dort ein eigenes Fenster.
     *
     * @param panelId Panel
     * @param x       Bildschirm-X beim Loslassen
     * @param y       Bildschirm-Y
     * @param mainX   Hauptfenster X
     * @param mainY   Hauptfenster Y
     * @param mainW   Hauptfenster Breite
     * @param mainH   Hauptfenster Höhe
     * @return {@code true}, wenn abgedockt wurde
     */
    public boolean dragOut(String panelId, int x, int y, int mainX, int mainY, int mainW, int mainH) {
        if (x >= mainX && x < mainX + mainW && y >= mainY && y < mainY + mainH) {
            return false;
        }
        int monitor = backend.monitors().stream()
                .filter(m -> x >= m.x() && x < m.x() + m.width() && y >= m.y() && y < m.y() + m.height())
                .mapToInt(NativeWindowBackend.MonitorDescriptor::index).findFirst().orElse(0);
        windows.undock(dock, panelId, monitor, 640, 720);
        Panel panel = panels.get(panelId);
        if (panel != null && panel.node.getParent() != null) {
            panel.home = panel.node.getParent();
            panel.index = panel.home.getChildren().indexOf(panel.node);
            panel.home.removeChild(panel.node);
        }
        return true;
    }

    /**
     * Verfolgt Ziehen an der Titelleiste eines angemeldeten {@link WindowBox}-Panels im Hauptfenster.
     *
     * @param lx      Canvas-X im Hauptfenster
     * @param ly      Canvas-Y
     * @param down    linke Maustaste gedrückt
     * @param screenX Bildschirm-X des Zeigers
     * @param screenY Bildschirm-Y
     * @param main    Hauptfenster als {@code {x, y, breite, höhe}}
     * @return abgedocktes Panel oder {@code null}
     */
    public String trackDrag(float lx, float ly, boolean down, int screenX, int screenY, int[] main) {
        String detached = null;
        if (down && !wasDown) {
            for (Map.Entry<String, Panel> e : panels.entrySet()) {
                if (e.getValue().node instanceof WindowBox box && box.getParent() != null) {
                    Rect2f b = box.getBounds();
                    if (new Rect2f(b.x(), b.y(), b.width(), box.getHeaderHeight()).contains(lx, ly)) {
                        dragging = e.getKey();
                    }
                }
            }
        } else if (!down && dragging != null) {
            if (dragOut(dragging, screenX, screenY, main[0], main[1], main[2], main[3])) {
                detached = dragging;
            }
            dragging = null;
        }
        wasDown = down;
        return detached;
    }

    /**
     * Dockt alle Panels zurück, deren Fenster geschlossen werden sollen.
     *
     * @return zurückgedockte Panel-IDs
     */
    public List<String> poll() {
        List<String> closed = new ArrayList<>();
        for (MultiMonitorWindowManager.PanelWindow w : windows.undockedWindows()) {
            if (backend.closeRequested(w.window())) {
                redock(w.panelId());
                closed.add(w.panelId());
            }
        }
        return closed;
    }

    private void redock(String panelId) {
        windows.redock(dock, panelId);
        Panel panel = panels.get(panelId);
        if (panel == null) {
            return;
        }
        if (panel.pipeline != null) {
            panel.pipeline.dispose();
            panel.pipeline = null;
        }
        if (panel.home != null) {
            panel.home.insertChild(panel.index, panel.node);
            panel.home = null;
        }
    }

    /** Dockt alles zurück und schließt die Fenster. */
    public void redockAll() {
        for (MultiMonitorWindowManager.PanelWindow w : windows.undockedWindows()) {
            redock(w.panelId());
        }
    }

    /**
     * Stellt Maus, Rad und Tasten der Panel-Fenster an die Widgets zu und schreibt sie fort.
     *
     * @param dt Sekunden
     */
    public void update(double dt) {
        for (MultiMonitorWindowManager.PanelWindow w : windows.undockedWindows()) {
            Panel panel = panels.get(w.panelId());
            if (panel == null) {
                continue;
            }
            NativeWindowBackend.Input in = backend.input(w.window());
            float x = (float) in.x();
            float y = (float) in.y();
            panel.node.dispatchMouseMove(x, y);
            if (in.down() != panel.down) {
                panel.down = in.down();
                if (panel.down) {
                    panel.node.dispatchMouseDown(x, y, 0);
                } else {
                    panel.node.dispatchMouseUp(x, y, 0);
                }
            }
            if (in.scroll() != 0.0) {
                panel.node.dispatchMouseScroll(x, y, in.scroll());
            }
            in.keys().forEach(key -> panel.node.dispatchKeyPressed(key, 0));
            in.typed().chars().forEach(ch -> panel.node.dispatchCharTyped((char) ch));
            panel.node.update(dt);
        }
    }

    /**
     * Zeichnet jedes Panel in sein Fenster. Danach ist wieder der Kontext des Hauptfensters aktuell.
     *
     * @param fonts    Schriften des Hauptkontexts
     * @param images   Texturen des Hauptkontexts
     * @param seconds  Laufzeit
     */
    public void render(FontManager fonts, TextureManager images, double seconds) {
        boolean switched = false;
        for (MultiMonitorWindowManager.PanelWindow w : windows.undockedWindows()) {
            Panel panel = panels.get(w.panelId());
            if (panel == null) {
                continue;
            }
            backend.makeContextCurrent(windows.primaryWindow());
            int[] size = backend.framebufferSize(w.window());
            if (size[0] <= 0 || size[1] <= 0) {
                continue;
            }
            if (panel.pipeline == null || panel.width != size[0] || panel.height != size[1]) {
                if (panel.pipeline != null) {
                    panel.pipeline.dispose();
                }
                panel.pipeline = new RenderPipeline2D();
                panel.pipeline.init(size[0], size[1]);
                panel.width = size[0];
                panel.height = size[1];
            }
            panel.node.layout(new Rect2f(0.0f, 0.0f, size[0], size[1]));
            panel.pipeline.beginFrame(size[0], size[1]);
            panel.node.render(panel.pipeline, fonts, images, seconds);
            panel.pipeline.endFrame();
            textures.computeIfAbsent(QUAD, key -> windows.registerSharedBuffer(QUAD, QUAD_VERTICES));
            String key = "detached." + w.panelId();
            windows.shareTexture(key, panel.pipeline.getOffscreenFramebuffer().getTextureId());
            windows.renderFrame(w.panelId(), frame -> frame.draw(QUAD, key, 6));
            switched = true;
        }
        if (switched) {
            backend.makeContextCurrent(windows.primaryWindow());
        }
    }
}

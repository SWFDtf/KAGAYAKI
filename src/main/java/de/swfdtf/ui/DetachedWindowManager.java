package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.List;

/**
 * Ausdocken von Studio-Panels in eigene GLFW-Fenster auf einem zweiten Monitor ({@code #1920}), aufbauend auf
 * {@link MultiMonitorWindowManager} (geteilter GPU-Kontext). Schließt der Nutzer ein solches Fenster, wandert das
 * Panel beim nächsten {@link #poll()} an seinen Ursprungsplatz zurück.
 */
public final class DetachedWindowManager {

    private final NativeWindowBackend backend;
    private final MultiMonitorWindowManager windows;
    private final DockLayoutEngine dock;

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
        windows.undock(dock, panelId, monitor, 640, 480);
        return true;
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
                windows.redock(dock, w.panelId());
                closed.add(w.panelId());
            }
        }
        return closed;
    }
}

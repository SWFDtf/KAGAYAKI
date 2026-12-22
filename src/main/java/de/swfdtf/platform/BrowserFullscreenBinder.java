package de.swfdtf.platform;

import java.util.Objects;

/**
 * Bindet Vollbild und Pointer-Lock des Browsers an {@link DisplayModeController} ({@code #5463}).
 *
 * <p>Der Browser verlangt für Vollbild und Pointer-Lock eine Nutzergeste; ohne sie wird die Anforderung abgelehnt.
 * Verlässt der Nutzer das Vollbild (z. B. mit ESC), kehrt der Controller in den Fenstermodus zurück, und die zuletzt
 * gemerkte Fenstergeometrie wird wiederhergestellt. Die Browser-Ereignisse selbst (Fullscreen-API, Pointer-Lock-API)
 * kommen über die Callback-Methoden herein; ein echter Browser ist für die Abnahme nötig und hier nicht verfügbar.
 * Nicht thread-sicher: nur vom Haupt-Thread aufrufen.</p>
 */
public final class BrowserFullscreenBinder {

    private final DisplayModeController controller;
    private final int monitor;
    private boolean pointerLocked;

    /**
     * Erzeugt die Bindung.
     *
     * @param controller Anzeigesteuerung des Spielfensters
     * @param monitor    Monitor-Index für das Vollbild
     */
    public BrowserFullscreenBinder(DisplayModeController controller, int monitor) {
        this.controller = Objects.requireNonNull(controller, "controller");
        this.monitor = monitor;
    }

    /**
     * Fordert Vollbild an.
     *
     * @param userGesture {@code true}, wenn die Anforderung aus einer Nutzergeste (Klick, Taste) stammt
     * @return {@code true}, wenn der Wechsel in randloses Vollbild ausgelöst wurde
     */
    public boolean requestFullscreen(boolean userGesture) {
        if (!userGesture) {
            return false;
        }
        controller.setBorderless(monitor);
        return true;
    }

    /**
     * Fordert Pointer-Lock an.
     *
     * @param userGesture {@code true}, wenn die Anforderung aus einer Nutzergeste stammt
     * @return {@code true}, wenn die Anforderung angenommen wurde
     */
    public boolean requestPointerLock(boolean userGesture) {
        if (!userGesture) {
            return false;
        }
        pointerLocked = true;
        return true;
    }

    /**
     * Callback des Browsers, wenn sich der Vollbildzustand ändert.
     *
     * @param fullscreen {@code true}, solange der Browser im Vollbild ist
     */
    public void onFullscreenChanged(boolean fullscreen) {
        if (!fullscreen && controller.mode() != DisplayModeController.Mode.WINDOWED) {
            controller.setWindowed();
        }
    }

    /**
     * Callback des Browsers, wenn sich der Pointer-Lock-Zustand ändert.
     *
     * @param locked {@code true}, solange der Zeiger gesperrt ist
     */
    public void onPointerLockChanged(boolean locked) {
        pointerLocked = locked;
    }

    /**
     * Ob der Zeiger gesperrt ist.
     *
     * @return {@code true} bei aktivem Pointer-Lock
     */
    public boolean pointerLocked() {
        return pointerLocked;
    }
}

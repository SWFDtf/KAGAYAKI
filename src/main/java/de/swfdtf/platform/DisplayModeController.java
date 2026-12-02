package de.swfdtf.platform;

import java.util.List;
import java.util.Objects;

/**
 * Vereinheitlicht exklusives Vollbild, randloses Vollbild und Fenstermodus inklusive Monitorwahl und
 * Auflösungswechsel ({@code #5451}).
 *
 * <p>Die Betriebssystem-Unterschiede stecken im {@link DisplayBackend}; der Controller validiert Monitor und
 * Videomodus, merkt sich die Fenstergeometrie für die Rückkehr in den Fenstermodus und stellt nach jedem Wechsel
 * sicher, dass der GL-Kontext unverändert lebt ({@link #contextHandle()} gleich geblieben), sonst
 * {@link IllegalStateException}. Unterstützt das System keine Auflösungsänderung (z. B. Wayland), wird exklusives
 * Vollbild zu randlosem Vollbild abgestuft ({@link #exclusiveSupported()}). Nicht thread-sicher: nur vom
 * Fenster-Thread aufrufen.</p>
 */
public final class DisplayModeController {

    /** Aktiver Anzeigemodus. */
    public enum Mode {
        /** Fenster mit Rahmen. */
        WINDOWED,
        /** Rahmenloses Fenster in Monitorgröße. */
        BORDERLESS,
        /** Exklusives Vollbild mit eigenem Videomodus. */
        EXCLUSIVE
    }

    private final DisplayBackend backend;
    private final boolean exclusiveSupported;
    private final long contextHandle;
    private Mode mode = Mode.WINDOWED;
    private int[] windowedBounds;
    private int monitorIndex;

    /**
     * Erzeugt den Controller für ein bestehendes Fenster im Fenstermodus.
     *
     * @param backend            Fensteroperationen
     * @param exclusiveSupported {@code true}, wenn das OS Auflösungswechsel erlaubt
     */
    public DisplayModeController(DisplayBackend backend, boolean exclusiveSupported) {
        this.backend = Objects.requireNonNull(backend, "backend");
        this.exclusiveSupported = exclusiveSupported;
        this.contextHandle = backend.contextHandle();
        this.windowedBounds = backend.windowBounds();
    }

    /**
     * Aktueller Modus.
     *
     * @return Modus
     */
    public Mode mode() {
        return mode;
    }

    /**
     * Index des Monitors im Vollbildmodus.
     *
     * @return Monitor-Index
     */
    public int monitorIndex() {
        return monitorIndex;
    }

    /**
     * Ob echtes exklusives Vollbild möglich ist.
     *
     * @return {@code false}, wenn {@link #setExclusive} zu randlosem Vollbild abgestuft wird
     */
    public boolean exclusiveSupported() {
        return exclusiveSupported;
    }

    /**
     * Kennung des GL-Kontexts, die über alle Wechsel gleich bleiben muss.
     *
     * @return Kontextkennung
     */
    public long contextHandle() {
        return contextHandle;
    }

    /**
     * Wechselt in den Fenstermodus; die zuletzt gemerkte Geometrie wird wiederhergestellt.
     *
     * @return neuer Modus
     */
    public Mode setWindowed() {
        int[] b = windowedBounds;
        backend.applyWindowed(b[0], b[1], b[2], b[3]);
        mode = Mode.WINDOWED;
        verifyContext();
        return mode;
    }

    /**
     * Wechselt in den Fenstermodus mit neuer Größe.
     *
     * @param width  Breite
     * @param height Höhe
     * @return neuer Modus
     */
    public Mode setWindowed(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Fenstergröße muss positiv sein: " + width + "x" + height);
        }
        if (mode == Mode.WINDOWED) {
            windowedBounds = backend.windowBounds();
        }
        windowedBounds = new int[] {windowedBounds[0], windowedBounds[1], width, height};
        return setWindowed();
    }

    /**
     * Wechselt in randloses Vollbild auf dem gewählten Monitor.
     *
     * @param monitor Monitor-Index
     * @return neuer Modus
     */
    public Mode setBorderless(int monitor) {
        DisplayBackend.Monitor target = monitorAt(monitor);
        rememberWindowedBounds();
        backend.applyBorderless(target);
        mode = Mode.BORDERLESS;
        monitorIndex = monitor;
        verifyContext();
        return mode;
    }

    /**
     * Wechselt in exklusives Vollbild mit Auflösungswechsel; ohne OS-Unterstützung zu randlosem Vollbild
     * abgestuft.
     *
     * @param monitor Monitor-Index
     * @param video   gewünschter Videomodus (muss vom Monitor unterstützt werden)
     * @return tatsächlich aktiver Modus ({@link Mode#BORDERLESS} bei Abstufung)
     */
    public Mode setExclusive(int monitor, DisplayBackend.VideoMode video) {
        Objects.requireNonNull(video, "video");
        DisplayBackend.Monitor target = monitorAt(monitor);
        List<DisplayBackend.VideoMode> supported = backend.videoModes(monitor);
        if (!supported.contains(video)) {
            throw new IllegalArgumentException("Videomodus nicht unterstützt: " + video);
        }
        if (!exclusiveSupported) {
            return setBorderless(monitor);
        }
        rememberWindowedBounds();
        backend.applyExclusive(target, video);
        mode = Mode.EXCLUSIVE;
        monitorIndex = monitor;
        verifyContext();
        return mode;
    }

    private DisplayBackend.Monitor monitorAt(int index) {
        List<DisplayBackend.Monitor> monitors = backend.monitors();
        if (index < 0 || index >= monitors.size()) {
            throw new IllegalArgumentException("Unbekannter Monitor " + index + " von " + monitors.size());
        }
        return monitors.get(index);
    }

    // Nur aus dem Fenstermodus heraus merken, sonst würde die Vollbildgröße überschreiben.
    private void rememberWindowedBounds() {
        if (mode == Mode.WINDOWED) {
            windowedBounds = backend.windowBounds();
        }
    }

    private void verifyContext() {
        long now = backend.contextHandle();
        if (now == 0L || now != contextHandle) {
            throw new IllegalStateException("GL-Kontext beim Moduswechsel verloren (" + contextHandle + " -> "
                    + now + ")");
        }
    }
}

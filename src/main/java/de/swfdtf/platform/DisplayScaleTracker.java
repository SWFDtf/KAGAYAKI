package de.swfdtf.platform;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Verfolgt die Content-Skalierung (DPI) des Fensters und skaliert Framebuffer, UI und Schriftrasterung neu, wenn
 * das Fenster zwischen Retina- und Standardmonitoren verschoben wird ({@code #5430}).
 *
 * <p>Der GLFW-Callback {@code glfwSetWindowContentScaleCallback} ruft {@link #onContentScaleChanged(float, float)}
 * auf (beliebiger Thread, nur Zwischenspeicherung). Der Render-Thread ruft zu Beginn jedes Frames
 * {@link #beginFrame()}: Liegt eine neue Skalierung vor, wird der {@link State} in genau diesem Aufruf umgestellt
 * und alle {@link Listener} werden benachrichtigt — Framebuffer, UI-Skalierung und Glyphen-Raster ändern sich
 * damit innerhalb eines Frames gemeinsam. Unschärfe entsteht, wenn ein Bild für die falsche Pixeldichte
 * hochskaliert wird; deshalb sind Framebuffer ({@code round(logisch × Skalierung)}) und Schrift-Rasterpixel
 * ({@code round(Basispixel × Skalierung)}) stets auf die physische Auflösung ausgelegt und {@link
 * State#pixelExact()} prüft das. Gleichzeitige x/y-Skalierung wird wie im Glyphen-Atlas auf das Maximum
 * vereinheitlicht; Änderungen unter {@value #EPSILON} werden ignoriert. Thread-sicher.</p>
 */
public final class DisplayScaleTracker {

    /** Mindestunterschied, ab dem eine Skalierungsänderung zählt. */
    public static final float EPSILON = 0.01f;

    /**
     * Konsistenter Skalierungszustand eines Frames.
     *
     * @param logicalWidth      Fensterbreite in logischen Einheiten
     * @param logicalHeight     Fensterhöhe in logischen Einheiten
     * @param scale             Content-Skalierung (1,0 = Standard, 2,0 = Retina)
     * @param framebufferWidth  Framebuffer-Breite in Pixeln
     * @param framebufferHeight Framebuffer-Höhe in Pixeln
     * @param fontRasterPixels  Rastergröße der Basisschrift in physischen Pixeln
     * @param generation        Zähler, der bei jeder Umstellung steigt
     */
    public record State(int logicalWidth, int logicalHeight, float scale, int framebufferWidth,
                        int framebufferHeight, int fontRasterPixels, long generation) {

        /**
         * UI-Skalierung (Faktor von logischen Einheiten auf Pixel).
         *
         * @return Faktor
         */
        public float uiScale() {
            return scale;
        }

        /**
         * Gibt an, ob Framebuffer und Schrift 1:1 auf die physische Pixeldichte ausgelegt sind (keine
         * Hochskalierung, damit unscharf).
         *
         * @return {@code true} bei exakter Abbildung
         */
        public boolean pixelExact() {
            return framebufferWidth == Math.round(logicalWidth * scale)
                    && framebufferHeight == Math.round(logicalHeight * scale);
        }
    }

    /** Empfänger einer Umstellung (Framebuffer neu anlegen, UI-Layout und Glyphen-Atlas neu aufbauen). */
    @FunctionalInterface
    public interface Listener {

        /**
         * Wird innerhalb von {@link #beginFrame()} aufgerufen.
         *
         * @param previous bisheriger Zustand
         * @param current  neuer Zustand
         */
        void onScaleChanged(State previous, State current);
    }

    private final int baseFontPixels;
    private final List<Listener> listeners = new CopyOnWriteArrayList<>();
    private final Object lock = new Object();
    private State state;
    private float pendingScale = Float.NaN;
    private int pendingWidth = -1;
    private int pendingHeight = -1;
    private long frame;
    private long pendingFrame = -1;
    private long lastChangeLatencyFrames;

    /**
     * Erzeugt den Tracker.
     *
     * @param logicalWidth   Fensterbreite (logisch)
     * @param logicalHeight  Fensterhöhe (logisch)
     * @param initialScale   Startskalierung
     * @param baseFontPixels Schriftgröße der Basisschrift bei Skalierung 1,0
     */
    public DisplayScaleTracker(int logicalWidth, int logicalHeight, float initialScale, int baseFontPixels) {
        if (logicalWidth <= 0 || logicalHeight <= 0 || initialScale <= 0f || baseFontPixels <= 0) {
            throw new IllegalArgumentException("Größen und Skalierung müssen positiv sein");
        }
        this.baseFontPixels = baseFontPixels;
        this.state = build(logicalWidth, logicalHeight, initialScale, 0);
    }

    /**
     * Fügt einen Empfänger hinzu.
     *
     * @param listener Empfänger
     */
    public void addListener(Listener listener) {
        listeners.add(listener);
    }

    /**
     * Einstieg für den GLFW-Content-Scale-Callback (merkt nur vor; angewendet wird in {@link #beginFrame()}).
     *
     * @param scaleX horizontale Skalierung
     * @param scaleY vertikale Skalierung
     */
    public void onContentScaleChanged(float scaleX, float scaleY) {
        float next = Math.max(scaleX, scaleY);
        if (!(next > 0f)) {
            return;
        }
        synchronized (lock) {
            pendingScale = next;
            if (pendingFrame < 0) {
                pendingFrame = frame;
            }
        }
    }

    /**
     * Einstieg für den Fenstergrößen-Callback (logische Größe).
     *
     * @param logicalWidth  neue Breite
     * @param logicalHeight neue Höhe
     */
    public void onWindowSizeChanged(int logicalWidth, int logicalHeight) {
        if (logicalWidth <= 0 || logicalHeight <= 0) {
            return;
        }
        synchronized (lock) {
            pendingWidth = logicalWidth;
            pendingHeight = logicalHeight;
            if (pendingFrame < 0) {
                pendingFrame = frame;
            }
        }
    }

    /**
     * Beginnt einen Frame und wendet eine vorgemerkte Änderung vollständig an.
     *
     * @return Zustand dieses Frames
     */
    public State beginFrame() {
        State previous;
        State current;
        synchronized (lock) {
            frame++;
            previous = state;
            float scale = Float.isNaN(pendingScale) ? previous.scale() : pendingScale;
            int width = pendingWidth > 0 ? pendingWidth : previous.logicalWidth();
            int height = pendingHeight > 0 ? pendingHeight : previous.logicalHeight();
            boolean changed = Math.abs(scale - previous.scale()) >= EPSILON || width != previous.logicalWidth()
                    || height != previous.logicalHeight();
            if (changed) {
                lastChangeLatencyFrames = frame - pendingFrame;
                current = build(width, height, scale, previous.generation() + 1);
                state = current;
            } else {
                current = previous;
            }
            pendingScale = Float.NaN;
            pendingWidth = -1;
            pendingHeight = -1;
            pendingFrame = -1;
        }
        if (current != previous) {
            for (Listener listener : listeners) {
                listener.onScaleChanged(previous, current);
            }
        }
        return current;
    }

    /**
     * Aktueller Zustand (ohne Frame zu beginnen).
     *
     * @return Zustand
     */
    public State state() {
        synchronized (lock) {
            return state;
        }
    }

    /**
     * Frames zwischen Eintreffen des Callbacks und Anwendung bei der letzten Änderung (1 = im nächsten Frame).
     *
     * @return Latenz in Frames
     */
    public long lastChangeLatencyFrames() {
        synchronized (lock) {
            return lastChangeLatencyFrames;
        }
    }

    private State build(int width, int height, float scale, long generation) {
        return new State(width, height, scale, Math.round(width * scale), Math.round(height * scale),
                Math.max(1, Math.round(baseFontPixels * scale)), generation);
    }
}

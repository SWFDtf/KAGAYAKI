package de.swfdtf.core;

/**
 * Leerlauf-Bildratendrosselung ({@code #5479}): erkennt statische Dialogszenen ohne Animation und lässt nur bei
 * Zustandsänderung neu rendern.
 *
 * <p>Pro Frame fragt die Render-Schleife {@link #shouldRender(long, boolean)} mit einem Hash des sichtbaren
 * Szenenzustands (Text, Sprites, Cursor-Phase …) und einem Flag, ob irgendeine Animation, Transition, ein Video oder
 * Partikel läuft. Antwort {@code false} heißt: das zuletzt gerenderte Bild ist weiterhin gültig, die Schleife
 * überspringt das GPU-Rendering (und kann schlafen). Gerendert wird beim ersten Frame, bei Animation, bei
 * geändertem Hash, nach {@link #invalidate()} (z. B. Resize, Fokusgewinn, verlorener Kontext) und optional nach
 * höchstens {@code maxSkippedFrames} aufeinanderfolgenden Auslassungen (Keep-Alive).</p>
 *
 * <p>Die Klasse ist nicht thread-sicher; sie gehört dem Render-Thread.</p>
 */
public final class IdleFrameThrottler {

    private final int maxSkippedFrames;
    private boolean first = true;
    private boolean invalidated;
    private long lastHash;
    private int consecutiveSkips;
    private long renderedFrames;
    private long skippedFrames;

    /** Erzeugt eine Drossel ohne Keep-Alive. */
    public IdleFrameThrottler() {
        this(0);
    }

    /**
     * Erzeugt eine Drossel mit Keep-Alive.
     *
     * @param maxSkippedFrames höchstens so viele aufeinanderfolgende Frames werden übersprungen, danach wird zwingend
     *                         gerendert; {@code 0} = unbegrenzt
     * @throws IllegalArgumentException bei negativem Wert
     */
    public IdleFrameThrottler(int maxSkippedFrames) {
        if (maxSkippedFrames < 0) {
            throw new IllegalArgumentException("maxSkippedFrames darf nicht negativ sein");
        }
        this.maxSkippedFrames = maxSkippedFrames;
    }

    /**
     * Entscheidet für den aktuellen Frame, ob gerendert werden muss.
     *
     * @param stateHash Hash des sichtbaren Szenenzustands
     * @param animating {@code true}, wenn Animation, Transition, Video, Partikel o. Ä. aktiv sind
     * @return {@code true}, wenn neu gerendert werden muss; {@code false}, wenn das letzte Bild weiterverwendet wird
     */
    public boolean shouldRender(long stateHash, boolean animating) {
        boolean render = first || invalidated || animating || stateHash != lastHash
                || (maxSkippedFrames > 0 && consecutiveSkips >= maxSkippedFrames);
        if (render) {
            first = false;
            invalidated = false;
            lastHash = stateHash;
            consecutiveSkips = 0;
            renderedFrames++;
        } else {
            consecutiveSkips++;
            skippedFrames++;
        }
        return render;
    }

    /** Erzwingt das Rendern des nächsten Frames (Resize, Fokusgewinn, Kontextverlust). */
    public void invalidate() {
        invalidated = true;
    }

    /**
     * Anzahl gerenderter Frames.
     *
     * @return Zähler
     */
    public long renderedFrames() {
        return renderedFrames;
    }

    /**
     * Anzahl übersprungener Frames.
     *
     * @return Zähler
     */
    public long skippedFrames() {
        return skippedFrames;
    }

    /**
     * Anteil übersprungener Frames an allen Entscheidungen.
     *
     * @return Wert in {@code [0, 1]}; {@code 0}, wenn noch nichts entschieden wurde
     */
    public double skippedRatio() {
        long total = renderedFrames + skippedFrames;
        return total == 0 ? 0.0 : (double) skippedFrames / total;
    }
}

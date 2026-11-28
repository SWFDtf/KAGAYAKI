package de.swfdtf.core;

/**
 * Host-getriebener {@link FrameDriver} ({@code #5427}): Der Host (Browser, iOS, Android) ruft pro VSync eine der
 * {@code on…}-Methoden auf; {@link #start(FrameCallback)} kehrt sofort zurück.
 *
 * <p>Zeitbasen werden auf Nanosekunden vereinheitlicht: {@code requestAnimationFrame} liefert Millisekunden
 * ({@code DOMHighResTimeStamp}), {@code CADisplayLink} Sekunden ({@code CFTimeInterval}), {@code Choreographer}
 * Nanosekunden. Der Rückgabewert der {@code on…}-Methoden entspricht dem erneuten Anfordern des nächsten Frames.</p>
 */
public final class HostCallbackFrameDriver implements FrameDriver {

    private FrameCallback callback;
    private boolean running;
    private long frames;

    /** Erzeugt einen ruhenden Treiber. */
    public HostCallbackFrameDriver() {
    }

    @Override
    public synchronized void start(FrameCallback callback) {
        if (running) {
            throw new IllegalStateException("Treiber läuft bereits");
        }
        this.callback = callback;
        this.running = true;
    }

    @Override
    public synchronized void stop() {
        running = false;
        callback = null;
    }

    @Override
    public synchronized boolean isRunning() {
        return running;
    }

    @Override
    public synchronized long frameCount() {
        return frames;
    }

    /**
     * Host-Frame mit Zeitstempel in Nanosekunden (Android {@code Choreographer.FrameCallback#doFrame}).
     *
     * @param frameTimeNanos Frame-Zeit in Nanosekunden
     * @return {@code true}, wenn der Host den nächsten Frame anfordern soll
     */
    public synchronized boolean onChoreographerFrame(long frameTimeNanos) {
        if (!running) {
            return false;
        }
        frames++;
        boolean more = callback.onFrame(frameTimeNanos);
        if (!more) {
            stop();
        }
        return more;
    }

    /**
     * Browser-Frame ({@code requestAnimationFrame}-Rückruf).
     *
     * @param timestampMillis {@code DOMHighResTimeStamp} in Millisekunden
     * @return {@code true}, wenn {@code requestAnimationFrame} erneut aufgerufen werden soll
     */
    public boolean onAnimationFrame(double timestampMillis) {
        return onChoreographerFrame(Math.round(timestampMillis * 1_000_000.0));
    }

    /**
     * iOS-Frame ({@code CADisplayLink.timestamp}).
     *
     * @param timestampSeconds Zeitstempel in Sekunden
     * @return {@code true}, wenn der Display-Link aktiv bleiben soll
     */
    public boolean onDisplayLink(double timestampSeconds) {
        return onChoreographerFrame(Math.round(timestampSeconds * 1_000_000_000.0));
    }
}

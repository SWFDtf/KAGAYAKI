package de.swfdtf.graphics;

/**
 * Taktgeber für einen animierten Hardware-Mauszeiger ({@code #1594}).
 *
 * <p>Die Frame-Auswahl hängt nur von der Zeit ab und nicht von der Spiel-Framerate. Der Mauszeiger wird im
 * Takt des Monitors aktualisiert, auch wenn die Spiel-Schleife im Idle-Modus gedrosselt ist. Das eigentliche
 * GLFW-Hochladen des Cursor-Bildes (glfwCreateCursor und glfwSetCursor auf dem Hauptthread) ist noch nicht gebaut.
 */
public final class GlfwCursorAnimator {

    private static final long NANOS_PER_SECOND = 1_000_000_000L;

    private final int frameCount;
    private final double framesPerSecond;

    /**
     * Erzeugt einen Taktgeber für ein Sprite-Sheet.
     *
     * @param frameCount Anzahl der Frames, positiv
     * @param framesPerSecond Abspielrate in Frames pro Sekunde, positiv
     */
    public GlfwCursorAnimator(int frameCount, double framesPerSecond) {
        if (frameCount <= 0 || framesPerSecond <= 0.0) {
            throw new IllegalArgumentException("Frameanzahl und Rate müssen positiv sein");
        }
        this.frameCount = frameCount;
        this.framesPerSecond = framesPerSecond;
    }

    /**
     * Frame-Index zu einem Zeitpunkt.
     *
     * @param nanos Zeitpunkt in Nanosekunden, nicht negativ
     * @return Frame-Index im Bereich {@code [0, frameCount)}
     */
    public int frameAt(long nanos) {
        long index = (long) Math.floor(nanos * framesPerSecond / NANOS_PER_SECOND);
        return (int) Math.floorMod(index, (long) frameCount);
    }

    /**
     * Gibt an, ob der Mauszeiger im Monitortakt neu gesetzt werden soll.
     *
     * @param nowNanos aktueller Zeitpunkt in Nanosekunden
     * @param lastUpdateNanos Zeitpunkt des letzten Setzens in Nanosekunden
     * @param monitorPeriodNanos Dauer eines Monitor-Refresh in Nanosekunden, positiv
     * @return {@code true}, wenn seit dem letzten Setzen mindestens ein Monitor-Refresh vergangen ist
     */
    public static boolean shouldUpdate(long nowNanos, long lastUpdateNanos, long monitorPeriodNanos) {
        if (monitorPeriodNanos <= 0) {
            throw new IllegalArgumentException("Monitorperiode muss positiv sein");
        }
        return nowNanos - lastUpdateNanos >= monitorPeriodNanos;
    }
}

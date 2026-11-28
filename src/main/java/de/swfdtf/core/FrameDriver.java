package de.swfdtf.core;

/**
 * Invertierte Hauptschleife ({@code #5427}): Nicht die Engine besitzt die {@code while}-Schleife, sondern ein
 * Treiber ruft pro Frame einen {@link FrameCallback} auf.
 *
 * <p>{@link BlockingLoopFrameDriver} erzeugt den Takt selbst (Desktop), {@link HostCallbackFrameDriver} lässt ihn
 * vom Host vorgeben ({@code requestAnimationFrame}, {@code CADisplayLink}, {@code Choreographer}). Die Spiellogik
 * steckt in einem {@link FrameStepper} und ist damit unabhängig vom Treiber.</p>
 */
public interface FrameDriver {

    /** Pro Frame aufgerufener Rückruf. */
    @FunctionalInterface
    interface FrameCallback {

        /**
         * Verarbeitet einen Frame.
         *
         * @param timestampNanos monotoner Zeitstempel des Frames in Nanosekunden
         * @return {@code true}, um weitere Frames anzufordern; {@code false} beendet den Treiber
         */
        boolean onFrame(long timestampNanos);
    }

    /**
     * Startet den Treiber. Blockierende Treiber kehren erst nach dem Ende zurück, Host-Treiber sofort.
     *
     * @param callback Frame-Rückruf
     * @throws IllegalStateException wenn der Treiber bereits läuft
     */
    void start(FrameCallback callback);

    /** Fordert das Ende an; der laufende Frame wird noch beendet. */
    void stop();

    /**
     * Gibt an, ob der Treiber läuft.
     *
     * @return {@code true} zwischen {@link #start(FrameCallback)} und Ende
     */
    boolean isRunning();

    /**
     * Anzahl bisher ausgelieferter Frames.
     *
     * @return Frame-Zähler
     */
    long frameCount();
}

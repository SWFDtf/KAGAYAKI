package de.swfdtf.core;

/**
 * Hält den Auto-Timer an, wenn der Blick länger als 1,2 s neben dem Bildschirm liegt ({@code #2570}).
 */
public final class GazeAwayPause {

    private static final double PAUSE_AFTER_SECONDS = 1.2;

    private double away;
    private double autoSeconds;

    /** Erzeugt den Zustand mit leerem Timer. */
    public GazeAwayPause() {
    }

    /**
     * Einmal pro Tick aufrufen.
     *
     * @param offScreen Blick neben dem Bildschirm
     * @param dtSeconds Tick-Dauer
     */
    public void update(boolean offScreen, double dtSeconds) {
        away = offScreen ? away + Math.max(0.0, dtSeconds) : 0.0;
        if (!isPaused()) {
            autoSeconds += Math.max(0.0, dtSeconds);
        }
    }

    /**
     * Liefert den Pausenzustand.
     *
     * @return ob angehalten ist
     */
    public boolean isPaused() {
        return away > PAUSE_AFTER_SECONDS;
    }

    /**
     * Liefert den Timerstand.
     *
     * @return gezählte Sekunden
     */
    public double autoSeconds() {
        return autoSeconds;
    }
}

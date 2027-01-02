package de.swfdtf.core;

/**
 * Ersetzt schnelles Hämmern durch Gedrückthalten: die Engine tippt im Takt selbst ({@code #2549}).
 * Nicht thread-sicher.
 */
public final class RhythmAssist {

    /** Abstand der automatischen Anschläge; zugleich Takt des Metronoms. */
    public static final double BEAT_SECONDS = 0.15;

    private final int requiredTaps;
    private double held;

    /**
     * Erstellt die Hilfe.
     *
     * @param requiredTaps verlangte Anschläge des Ereignisses
     */
    public RhythmAssist(int requiredTaps) {
        this.requiredTaps = requiredTaps;
    }

    /**
     * Verarbeitet das Halten.
     *
     * @param isHeld    Taste gehalten; Loslassen beginnt von vorn
     * @param dtSeconds vergangene Zeit
     * @return bisher gezählte Anschläge, höchstens die verlangten
     */
    public int update(boolean isHeld, double dtSeconds) {
        held = isHeld ? held + dtSeconds : 0.0;
        return Math.min(requiredTaps, (int) (held / BEAT_SECONDS + 1e-6));
    }

    /**
     * Gibt an, ob das Ereignis bestanden ist.
     *
     * @return {@code true} ab {@code requiredTaps * 0,15 s}
     */
    public boolean isPassed() {
        return held / BEAT_SECONDS + 1e-6 >= requiredTaps;
    }
}

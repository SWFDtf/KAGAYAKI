package de.swfdtf.core;

/** Barrierefreiheits-Regler für Quick-Time-Events ({@code #2478}). */
public enum QteAssist {

    /** Normales Zeitlimit. */
    NORMAL(1.0),
    /** Halbes Tempo. */
    HALF_SPEED(0.5),
    /** Viertel-Tempo. */
    QUARTER_SPEED(0.25),
    /** Kein Fehlschlag: bei Zeitablauf gilt das Ereignis als bestanden. */
    AUTO_PASS(1.0);

    private final double speed;

    QteAssist(double speed) {
        this.speed = speed;
    }

    /**
     * Liefert das wirksame Zeitlimit.
     *
     * @param seconds Limit des Spiels
     * @return gedehntes Limit
     */
    public double timeLimit(double seconds) {
        return seconds / speed;
    }

    /**
     * Gibt an, ob der Zeitablauf trotzdem als Erfolg zählt.
     *
     * @return {@code true} nur bei {@link #AUTO_PASS}
     */
    public boolean passesOnTimeout() {
        return this == AUTO_PASS;
    }
}

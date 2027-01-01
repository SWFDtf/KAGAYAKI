package de.swfdtf.core;

/**
 * Kritische Kurzbefehle lösen erst nach durchgehendem Halten aus ({@code #2535}). Nicht thread-sicher.
 */
public final class HoldToTrigger {

    /** Standard-Haltedauer. */
    public static final long DEFAULT_HOLD_MS = 400L;

    private final long holdMs;
    private long since = -1;
    private boolean fired;

    /** Erstellt die Sperre mit 400 ms. */
    public HoldToTrigger() {
        this(DEFAULT_HOLD_MS);
    }

    /**
     * Erstellt die Sperre.
     *
     * @param holdMs Haltedauer
     */
    public HoldToTrigger(long holdMs) {
        this.holdMs = holdMs;
    }

    /**
     * Verarbeitet den Zustand.
     *
     * @param held   Taste oder Akkord vollständig gehalten
     * @param timeMs monotone Zeit
     * @return {@code true} einmal je Halten, sobald die Dauer erreicht ist
     */
    public boolean update(boolean held, long timeMs) {
        if (!held) {
            since = -1;
            fired = false;
            return false;
        }
        if (since < 0) {
            since = timeMs;
        }
        if (fired || timeMs - since < holdMs) {
            return false;
        }
        fired = true;
        return true;
    }
}

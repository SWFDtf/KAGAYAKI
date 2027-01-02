package de.swfdtf.core;

/**
 * Trigger mit zwei Stufen ({@code #2542}): leicht gezogen fokussiert, über die Kante feuert einmal.
 */
public final class TwoStageTrigger {

    /** Ergebnis eines Abtastwerts. */
    public enum Stage {
        /** Nichts. */
        IDLE,
        /** Fokussieren. */
        FOCUS,
        /** Auslösen, nur im Moment der Überschreitung. */
        SNAP_FIRE
    }

    private static final float FOCUS_FROM = 0.25f;
    private static final float FIRE_AT = 0.78f;
    private static final float REARM_BELOW = 0.70f;

    private boolean fired;

    /** Erzeugt den Trigger in Ruhe. */
    public TwoStageTrigger() {
    }

    /**
     * Wertet die Stellung aus.
     *
     * @param value Trigger in {@code [0, 1]}
     * @return Stufe
     */
    public Stage update(float value) {
        if (value >= FIRE_AT && !fired) {
            fired = true;
            return Stage.SNAP_FIRE;
        }
        if (value < REARM_BELOW) {
            fired = false;
        }
        return value >= FOCUS_FROM ? Stage.FOCUS : Stage.IDLE;
    }
}

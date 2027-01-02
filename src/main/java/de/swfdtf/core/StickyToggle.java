package de.swfdtf.core;

/**
 * Tippen schaltet um, Halten wirkt nur solange gehalten wird, ohne Einstellung ({@code #2491}). Nicht thread-sicher.
 */
public final class StickyToggle {

    /** Bis zu dieser Dauer zählt ein Druck als Tippen. */
    public static final long TAP_MS = 200L;

    private boolean down;
    private boolean toggled;
    private boolean toggledBefore;
    private long pressedAtMs;

    /** Erstellt den Umschalter im ausgeschalteten Zustand. */
    public StickyToggle() {
    }

    /**
     * Verarbeitet den Tastenzustand.
     *
     * @param held   Taste ist gedrückt
     * @param timeMs monotone Zeit in Millisekunden
     * @return {@code true}, solange die Aktion gilt
     */
    public boolean update(boolean held, long timeMs) {
        if (held && !down) {
            pressedAtMs = timeMs;
            toggledBefore = toggled;
        } else if (!held && down) {
            toggled = timeMs - pressedAtMs < TAP_MS && !toggledBefore;
        }
        down = held;
        return down || toggled;
    }
}

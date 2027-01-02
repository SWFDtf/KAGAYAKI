package de.swfdtf.core;

/**
 * Stumm-Taste des Mikrofons ({@code #2585}): Jeder neue Druck kehrt den Zustand um.
 */
public final class MicMuteToggle {

    private boolean held;
    private boolean muted;

    /** Erzeugt den Zustand mit offenem Mikrofon. */
    public MicMuteToggle() {
    }

    /**
     * Wertet die Taste aus.
     *
     * @param down Taste gedrückt
     * @return ob sich der Zustand geändert hat
     */
    public boolean update(boolean down) {
        boolean pressed = down && !held;
        held = down;
        muted ^= pressed;
        return pressed;
    }

    /**
     * Liefert den Zustand.
     *
     * @return ob stumm
     */
    public boolean micMuted() {
        return muted;
    }
}

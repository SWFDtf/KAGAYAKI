package de.swfdtf.core;

import org.joml.Vector2f;

/**
 * Tauscht Bewegungs- und Kamera-Stick per Kurzbefehl ({@code #2567}).
 */
public final class StickSwap {

    /**
     * Auf Spielaktionen verteilte Sticks.
     *
     * @param move Bewegung
     * @param look Kamera
     */
    public record Routed(Vector2f move, Vector2f look) {
    }

    private long shortcutMask;
    private boolean shortcutHeld;
    private boolean swapSticks;

    /**
     * Erzeugt die Instanz.
     *
     * @param shortcutMask Tastenbits, die gemeinsam den Tausch umschalten; {@code 0} schaltet den Kurzbefehl ab
     */
    public StickSwap(long shortcutMask) {
        this.shortcutMask = shortcutMask;
    }

    /**
     * Legt den Kurzbefehl fest.
     *
     * @param mask neue Tastenkombination
     */
    public void setShortcutMask(long mask) {
        shortcutMask = mask;
        shortcutHeld = false;
    }

    /**
     * Schaltet den Tausch.
     *
     * @param swap Tausch direkt setzen
     */
    public void setSwapSticks(boolean swap) {
        swapSticks = swap;
    }

    /**
     * Liefert: ob getauscht ist.
     *
     * @return ob getauscht ist
     */
    public boolean isSwapSticks() {
        return swapSticks;
    }

    /**
     * Einmal pro Frame aufrufen.
     *
     * @param buttonMask gedrückte Tasten
     * @param left       physischer linker Stick
     * @param right      physischer rechter Stick
     * @return Bewegung und Kamera
     */
    public Routed route(long buttonMask, Vector2f left, Vector2f right) {
        boolean held = shortcutMask != 0L && (buttonMask & shortcutMask) == shortcutMask;
        if (held && !shortcutHeld) {
            swapSticks = !swapSticks;
        }
        shortcutHeld = held;
        return swapSticks
                ? new Routed(new Vector2f(right), new Vector2f(left))
                : new Routed(new Vector2f(left), new Vector2f(right));
    }
}

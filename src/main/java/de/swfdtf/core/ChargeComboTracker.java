package de.swfdtf.core;

/**
 * Ladebewegung mit Karenzzeit: lange genug zurück halten, dann kurz danach vorwärts plus Taste ({@code #2518}).
 * Ein Aufruf je Tick. Nicht thread-sicher.
 */
public final class ChargeComboTracker {

    private final int chargeTicks;
    private final int graceTicks;
    private int charged;
    private int graceLeft;

    /**
     * Erstellt den Tracker.
     *
     * @param chargeTicks Mindestladezeit in Ticks
     * @param graceTicks  Karenzzeit nach dem Loslassen
     */
    public ChargeComboTracker(int chargeTicks, int graceTicks) {
        this.chargeTicks = chargeTicks;
        this.graceTicks = graceTicks;
    }

    /**
     * Verarbeitet einen Tick.
     *
     * @param charging      Laderichtung gehalten
     * @param forward       Auslöserichtung gehalten
     * @param buttonPressed Taste in diesem Tick gedrückt
     * @return {@code true}, wenn die Kombination auslöst
     */
    public boolean tick(boolean charging, boolean forward, boolean buttonPressed) {
        if (charging) {
            charged++;
            graceLeft = 0;
            return false;
        }
        if (charged > 0) {
            graceLeft = charged >= chargeTicks ? graceTicks : 0;
            charged = 0;
        }
        if (graceLeft <= 0) {
            return false;
        }
        graceLeft--;
        if (forward && buttonPressed) {
            graceLeft = 0;
            return true;
        }
        return false;
    }
}

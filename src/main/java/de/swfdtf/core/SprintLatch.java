package de.swfdtf.core;

/**
 * Sprint bleibt nach dem Auslösen an, bis die Vorwärtstaste länger als 120 ms losgelassen ist ({@code #2544}).
 */
public final class SprintLatch {

    private static final double GRACE_SECONDS = 0.120;

    private boolean sprinting;
    private double released;

    /** Erzeugt den Zustand ohne Sprint. */
    public SprintLatch() {
    }

    /**
     * Einmal pro Tick aufrufen.
     *
     * @param forwardHeld   Vorwärtstaste gehalten
     * @param sprintPressed Sprint in diesem Tick ausgelöst
     * @param dtSeconds     Tick-Dauer
     * @return ob gesprintet wird
     */
    public boolean update(boolean forwardHeld, boolean sprintPressed, double dtSeconds) {
        released = forwardHeld ? 0.0 : released + Math.max(0.0, dtSeconds);
        if (sprintPressed && forwardHeld) {
            sprinting = true;
        }
        if (released > GRACE_SECONDS) {
            sprinting = false;
        }
        return sprinting;
    }

    /**
     * Liefert den Sprintzustand.
     *
     * @return ob gesprintet wird
     */
    public boolean isSprinting() {
        return sprinting;
    }
}

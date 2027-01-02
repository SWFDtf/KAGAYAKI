package de.swfdtf.core;

/**
 * Bedienung mit einem Stick ({@code #2572}): Wer vor einer Figur stehen bleibt, bekommt die Taste {@code A} als
 * Interaktion angeboten.
 */
public final class OneStickComboNav {

    private static final float STILL = 0.2f;
    private static final double SETTLE_SECONDS = 0.4;

    private double still;

    /** Erzeugt den Zustand in Bewegung. */
    public OneStickComboNav() {
    }

    /**
     * Wertet einen Tick aus.
     *
     * @param stickMagnitude Auslenkung
     * @param facingNpc      eine Figur steht davor
     * @param dtSeconds      Tick-Dauer
     * @return Tastenbeschriftung des Prompts oder leer
     */
    public String update(float stickMagnitude, boolean facingNpc, double dtSeconds) {
        still = stickMagnitude <= STILL && facingNpc ? still + Math.max(0.0, dtSeconds) : 0.0;
        return still >= SETTLE_SECONDS ? "A" : "";
    }
}

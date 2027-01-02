package de.swfdtf.core;

/**
 * Fünf schnelle Shift-Drücke in 1,5 s lösen einmal eine Empfehlung zur Umbelegung aus ({@code #2578}).
 */
public final class ShiftTapHint {

    private static final int TAPS = 5;
    private static final double WINDOW_SECONDS = 1.5;

    private final double[] times = new double[TAPS];
    private int count;
    private boolean shown;

    /** Erzeugt den Zähler. */
    public ShiftTapHint() {
    }

    /**
     * Meldet einen Druck auf Shift.
     *
     * @param timeSeconds monotone Zeit
     * @return ob jetzt der Hinweis erscheinen soll
     */
    public boolean press(double timeSeconds) {
        times[count % TAPS] = timeSeconds;
        count++;
        if (shown || count < TAPS || timeSeconds - times[count % TAPS] > WINDOW_SECONDS) {
            return false;
        }
        shown = true;
        return true;
    }
}

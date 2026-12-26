package de.swfdtf.core;

/**
 * Eingabe-Zeitschwellen des Spielers ({@code #1996}). {@code 0} heißt: nicht eingestellt, es gilt der Standard des
 * jeweiligen Widgets bzw. des Betriebssystems. Prozessweit, damit eine Änderung sofort in allen Gesten wirkt.
 */
public final class InputTiming {

    private static volatile int doubleClickMs;
    private static volatile int repeatDelayMs;
    private static volatile int repeatRate;
    private static volatile int longPressMs;

    private InputTiming() {
    }

    /**
     * Übernimmt die Einstellungen.
     *
     * @param doubleClick Doppelklick-Fenster in ms
     * @param delay       Verzögerung der Tastenwiederholung in ms
     * @param rate        Wiederholungen je Sekunde
     * @param longPress   Long-Press-Dauer in ms
     */
    public static void apply(int doubleClick, int delay, int rate, int longPress) {
        doubleClickMs = doubleClick;
        repeatDelayMs = delay;
        repeatRate = rate;
        longPressMs = longPress;
    }

    /**
     * Doppelklick-Fenster.
     *
     * @param standardNanos Standard des Aufrufers
     * @return Fenster in Nanosekunden
     */
    public static long doubleClickNanos(long standardNanos) {
        int ms = doubleClickMs;
        return ms > 0 ? ms * 1_000_000L : standardNanos;
    }

    /**
     * Haltedauer für Long-Press-Gesten.
     *
     * @param standardSeconds Standard des Aufrufers
     * @return Sekunden
     */
    public static double longPressSeconds(double standardSeconds) {
        int ms = longPressMs;
        return ms > 0 ? ms / 1000.0 : standardSeconds;
    }

    /**
     * Ob die Engine die Tastenwiederholung selbst erzeugt und die des Betriebssystems verwirft.
     *
     * @return {@code true}, sobald Verzögerung oder Rate eingestellt ist
     */
    public static boolean ownsKeyRepeat() {
        return repeatDelayMs > 0 || repeatRate > 0;
    }

    /**
     * Verzögerung bis zur ersten Wiederholung.
     *
     * @return Sekunden, Standard {@code 0.5}
     */
    public static double repeatDelaySeconds() {
        int ms = repeatDelayMs;
        return ms > 0 ? ms / 1000.0 : 0.5;
    }

    /**
     * Abstand zwischen Wiederholungen.
     *
     * @return Sekunden, Standard {@code 1/30}
     */
    public static double repeatIntervalSeconds() {
        int rate = repeatRate;
        return 1.0 / (rate > 0 ? rate : 30);
    }
}

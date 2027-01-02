package de.swfdtf.core;

/**
 * Erkennt maschinell gleichmäßige Tipp-Folgen ({@code #2597}).
 */
public final class TapCadenceCheck {

    private static final int MIN_INTERVALS = 20;
    private static final double MIN_DEVIATION_MS = 2.0;

    private TapCadenceCheck() {
    }

    /**
     * Prüft die Abstände zwischen Tipps.
     *
     * @param tapMillis Zeitpunkte in Millisekunden, aufsteigend
     * @return ob die Standardabweichung der Abstände unter 2 ms liegt; zu kurze Folgen gelten als unauffällig
     */
    public static boolean isSuspicious(double[] tapMillis) {
        int n = tapMillis.length - 1;
        if (n < MIN_INTERVALS) {
            return false;
        }
        double mean = (tapMillis[n] - tapMillis[0]) / n;
        double sum = 0.0;
        for (int i = 0; i < n; i++) {
            double d = tapMillis[i + 1] - tapMillis[i] - mean;
            sum += d * d;
        }
        return Math.sqrt(sum / n) < MIN_DEVIATION_MS;
    }
}

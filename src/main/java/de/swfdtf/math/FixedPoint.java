package de.swfdtf.math;

/**
 * Q16.16-Festkomma-Arithmetik auf {@code int} ({@code #5023}): 16 Vorkomma- und 16 Nachkommabits. Alle Operationen
 * sind reine Ganzzahl-Arithmetik und damit auf jeder JVM und Plattform bitidentisch; Überläufe der Zwischenwerte
 * werden über {@code long} vermieden, Ergebnisse werden in den {@code int}-Bereich gesättigt.
 */
public final class FixedPoint {

    /** Anzahl der Nachkommabits. */
    public static final int FRACTION_BITS = 16;

    /** Der Wert 1,0 im Q16.16-Format. */
    public static final int ONE = 1 << FRACTION_BITS;

    /** Der Wert 0,5 im Q16.16-Format. */
    public static final int HALF = ONE >> 1;

    private FixedPoint() {
    }

    /**
     * Wandelt eine Ganzzahl in Q16.16 um (gesättigt).
     *
     * @param value Ganzzahl
     * @return Festkommawert
     */
    public static int fromInt(int value) {
        return saturate((long) value << FRACTION_BITS);
    }

    /**
     * Wandelt einen Bruch {@code numerator / denominator} exakt gerundet (zur Null hin) in Q16.16 um.
     *
     * @param numerator   Zähler
     * @param denominator Nenner (ungleich 0)
     * @return Festkommawert
     * @throws ArithmeticException bei Nenner 0
     */
    public static int ratio(int numerator, int denominator) {
        if (denominator == 0) {
            throw new ArithmeticException("Nenner 0");
        }
        return saturate(((long) numerator << FRACTION_BITS) / denominator);
    }

    /**
     * Ganzzahliger Anteil (Abrunden Richtung minus unendlich).
     *
     * @param fixed Festkommawert
     * @return ganzzahliger Anteil
     */
    public static int toIntFloor(int fixed) {
        return fixed >> FRACTION_BITS;
    }

    /**
     * Nur zur Anzeige: Umrechnung nach {@code double} (nicht in der Simulation verwenden).
     *
     * @param fixed Festkommawert
     * @return Näherungswert
     */
    public static double toDouble(int fixed) {
        return fixed / (double) ONE;
    }

    /**
     * Gesättigte Addition.
     *
     * @param a Summand
     * @param b Summand
     * @return {@code a + b}
     */
    public static int add(int a, int b) {
        return saturate((long) a + b);
    }

    /**
     * Gesättigte Subtraktion.
     *
     * @param a Minuend
     * @param b Subtrahend
     * @return {@code a - b}
     */
    public static int sub(int a, int b) {
        return saturate((long) a - b);
    }

    /**
     * Multiplikation mit Rundung zur Null hin (gesättigt).
     *
     * @param a Faktor
     * @param b Faktor
     * @return {@code a * b}
     */
    public static int mul(int a, int b) {
        return saturate(((long) a * b) / ONE);
    }

    /**
     * Division mit Rundung zur Null hin (gesättigt).
     *
     * @param a Dividend
     * @param b Divisor (ungleich 0)
     * @return {@code a / b}
     * @throws ArithmeticException bei Divisor 0
     */
    public static int div(int a, int b) {
        if (b == 0) {
            throw new ArithmeticException("Division durch 0");
        }
        return saturate(((long) a << FRACTION_BITS) / b);
    }

    /**
     * Quadratwurzel per ganzzahligem Newton-Verfahren (abgerundet); negative Eingaben liefern 0.
     *
     * @param a Festkommawert
     * @return {@code sqrt(a)}
     */
    public static int sqrt(int a) {
        if (a <= 0) {
            return 0;
        }
        long n = (long) a << FRACTION_BITS;
        long x = 1L << ((64 - Long.numberOfLeadingZeros(n) + 1) / 2);
        while (true) {
            long y = (x + n / x) >>> 1;
            if (y >= x) {
                return (int) x;
            }
            x = y;
        }
    }

    /**
     * Begrenzt einen Wert auf {@code [min, max]}.
     *
     * @param value Wert
     * @param min   Untergrenze
     * @param max   Obergrenze
     * @return begrenzter Wert
     */
    public static int clamp(int value, int min, int max) {
        return value < min ? min : Math.min(value, max);
    }

    private static int saturate(long value) {
        if (value > Integer.MAX_VALUE) {
            return Integer.MAX_VALUE;
        }
        if (value < Integer.MIN_VALUE) {
            return Integer.MIN_VALUE;
        }
        return (int) value;
    }
}

package de.swfdtf.math;

import java.math.BigInteger;

/**
 * Q32.32-Festkomma-Arithmetik auf {@code long} mit Sättigung ({@code #1098}).
 *
 * <p>Die Multiplikation nutzt das volle 128-Bit-Produkt ({@link Math#multiplyHigh(long, long)}), die Wurzel ist der
 * exakte Ganzzahl-Floor über {@link BigInteger#sqrt()}. Trigonometrie ist für Q32.32 nicht implementiert; dafür
 * steht {@link Fixed32} bereit.</p>
 */
public final class Fixed64 {

    /** Anzahl Nachkommabits. */
    public static final int FRAC_BITS = 32;
    /** Rohwert der Zahl 1.0. */
    public static final long ONE = 1L << FRAC_BITS;

    private Fixed64() {
    }

    /**
     * Wandelt eine Ganzzahl in Q32.32 um (gesättigt).
     *
     * @param value Ganzzahl
     * @return Rohwert
     */
    public static long fromLong(long value) {
        int shift = FRAC_BITS;
        if (value > (Long.MAX_VALUE >> shift)) {
            return Long.MAX_VALUE;
        }
        if (value < (Long.MIN_VALUE >> shift)) {
            return Long.MIN_VALUE;
        }
        return value << shift;
    }

    /**
     * Wandelt einen {@code double} in Q32.32 um (gerundet, gesättigt).
     *
     * @param value Wert
     * @return Rohwert
     */
    public static long fromDouble(double value) {
        double scaled = value * ONE;
        if (scaled >= Long.MAX_VALUE) {
            return Long.MAX_VALUE;
        }
        if (scaled <= Long.MIN_VALUE) {
            return Long.MIN_VALUE;
        }
        return Math.round(scaled);
    }

    /**
     * Wandelt einen Rohwert in {@code double}.
     *
     * @param raw Rohwert
     * @return Zahlenwert
     */
    public static double toDouble(long raw) {
        return raw / (double) ONE;
    }

    /**
     * Addition mit Sättigung.
     *
     * @param a erster Rohwert
     * @param b zweiter Rohwert
     * @return Summe als Rohwert
     */
    public static long add(long a, long b) {
        long r = a + b;
        if (((a ^ r) & (b ^ r)) < 0) {
            return a < 0 ? Long.MIN_VALUE : Long.MAX_VALUE;
        }
        return r;
    }

    /**
     * Multiplikation mit Sättigung (Abschneiden der Nachkommabits über das 128-Bit-Produkt).
     *
     * @param a erster Rohwert
     * @param b zweiter Rohwert
     * @return Produkt als Rohwert
     */
    public static long mul(long a, long b) {
        long hi = Math.multiplyHigh(a, b);
        long lo = a * b;
        long top = hi >> (FRAC_BITS - 1);
        if (top != 0 && top != -1) {
            return hi < 0 ? Long.MIN_VALUE : Long.MAX_VALUE;
        }
        return (hi << (64 - FRAC_BITS)) | (lo >>> FRAC_BITS);
    }

    /**
     * Quadratwurzel als Ganzzahl-Floor des exakten Ergebnisses.
     *
     * @param raw Rohwert (nicht negativ)
     * @return Rohwert von {@code sqrt(raw / 2^32)}
     * @throws IllegalArgumentException bei negativem Argument
     */
    public static long sqrt(long raw) {
        if (raw < 0) {
            throw new IllegalArgumentException("sqrt of negative value: " + raw);
        }
        return BigInteger.valueOf(raw).shiftLeft(FRAC_BITS).sqrt().longValueExact();
    }
}

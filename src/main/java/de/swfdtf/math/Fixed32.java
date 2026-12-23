package de.swfdtf.math;

/**
 * Q16.16-Festkomma-Arithmetik auf {@code int} mit Sättigung ({@code #1098}).
 *
 * <p>Trigonometrie {@link #sin(int)} und {@link #cos(int)} laufen als Ganzzahl-CORDIC in Q2.30 nach
 * Viertelkreis-Reduktion; die Konstanten werden mit {@link StrictMath} berechnet, daher auf allen Plattformen
 * bitidentisch. Genauigkeit: wenige ULP für {@code |x| ≲ 1000 rad}. {@link #sqrt(int)} liefert den Ganzzahl-Floor
 * der exakten Wurzel. Alle Werte sind Rohwerte {@code raw = round(x · 2^16)}.</p>
 */
public final class Fixed32 {

    /** Anzahl Nachkommabits. */
    public static final int FRAC_BITS = 16;
    /** Rohwert der Zahl 1.0. */
    public static final int ONE = 1 << FRAC_BITS;

    private static final int TRIG_BITS = 30;
    private static final long TRIG_ONE = 1L << TRIG_BITS;
    private static final int CORDIC_STEPS = 30;
    private static final long HALF_PI = Math.round(StrictMath.PI / 2.0 * TRIG_ONE);
    private static final long[] ATAN_TABLE = new long[CORDIC_STEPS];
    private static final long CORDIC_GAIN_INV;

    static {
        double gain = 1.0;
        for (int i = 0; i < CORDIC_STEPS; i++) {
            ATAN_TABLE[i] = Math.round(StrictMath.atan(StrictMath.scalb(1.0, -i)) * TRIG_ONE);
            gain *= StrictMath.sqrt(1.0 + StrictMath.scalb(1.0, -2 * i));
        }
        CORDIC_GAIN_INV = Math.round(TRIG_ONE / gain);
    }

    private Fixed32() {
    }

    /**
     * Wandelt eine Ganzzahl in Q16.16 um (gesättigt).
     *
     * @param value Ganzzahl
     * @return Rohwert
     */
    public static int fromInt(int value) {
        return saturate((long) value << FRAC_BITS);
    }

    /**
     * Wandelt einen {@code double} in Q16.16 um (gerundet, gesättigt).
     *
     * @param value Wert
     * @return Rohwert
     */
    public static int fromDouble(double value) {
        return saturate(Math.round(value * ONE));
    }

    /**
     * Wandelt einen Rohwert in {@code double}.
     *
     * @param raw Rohwert
     * @return Zahlenwert
     */
    public static double toDouble(int raw) {
        return raw / (double) ONE;
    }

    /**
     * Addition mit Sättigung.
     *
     * @param a erster Rohwert
     * @param b zweiter Rohwert
     * @return Summe als Rohwert
     */
    public static int add(int a, int b) {
        return saturate((long) a + b);
    }

    /**
     * Multiplikation mit Rundung und Sättigung.
     *
     * @param a erster Rohwert
     * @param b zweiter Rohwert
     * @return Produkt als Rohwert
     */
    public static int mul(int a, int b) {
        return saturate(((long) a * b + (ONE >> 1)) >> FRAC_BITS);
    }

    /**
     * Quadratwurzel als Ganzzahl-Floor des exakten Ergebnisses.
     *
     * @param raw Rohwert (nicht negativ)
     * @return Rohwert von {@code sqrt(raw / 2^16)}
     * @throws IllegalArgumentException bei negativem Argument
     */
    public static int sqrt(int raw) {
        if (raw < 0) {
            throw new IllegalArgumentException("sqrt of negative value: " + raw);
        }
        long n = (long) raw << FRAC_BITS;
        long x = (long) Math.sqrt((double) n);
        while (x * x > n) {
            x--;
        }
        while ((x + 1) * (x + 1) <= n) {
            x++;
        }
        return (int) x;
    }

    /**
     * Sinus eines Winkels in Radiant.
     *
     * @param angleRaw Winkel als Q16.16-Rohwert
     * @return Sinus als Rohwert
     */
    public static int sin(int angleRaw) {
        return trig(angleRaw, false);
    }

    /**
     * Kosinus eines Winkels in Radiant.
     *
     * @param angleRaw Winkel als Q16.16-Rohwert
     * @return Kosinus als Rohwert
     */
    public static int cos(int angleRaw) {
        return trig(angleRaw, true);
    }

    private static int trig(int angleRaw, boolean cosine) {
        long a = (long) angleRaw << (TRIG_BITS - FRAC_BITS);
        long quadrant = Math.floorDiv(a + HALF_PI / 2, HALF_PI);
        long r = a - quadrant * HALF_PI;
        long[] sc = cordic(r);
        long sinR = sc[0];
        long cosR = sc[1];
        long value;
        switch ((int) Math.floorMod(quadrant, 4L)) {
            case 0 -> value = cosine ? cosR : sinR;
            case 1 -> value = cosine ? -sinR : cosR;
            case 2 -> value = cosine ? -cosR : -sinR;
            default -> value = cosine ? sinR : -cosR;
        }
        return saturate((value + (1L << (TRIG_BITS - FRAC_BITS - 1))) >> (TRIG_BITS - FRAC_BITS));
    }

    /** CORDIC-Rotation für {@code |z| ≤ π/4}; liefert {@code {sin, cos}} in Q2.30. */
    private static long[] cordic(long zInit) {
        long x = CORDIC_GAIN_INV;
        long y = 0L;
        long z = zInit;
        for (int i = 0; i < CORDIC_STEPS; i++) {
            long xs = x >> i;
            long ys = y >> i;
            if (z >= 0) {
                x -= ys;
                y += xs;
                z -= ATAN_TABLE[i];
            } else {
                x += ys;
                y -= xs;
                z += ATAN_TABLE[i];
            }
        }
        return new long[] {y, x};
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

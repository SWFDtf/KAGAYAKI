package de.swfdtf.math;

/**
 * Halton- und Sobol-Quasizufallsfolgen in 2D ({@code #1194}).
 *
 * <p>Halton: Radikalinverse zu den Basen 2 und 3. Sobol: Gray-Code-Konstruktion mit Richtungszahlen der
 * Dimensionen 1 (Van-der-Corput) und 2 (Primitivpolynom {@code x + 1}, {@code m_k = 3·m_(k−1)} über GF(2)).
 * Beide Folgen sind deterministisch und besitzen geringere Diskrepanz als Pseudozufallszahlen.</p>
 */
public final class LowDiscrepancy2D {

    private static final int BITS = 32;
    private static final long MASK = 0xFFFFFFFFL;
    private static final long[] DIR_1 = new long[BITS];
    private static final long[] DIR_2 = new long[BITS];

    static {
        long m = 1;
        for (int k = 0; k < BITS; k++) {
            DIR_1[k] = (1L << (BITS - 1 - k)) & MASK;
            if (k == 0) {
                m = 1;
            } else {
                m = (2 * m) ^ m;
            }
            DIR_2[k] = (m << (BITS - 1 - k)) & MASK;
        }
    }

    private LowDiscrepancy2D() {
    }

    /**
     * Radikalinverse von {@code index} zur Basis {@code base}.
     *
     * @param index Index ≥ 0 (der Wert 0 ergibt 0)
     * @param base  Basis ≥ 2
     * @return Halton-Wert in {@code [0, 1)}
     * @throws IllegalArgumentException bei Basis unter 2 oder negativem Index
     */
    public static double halton(long index, int base) {
        if (base < 2 || index < 0) {
            throw new IllegalArgumentException("base must be >= 2 and index non-negative");
        }
        double f = 1.0;
        double r = 0.0;
        long i = index;
        while (i > 0) {
            f /= base;
            r += f * (i % base);
            i /= base;
        }
        return r;
    }

    /**
     * Halton-Punkt {@code (Basis 2, Basis 3)} zum Index.
     *
     * @param index Index ≥ 0
     * @return {@code {x, y}}
     */
    public static double[] halton2d(long index) {
        return new double[] {halton(index, 2), halton(index, 3)};
    }

    /**
     * Sobol-Punkt in 2D mit Gray-Code-Konstruktion.
     *
     * @param index Index ≥ 0
     * @return {@code {x, y}} in {@code [0, 1)}
     * @throws IllegalArgumentException bei negativem Index
     */
    public static double[] sobol2d(long index) {
        if (index < 0) {
            throw new IllegalArgumentException("index must be non-negative");
        }
        long gray = index ^ (index >>> 1);
        long x = 0;
        long y = 0;
        for (int k = 0; k < BITS; k++) {
            if (((gray >>> k) & 1L) != 0L) {
                x ^= DIR_1[k];
                y ^= DIR_2[k];
            }
        }
        return new double[] {x / 4294967296.0, y / 4294967296.0};
    }
}

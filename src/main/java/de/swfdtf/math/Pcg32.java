package de.swfdtf.math;

/**
 * PCG32-Generator (PCG-XSH-RR 64/32 nach O'Neill, {@code #4426}): 64-Bit-LCG-Zustand mit ungeradem Strominkrement,
 * Ausgabe per Xorshift-High und datenabhängiger Rotation. Unterschiedliche Inkremente liefern unabhängige Ströme.
 */
public final class Pcg32 {

    private static final long MULTIPLIER = 6364136223846793005L;

    private long state;
    private final long increment;

    /**
     * Erzeugt einen Generator nach der Referenz-Initialisierung {@code pcg32_srandom_r}.
     *
     * @param seed     Startwert
     * @param streamId Strom-Kennung (wird zu einem ungeraden Inkrement)
     */
    public Pcg32(long seed, long streamId) {
        this.increment = (streamId << 1) | 1L;
        this.state = 0L;
        nextInt();
        this.state += seed;
        nextInt();
    }

    /**
     * Liefert die nächsten 32 Zufallsbits.
     *
     * @return Zufallswert
     */
    public int nextInt() {
        long old = state;
        state = old * MULTIPLIER + increment;
        int xorShifted = (int) (((old >>> 18) ^ old) >>> 27);
        int rot = (int) (old >>> 59);
        return Integer.rotateRight(xorShifted, rot);
    }

    /**
     * Liefert einen unverzerrten Wert in {@code [0, bound)} (Lemire-Verfahren mit Ablehnung).
     *
     * @param bound obere Grenze (exklusiv, &gt; 0)
     * @return Zufallswert
     */
    public int nextInt(int bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("bound must be positive");
        }
        long m = (nextInt() & 0xFFFFFFFFL) * bound;
        long low = m & 0xFFFFFFFFL;
        if (low < bound) {
            long threshold = (0x1_0000_0000L - bound) % bound;
            while (low < threshold) {
                m = (nextInt() & 0xFFFFFFFFL) * bound;
                low = m & 0xFFFFFFFFL;
            }
        }
        return (int) (m >>> 32);
    }

    /**
     * Liefert einen gleichverteilten Wert in {@code [0, 1)} mit 24 Bit Auflösung.
     *
     * @return Zufallswert
     */
    public float nextFloat() {
        return (nextInt() >>> 8) * 0x1.0p-24f;
    }
}

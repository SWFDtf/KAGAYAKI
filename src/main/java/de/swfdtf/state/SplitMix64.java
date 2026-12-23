package de.swfdtf.state;

/**
 * SplitMix64-Generator ({@code #1161}); dient als Seed-Expansion für {@link Xoroshiro128PlusPlus}. Nicht
 * kryptografisch.
 */
public final class SplitMix64 {

    private static final long GOLDEN_GAMMA = 0x9E3779B97F4A7C15L;

    private long state;

    /**
     * Erstellt den Generator mit einem Startwert.
     *
     * @param seed Startwert
     */
    public SplitMix64(long seed) {
        this.state = seed;
    }

    /**
     * Liefert die nächste 64-Bit-Zahl.
     *
     * @return pseudozufällige Zahl
     */
    public long nextLong() {
        long z = (state += GOLDEN_GAMMA);
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}

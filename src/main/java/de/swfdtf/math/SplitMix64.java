package de.swfdtf.math;

/**
 * SplitMix64-Generator (Steele/Lea/Flood, {@code #4426}): ein {@code long}-Zustand, der pro Zug um das goldene
 * Gamma wächst und über den bijektiven Finalisierer {@link #mix64(long)} gemischt wird. Bitgenau auf jeder Plattform,
 * allokationsfrei und Basis aller Seed-Ableitungen der Engine.
 */
public final class SplitMix64 {

    /** Goldenes Gamma {@code 0x9E3779B97F4A7C15}. */
    public static final long GOLDEN_GAMMA = 0x9E3779B97F4A7C15L;

    private long state;

    /**
     * Erzeugt einen Generator.
     *
     * @param seed Startzustand
     */
    public SplitMix64(long seed) {
        this.state = seed;
    }

    /**
     * SplitMix64-Finalisierer (bijektive 64-Bit-Mischfunktion, Variante 13 nach Stafford).
     *
     * @param z Eingabe
     * @return gemischter Wert
     */
    public static long mix64(long z) {
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }

    /**
     * Liefert den nächsten 64-Bit-Wert.
     *
     * @return Zufallswert
     */
    public long nextLong() {
        state += GOLDEN_GAMMA;
        return mix64(state);
    }

    /**
     * Aktueller Zustand (zum Speichern).
     *
     * @return Zustand
     */
    public long state() {
        return state;
    }
}

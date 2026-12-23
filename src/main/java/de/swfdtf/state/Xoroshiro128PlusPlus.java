package de.swfdtf.state;

/**
 * Xoroshiro128++-Generator ({@code #1161}) mit 128 Bit Zustand. Nicht kryptografisch; der Zustand darf nicht
 * vollständig null sein.
 */
public final class Xoroshiro128PlusPlus {

    private long s0;
    private long s1;

    /**
     * Erstellt den Generator aus zwei Zustandsworten.
     *
     * @param s0 erstes Zustandswort
     * @param s1 zweites Zustandswort (nicht zugleich null mit {@code s0})
     * @throws IllegalArgumentException wenn beide Worte null sind
     */
    public Xoroshiro128PlusPlus(long s0, long s1) {
        if (s0 == 0 && s1 == 0) {
            throw new IllegalArgumentException("Zustand darf nicht vollständig null sein");
        }
        this.s0 = s0;
        this.s1 = s1;
    }

    /**
     * Liefert die nächste 64-Bit-Zahl.
     *
     * @return pseudozufällige Zahl
     */
    public long nextLong() {
        long result = Long.rotateLeft(s0 + s1, 17) + s0;
        s1 ^= s0;
        s0 = Long.rotateLeft(s0, 49) ^ s1 ^ (s1 << 21);
        s1 = Long.rotateLeft(s1, 28);
        return result;
    }

    /**
     * Liefert eine Zahl in {@code [0, 1)}.
     *
     * @return Gleitkommazahl
     */
    public double nextDouble() {
        return (nextLong() >>> 11) * 0x1.0p-53;
    }

    /**
     * Liefert eine Ganzzahl in {@code [0, bound)} per Modulo-Reduktion (mit geringer Verzerrung bei großen Grenzen).
     *
     * @param bound obere Grenze (exklusiv, positiv)
     * @return Ganzzahl
     * @throws IllegalArgumentException bei nicht positiver Grenze
     */
    public int nextInt(int bound) {
        if (bound <= 0) {
            throw new IllegalArgumentException("bound muss positiv sein");
        }
        return (int) ((nextLong() >>> 33) % bound);
    }
}

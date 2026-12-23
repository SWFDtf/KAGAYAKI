package de.swfdtf.web.sub.de.swfdtf.core;

/** Web-Ersatz für {@code de.swfdtf.core.WideMath}: die oberen 64 Bit aus 32-Bit-Hälften. */
public final class WideMath {

    private WideMath() {
    }

    /**
     * Obere 64 Bit des vorzeichenlosen Produkts.
     *
     * @param a Faktor
     * @param b Faktor
     * @return obere Hälfte
     */
    public static long unsignedHigh(long a, long b) {
        long aLo = a & 0xFFFF_FFFFL;
        long aHi = a >>> 32;
        long bLo = b & 0xFFFF_FFFFL;
        long bHi = b >>> 32;
        long mid = aHi * bLo + (aLo * bLo >>> 32);
        long cross = aLo * bHi + (mid & 0xFFFF_FFFFL);
        return aHi * bHi + (mid >>> 32) + (cross >>> 32);
    }
}

package de.swfdtf.core;

/**
 * 128-Bit-Hilfsrechnung für {@link Xxh3}. Eigene Klasse, weil der TeaVM-Klassenbibliothek
 * {@code Math.unsignedMultiplyHigh} fehlt: der Web-Build ersetzt nur sie ({@code #5079}).
 */
final class WideMath {

    private WideMath() {
    }

    static long unsignedHigh(long a, long b) {
        return Math.unsignedMultiplyHigh(a, b);
    }
}

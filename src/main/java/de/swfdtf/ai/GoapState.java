package de.swfdtf.ai;

import java.util.Arrays;

/**
 * Teilweise belegter GOAP-Weltzustand über beliebig viele Bits ({@code #4425}): eine Maske der belegten Bits und
 * deren Werte, jeweils als {@code long}-Wörter (ein Wort = 64-Bit-Fastpath, mehr Wörter = erweiterbares BitSet).
 * Dient als Startzustand, Ziel, Vorbedingung und Effekt.
 */
public final class GoapState {

    private long[] mask;
    private long[] values;

    /**
     * Erzeugt einen leeren Zustand.
     */
    public GoapState() {
        this.mask = new long[1];
        this.values = new long[1];
    }

    /**
     * Belegt ein Bit.
     *
     * @param bit   Bitindex (&gt;= 0)
     * @param value Wert
     * @return dieser Zustand
     */
    public GoapState set(int bit, boolean value) {
        if (bit < 0) {
            throw new IllegalArgumentException("bit must be >= 0");
        }
        int word = bit >>> 6;
        if (word >= mask.length) {
            mask = Arrays.copyOf(mask, word + 1);
            values = Arrays.copyOf(values, word + 1);
        }
        long b = 1L << (bit & 63);
        mask[word] |= b;
        if (value) {
            values[word] |= b;
        } else {
            values[word] &= ~b;
        }
        return this;
    }

    /**
     * Prüft, ob ein Bit belegt ist.
     *
     * @param bit Bitindex
     * @return {@code true}, wenn belegt
     */
    public boolean isSet(int bit) {
        int word = bit >>> 6;
        return word < mask.length && (mask[word] & (1L << (bit & 63))) != 0;
    }

    /**
     * Wert eines Bits ({@code false}, wenn unbelegt).
     *
     * @param bit Bitindex
     * @return Wert
     */
    public boolean get(int bit) {
        int word = bit >>> 6;
        return word < values.length && (values[word] & (1L << (bit & 63))) != 0;
    }

    /**
     * Anzahl der Maskenwörter.
     *
     * @return Wortanzahl
     */
    public int words() {
        return mask.length;
    }

    long[] mask(int words) {
        return Arrays.copyOf(mask, words);
    }

    long[] values(int words) {
        return Arrays.copyOf(values, words);
    }
}

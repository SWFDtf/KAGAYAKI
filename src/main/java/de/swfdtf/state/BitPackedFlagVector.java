package de.swfdtf.state;

/** Bank of story flags packed into 64-bit words ({@code #2254}). Not thread-safe. */
public final class BitPackedFlagVector {

    private final long[] words;
    private final int size;

    /**
     * Creates a cleared bank.
     *
     * @param size number of flags
     */
    public BitPackedFlagVector(int size) {
        if (size < 0) {
            throw new IllegalArgumentException("size must be >= 0");
        }
        this.size = size;
        this.words = new long[(size + 63) >>> 6];
    }

    /**
     * Sets or clears a flag.
     *
     * @param index flag index
     * @param value new value
     */
    public void set(int index, boolean value) {
        check(index);
        if (value) {
            words[index >>> 6] |= 1L << index;
        } else {
            words[index >>> 6] &= ~(1L << index);
        }
    }

    /**
     * Reads a flag.
     *
     * @param index flag index
     * @return its value
     */
    public boolean get(int index) {
        check(index);
        return (words[index >>> 6] & (1L << index)) != 0;
    }

    /**
     * Counts the set flags.
     *
     * @return number of set flags
     */
    public int cardinality() {
        int count = 0;
        for (long word : words) {
            count += Long.bitCount(word);
        }
        return count;
    }

    /**
     * Number of flags.
     *
     * @return size
     */
    public int size() {
        return size;
    }

    /**
     * Packed words for serialization.
     *
     * @return copy
     */
    public long[] toWords() {
        return words.clone();
    }

    private void check(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException(index);
        }
    }
}

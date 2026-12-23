package de.swfdtf.core;

import java.util.Arrays;

/**
 * Stabiler LSD-Radix-Sort für vorzeichenlose 64-Bit-Schlüssel mit Nutzlast ({@code #1751}).
 *
 * <p>Die Sortierung läuft über acht Byte-Pässe, niederwertigstes Byte zuerst, und ist damit unsigniert aufsteigend
 * ({@link Long#compareUnsigned(long, long)}). Pässe, bei denen alle Schlüssel dasselbe Byte haben, werden
 * übersprungen. Alle Puffer werden im Konstruktor angelegt, {@link #sort(long[], int[], int)} allokiert nichts.</p>
 *
 * <p>Nicht thread-sicher; eine Instanz pro Render-Thread.</p>
 */
public final class RadixSorter {

    private static final int BUCKETS = 256;
    private static final int PASSES = 8;

    private final long[] scratchKeys;
    private final int[] scratchPayload;
    private final int[] histogram = new int[BUCKETS];
    private final int[] offsets = new int[BUCKETS];

    /**
     * Erzeugt einen Sorter mit vorallokierten Puffern.
     *
     * @param capacity größte Anzahl Schlüssel, die {@link #sort(long[], int[], int)} verarbeitet
     * @throws IllegalArgumentException wenn {@code capacity} negativ ist
     */
    public RadixSorter(int capacity) {
        if (capacity < 0) {
            throw new IllegalArgumentException("capacity must be >= 0");
        }
        scratchKeys = new long[capacity];
        scratchPayload = new int[capacity];
    }

    /**
     * Sortiert die ersten {@code count} Schlüssel aufsteigend (unsigniert) und ordnet die Nutzlast mit.
     *
     * @param keys    Schlüssel, werden in place sortiert
     * @param payload Nutzlast je Schlüssel, wird mitsortiert
     * @param count   Anzahl zu sortierender Einträge
     * @throws NullPointerException      wenn ein Array {@code null} ist
     * @throws IllegalArgumentException  wenn {@code count} außerhalb der Arrays oder der Kapazität liegt
     */
    public void sort(long[] keys, int[] payload, int count) {
        if (count < 0 || count > keys.length || count > payload.length || count > scratchKeys.length) {
            throw new IllegalArgumentException("count " + count + " outside arrays and capacity");
        }
        long[] srcKeys = keys;
        int[] srcPayload = payload;
        long[] dstKeys = scratchKeys;
        int[] dstPayload = scratchPayload;
        for (int pass = 0; pass < PASSES; pass++) {
            int shift = pass * 8;
            Arrays.fill(histogram, 0);
            for (int i = 0; i < count; i++) {
                histogram[(int) (srcKeys[i] >>> shift) & 0xFF]++;
            }
            if (allInOneBucket(count)) {
                continue;
            }
            int sum = 0;
            for (int b = 0; b < BUCKETS; b++) {
                offsets[b] = sum;
                sum += histogram[b];
            }
            for (int i = 0; i < count; i++) {
                int bucket = (int) (srcKeys[i] >>> shift) & 0xFF;
                int target = offsets[bucket]++;
                dstKeys[target] = srcKeys[i];
                dstPayload[target] = srcPayload[i];
            }
            long[] tmpKeys = srcKeys;
            srcKeys = dstKeys;
            dstKeys = tmpKeys;
            int[] tmpPayload = srcPayload;
            srcPayload = dstPayload;
            dstPayload = tmpPayload;
        }
        if (srcKeys != keys) {
            System.arraycopy(srcKeys, 0, keys, 0, count);
            System.arraycopy(srcPayload, 0, payload, 0, count);
        }
    }

    /**
     * Prüft, ob alle Einträge des aktuellen Pass in einem einzigen Bucket liegen (dann ist der Pass überflüssig).
     *
     * @param count Anzahl Einträge
     * @return {@code true}, wenn der Pass übersprungen werden darf
     */
    private boolean allInOneBucket(int count) {
        for (int b = 0; b < BUCKETS; b++) {
            if (histogram[b] == count) {
                return true;
            }
        }
        return false;
    }
}

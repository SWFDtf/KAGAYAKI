package de.swfdtf.state;

import java.util.Arrays;

/**
 * BLAKE2b nach RFC 7693 (ohne Schlüssel, Ausgabelänge 1–64 Bytes) in reinem Java; Basis-Hash von {@link Argon2id}
 * ({@code #2240}).
 */
public final class Blake2b {

    /** Maximale Ausgabelänge in Bytes. */
    public static final int MAX_DIGEST_LENGTH = 64;

    private static final int BLOCK = 128;

    private static final long[] IV = {
        0x6a09e667f3bcc908L, 0xbb67ae8584caa73bL, 0x3c6ef372fe94f82bL, 0xa54ff53a5f1d36f1L,
        0x510e527fade682d1L, 0x9b05688c2b3e6c1fL, 0x1f83d9abfb41bd6bL, 0x5be0cd19137e2179L
    };

    private static final int[][] SIGMA = {
        {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13, 14, 15},
        {14, 10, 4, 8, 9, 15, 13, 6, 1, 12, 0, 2, 11, 7, 5, 3},
        {11, 8, 12, 0, 5, 2, 15, 13, 10, 14, 3, 6, 7, 1, 9, 4},
        {7, 9, 3, 1, 13, 12, 11, 14, 2, 6, 5, 10, 4, 0, 15, 8},
        {9, 0, 5, 7, 2, 4, 10, 15, 14, 1, 11, 12, 6, 8, 3, 13},
        {2, 12, 6, 10, 0, 11, 8, 3, 4, 13, 7, 5, 15, 14, 1, 9},
        {12, 5, 1, 15, 14, 13, 4, 10, 0, 7, 6, 3, 9, 2, 8, 11},
        {13, 11, 7, 14, 12, 1, 3, 9, 5, 0, 15, 4, 8, 6, 2, 10},
        {6, 15, 14, 9, 11, 3, 0, 8, 12, 2, 13, 7, 1, 4, 10, 5},
        {10, 2, 8, 4, 7, 6, 1, 5, 15, 11, 9, 14, 3, 12, 13, 0}
    };

    private final long[] h = new long[8];
    private final long[] m = new long[16];
    private final long[] v = new long[16];
    private final byte[] buffer = new byte[BLOCK];
    private final int digestLength;
    private int bufferLength;
    private long counter;

    /**
     * Erzeugt einen inkrementellen BLAKE2b-Hasher.
     *
     * @param digestLength Ausgabelänge in Bytes (1–64)
     * @throws IllegalArgumentException bei ungültiger Länge
     */
    public Blake2b(int digestLength) {
        if (digestLength < 1 || digestLength > MAX_DIGEST_LENGTH) {
            throw new IllegalArgumentException("digestLength must be 1..64: " + digestLength);
        }
        this.digestLength = digestLength;
        System.arraycopy(IV, 0, h, 0, 8);
        h[0] ^= 0x01010000L ^ digestLength;
    }

    /**
     * Einmal-Hash.
     *
     * @param digestLength Ausgabelänge in Bytes (1–64)
     * @param data         Eingabe
     * @return Digest
     */
    public static byte[] hash(int digestLength, byte[] data) {
        Blake2b b = new Blake2b(digestLength);
        b.update(data, 0, data.length);
        return b.digest();
    }

    /**
     * Fügt Daten hinzu.
     *
     * @param data   Quelle
     * @param offset Startindex
     * @param length Anzahl Bytes
     * @return dieser Hasher
     */
    public Blake2b update(byte[] data, int offset, int length) {
        int pos = offset;
        int remaining = length;
        while (remaining > 0) {
            if (bufferLength == BLOCK) {
                counter += BLOCK;
                compress(buffer, 0, false);
                bufferLength = 0;
            }
            int take = Math.min(BLOCK - bufferLength, remaining);
            System.arraycopy(data, pos, buffer, bufferLength, take);
            bufferLength += take;
            pos += take;
            remaining -= take;
        }
        return this;
    }

    /**
     * Fügt Daten hinzu.
     *
     * @param data Quelle
     * @return dieser Hasher
     */
    public Blake2b update(byte[] data) {
        return update(data, 0, data.length);
    }

    /**
     * Fügt einen 32-Bit-Wert in Little Endian hinzu.
     *
     * @param value Wert
     * @return dieser Hasher
     */
    public Blake2b updateLe32(int value) {
        return update(new byte[] {(byte) value, (byte) (value >>> 8), (byte) (value >>> 16), (byte) (value >>> 24)});
    }

    /**
     * Schließt den Hash ab; der Hasher ist danach nicht mehr verwendbar.
     *
     * @return Digest der konfigurierten Länge
     */
    public byte[] digest() {
        counter += bufferLength;
        Arrays.fill(buffer, bufferLength, BLOCK, (byte) 0);
        compress(buffer, 0, true);
        byte[] out = new byte[MAX_DIGEST_LENGTH];
        for (int i = 0; i < 8; i++) {
            for (int b = 0; b < 8; b++) {
                out[i * 8 + b] = (byte) (h[i] >>> (8 * b));
            }
        }
        return digestLength == MAX_DIGEST_LENGTH ? out : Arrays.copyOf(out, digestLength);
    }

    private void compress(byte[] block, int offset, boolean last) {
        for (int i = 0; i < 16; i++) {
            long w = 0;
            for (int b = 7; b >= 0; b--) {
                w = (w << 8) | (block[offset + i * 8 + b] & 0xFFL);
            }
            m[i] = w;
        }
        System.arraycopy(h, 0, v, 0, 8);
        System.arraycopy(IV, 0, v, 8, 8);
        v[12] ^= counter;
        if (last) {
            v[14] = ~v[14];
        }
        for (int r = 0; r < 12; r++) {
            int[] s = SIGMA[r % 10];
            mix(0, 4, 8, 12, m[s[0]], m[s[1]]);
            mix(1, 5, 9, 13, m[s[2]], m[s[3]]);
            mix(2, 6, 10, 14, m[s[4]], m[s[5]]);
            mix(3, 7, 11, 15, m[s[6]], m[s[7]]);
            mix(0, 5, 10, 15, m[s[8]], m[s[9]]);
            mix(1, 6, 11, 12, m[s[10]], m[s[11]]);
            mix(2, 7, 8, 13, m[s[12]], m[s[13]]);
            mix(3, 4, 9, 14, m[s[14]], m[s[15]]);
        }
        for (int i = 0; i < 8; i++) {
            h[i] ^= v[i] ^ v[i + 8];
        }
    }

    private void mix(int a, int b, int c, int d, long x, long y) {
        v[a] = v[a] + v[b] + x;
        v[d] = Long.rotateRight(v[d] ^ v[a], 32);
        v[c] = v[c] + v[d];
        v[b] = Long.rotateRight(v[b] ^ v[c], 24);
        v[a] = v[a] + v[b] + y;
        v[d] = Long.rotateRight(v[d] ^ v[a], 16);
        v[c] = v[c] + v[d];
        v[b] = Long.rotateRight(v[b] ^ v[c], 63);
    }
}

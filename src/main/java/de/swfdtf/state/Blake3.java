package de.swfdtf.state;

import java.util.Arrays;

/**
 * Reine Java-Implementierung der kryptografischen Hashfunktion {@code BLAKE3} (Standard-Hash-Modus,
 * 32-Byte-Ausgabe) als Inhaltsadresse des {@link MerkleTimelineDag} ({@code #2224}).
 *
 * <p>Folgt der Referenz-Implementierung (Chunks à 1024 Byte, Blöcke à 64 Byte, binärer Merkle-Baum mit
 * Chaining-Value-Stack). Instanzen sind nicht thread-sicher; für Einmal-Hashes {@link #hash(byte[])}
 * verwenden.</p>
 */
public final class Blake3 {

    /** Länge eines BLAKE3-Hashes in Byte. */
    public static final int HASH_LENGTH = 32;

    private static final int BLOCK_LEN = 64;
    private static final int CHUNK_LEN = 1024;
    private static final int CHUNK_START = 1;
    private static final int CHUNK_END = 2;
    private static final int PARENT = 4;
    private static final int ROOT = 8;

    private static final int[] IV = {
        0x6A09E667, 0xBB67AE85, 0x3C6EF372, 0xA54FF53A, 0x510E527F, 0x9B05688C, 0x1F83D9AB, 0x5BE0CD19,
    };
    private static final int[] MSG_PERMUTATION = {2, 6, 3, 10, 7, 0, 4, 13, 1, 11, 12, 5, 9, 14, 15, 8};

    private final int[][] cvStack = new int[54][];
    private int cvStackLen;
    private int[] chunkCv = IV.clone();
    private long chunkCounter;
    private final byte[] block = new byte[BLOCK_LEN];
    private int blockLen;
    private int blocksCompressed;

    /** Erzeugt einen neuen, leeren Hasher. */
    public Blake3() {
    }

    /**
     * Berechnet den 32-Byte-BLAKE3-Hash der Eingabe.
     *
     * @param input Eingabedaten
     * @return 32-Byte-Hash
     */
    public static byte[] hash(byte[] input) {
        Blake3 hasher = new Blake3();
        hasher.update(input, 0, input.length);
        return hasher.digest();
    }

    /**
     * Fügt Eingabedaten hinzu.
     *
     * @param input  Quelldaten
     * @param offset Startindex
     * @param length Anzahl Bytes
     * @return dieser Hasher
     */
    public Blake3 update(byte[] input, int offset, int length) {
        int pos = offset;
        int end = offset + length;
        while (pos < end) {
            if (chunkLength() == CHUNK_LEN) {
                int[] cv = finishChunkOutput().chainingValue();
                addChunkChainingValue(cv, chunkCounter + 1);
                chunkCounter++;
                chunkCv = IV.clone();
                blocksCompressed = 0;
                blockLen = 0;
            }
            if (blockLen == BLOCK_LEN) {
                int flags = blocksCompressed == 0 ? CHUNK_START : 0;
                compressInPlace(chunkCv, words(block), BLOCK_LEN, chunkCounter, flags);
                blocksCompressed++;
                blockLen = 0;
            }
            int want = Math.min(BLOCK_LEN - blockLen, CHUNK_LEN - chunkLength());
            int take = Math.min(want, end - pos);
            System.arraycopy(input, pos, block, blockLen, take);
            blockLen += take;
            pos += take;
        }
        return this;
    }

    /**
     * Liefert den 32-Byte-Hash aller bisher hinzugefügten Daten (der Hasher bleibt unverändert).
     *
     * @return 32-Byte-Hash
     */
    public byte[] digest() {
        Output output = finishChunkOutput();
        for (int i = cvStackLen - 1; i >= 0; i--) {
            output = parentOutput(cvStack[i], output.chainingValue());
        }
        int[] out = compress(output.inputCv, output.blockWords, output.blockLen, 0, output.flags | ROOT);
        byte[] result = new byte[HASH_LENGTH];
        for (int i = 0; i < 8; i++) {
            int w = out[i];
            result[4 * i] = (byte) w;
            result[4 * i + 1] = (byte) (w >>> 8);
            result[4 * i + 2] = (byte) (w >>> 16);
            result[4 * i + 3] = (byte) (w >>> 24);
        }
        return result;
    }

    private int chunkLength() {
        return BLOCK_LEN * blocksCompressed + blockLen;
    }

    private Output finishChunkOutput() {
        byte[] padded = Arrays.copyOf(block, BLOCK_LEN);
        Arrays.fill(padded, blockLen, BLOCK_LEN, (byte) 0);
        int flags = (blocksCompressed == 0 ? CHUNK_START : 0) | CHUNK_END;
        return new Output(chunkCv.clone(), words(padded), blockLen, chunkCounter, flags);
    }

    private void addChunkChainingValue(int[] newCv, long totalChunks) {
        int[] cv = newCv;
        long total = totalChunks;
        while ((total & 1L) == 0L) {
            cv = parentOutput(cvStack[--cvStackLen], cv).chainingValue();
            total >>= 1;
        }
        cvStack[cvStackLen++] = cv;
    }

    private static Output parentOutput(int[] left, int[] right) {
        int[] blockWords = new int[16];
        System.arraycopy(left, 0, blockWords, 0, 8);
        System.arraycopy(right, 0, blockWords, 8, 8);
        return new Output(IV.clone(), blockWords, BLOCK_LEN, 0, PARENT);
    }

    private static int[] words(byte[] b) {
        int[] w = new int[16];
        for (int i = 0; i < 16; i++) {
            w[i] = (b[4 * i] & 0xFF) | (b[4 * i + 1] & 0xFF) << 8 | (b[4 * i + 2] & 0xFF) << 16
                    | (b[4 * i + 3] & 0xFF) << 24;
        }
        return w;
    }

    private static void compressInPlace(int[] cv, int[] blockWords, int len, long counter, int flags) {
        int[] out = compress(cv, blockWords, len, counter, flags);
        System.arraycopy(out, 0, cv, 0, 8);
    }

    private static int[] compress(int[] cv, int[] blockWords, int len, long counter, int flags) {
        int[] s = {
            cv[0], cv[1], cv[2], cv[3], cv[4], cv[5], cv[6], cv[7],
            IV[0], IV[1], IV[2], IV[3], (int) counter, (int) (counter >>> 32), len, flags,
        };
        int[] m = blockWords.clone();
        for (int r = 0; r < 7; r++) {
            g(s, 0, 4, 8, 12, m[0], m[1]);
            g(s, 1, 5, 9, 13, m[2], m[3]);
            g(s, 2, 6, 10, 14, m[4], m[5]);
            g(s, 3, 7, 11, 15, m[6], m[7]);
            g(s, 0, 5, 10, 15, m[8], m[9]);
            g(s, 1, 6, 11, 12, m[10], m[11]);
            g(s, 2, 7, 8, 13, m[12], m[13]);
            g(s, 3, 4, 9, 14, m[14], m[15]);
            if (r < 6) {
                int[] p = new int[16];
                for (int i = 0; i < 16; i++) {
                    p[i] = m[MSG_PERMUTATION[i]];
                }
                m = p;
            }
        }
        for (int i = 0; i < 8; i++) {
            s[i] ^= s[i + 8];
            s[i + 8] ^= cv[i];
        }
        return s;
    }

    private static void g(int[] s, int a, int b, int c, int d, int mx, int my) {
        s[a] = s[a] + s[b] + mx;
        s[d] = Integer.rotateRight(s[d] ^ s[a], 16);
        s[c] = s[c] + s[d];
        s[b] = Integer.rotateRight(s[b] ^ s[c], 12);
        s[a] = s[a] + s[b] + my;
        s[d] = Integer.rotateRight(s[d] ^ s[a], 8);
        s[c] = s[c] + s[d];
        s[b] = Integer.rotateRight(s[b] ^ s[c], 7);
    }

    /** Zwischenergebnis eines Chunks oder Elternknotens vor der Root-Finalisierung. */
    private record Output(int[] inputCv, int[] blockWords, int blockLen, long counter, int flags) {

        int[] chainingValue() {
            return Arrays.copyOf(compress(inputCv, blockWords, blockLen, counter, flags), 8);
        }
    }
}

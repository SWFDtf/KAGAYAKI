package de.swfdtf.assets;

import java.io.ByteArrayOutputStream;

/**
 * Minimaler FLAC-Schreiber nur für Tests: Constant- und Fixed-Order-2-Subframes mit einer Rice-Partition,
 * wahlweise unabhängige Kanäle oder Mid/Side. Dient als Eingabe für den Decoder ohne externe Programme.
 */
final class FlacTestEncoder {

    private final ByteArrayOutputStream out = new ByteArrayOutputStream();
    private int buffer;
    private int filled;

    private FlacTestEncoder() {
    }

    /**
     * Kodiert 16-Bit-Samples.
     *
     * @param pcm je Kanal die Samples
     * @param rate Abtastrate
     * @param blockSize Blockgröße (mindestens 16)
     * @param midSide Mid/Side bei Stereo verwenden
     * @return FLAC-Datei
     */
    static byte[] encode(int[][] pcm, int rate, int blockSize, boolean midSide) {
        FlacTestEncoder e = new FlacTestEncoder();
        int channels = pcm.length;
        int total = pcm[0].length;
        e.write(0x664C6143L, 32);
        e.write(1, 1);
        e.write(0, 7);
        e.write(34, 24);
        e.write(blockSize, 16);
        e.write(blockSize, 16);
        e.write(0, 24);
        e.write(0, 24);
        e.write(rate, 20);
        e.write(channels - 1, 3);
        e.write(15, 5);
        e.write(total, 36);
        e.write(0, 64);
        e.write(0, 64);
        int frame = 0;
        for (int start = 0; start < total; start += blockSize, frame++) {
            int n = Math.min(blockSize, total - start);
            e.write(0x3FFE, 14);
            e.write(0, 2);
            e.write(7, 4);
            e.write(0, 4);
            boolean ms = midSide && channels == 2;
            e.write(ms ? 10 : channels - 1, 4);
            e.write(0, 3);
            e.write(0, 1);
            e.utf8(frame);
            e.write(n - 1, 16);
            e.write(0, 8);
            long[][] block = new long[channels][n];
            for (int c = 0; c < channels; c++) {
                for (int i = 0; i < n; i++) {
                    block[c][i] = pcm[c][start + i];
                }
            }
            if (ms) {
                long[] mid = new long[n];
                long[] side = new long[n];
                for (int i = 0; i < n; i++) {
                    mid[i] = (block[0][i] + block[1][i]) >> 1;
                    side[i] = block[0][i] - block[1][i];
                }
                e.subframe(mid, 16);
                e.subframe(side, 17);
            } else {
                for (int c = 0; c < channels; c++) {
                    e.subframe(block[c], 16);
                }
            }
            e.align();
            e.write(0, 16);
        }
        e.align();
        return e.out.toByteArray();
    }

    private void subframe(long[] x, int depth) {
        boolean constant = true;
        for (long v : x) {
            constant &= v == x[0];
        }
        write(0, 1);
        if (constant) {
            write(0, 6);
            write(0, 1);
            write(x[0], depth);
            return;
        }
        write(10, 6);
        write(0, 1);
        write(x[0], depth);
        write(x[1], depth);
        long[] residual = new long[x.length - 2];
        for (int i = 2; i < x.length; i++) {
            residual[i - 2] = x[i] - (2 * x[i - 1] - x[i - 2]);
        }
        int best = 0;
        long bestBits = Long.MAX_VALUE;
        for (int k = 0; k <= 14; k++) {
            long bits = 0;
            for (long r : residual) {
                bits += ((((r << 1) ^ (r >> 63)) >>> k) + 1 + k);
            }
            if (bits < bestBits) {
                bestBits = bits;
                best = k;
            }
        }
        write(0, 2);
        write(0, 4);
        write(best, 4);
        for (long r : residual) {
            long folded = (r << 1) ^ (r >> 63);
            long q = folded >>> best;
            for (long i = 0; i < q; i++) {
                write(0, 1);
            }
            write(1, 1);
            write(folded & ((1L << best) - 1), best);
        }
    }

    private void utf8(int value) {
        if (value < 0x80) {
            write(value, 8);
        } else if (value < 0x800) {
            write(0xC0 | (value >> 6), 8);
            write(0x80 | (value & 0x3F), 8);
        } else {
            write(0xE0 | (value >> 12), 8);
            write(0x80 | ((value >> 6) & 0x3F), 8);
            write(0x80 | (value & 0x3F), 8);
        }
    }

    private void write(long value, int bits) {
        for (int i = bits - 1; i >= 0; i--) {
            buffer = (buffer << 1) | (int) ((value >>> i) & 1);
            if (++filled == 8) {
                out.write(buffer);
                buffer = 0;
                filled = 0;
            }
        }
    }

    private void align() {
        while (filled != 0) {
            write(0, 1);
        }
    }
}

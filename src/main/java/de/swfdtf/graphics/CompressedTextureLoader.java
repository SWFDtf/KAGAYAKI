package de.swfdtf.graphics;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * KTX2-Container und BC7/BPTC-Blockkompression in reinem Java ({@code #1429}, Teilumsetzung).
 *
 * <p>Umfang: ein BC7-Encoder (Modus 6: ein Subset, 7-Bit-RGBA-Endpunkte mit P-Bit, 4-Bit-Indizes; Endpunkte per
 * Hauptachse und anschließender Kleinste-Quadrate-Verfeinerung), der passende Modus-6-Decoder,
 * ein KTX2-Schreiber (Mip-Kette, beliebiges {@code VkFormat}) und -Leser (erstes Level) ohne Supercompression sowie
 * die Metriken {@link #psnr(byte[], byte[])} und {@link #bc7Bytes(int, int)}. <strong>Nicht enthalten:</strong>
 * Basis-Universal-Transcodierung (ETC1S/UASTC), ASTC (siehe {@link AstcEncoder}), ETC2, Zstd-Supercompression sowie
 * die Decodierung fremder
 * BC7-Modi 0–5 und 7.</p>
 *
 * <p>Alle Methoden sind zustandslos und threadsicher.</p>
 */
public final class CompressedTextureLoader {

    /** {@code VK_FORMAT_BC7_UNORM_BLOCK}. */
    public static final int VK_FORMAT_BC7_UNORM_BLOCK = 145;

    /** {@code GL_COMPRESSED_RGBA_BPTC_UNORM_ARB}. */
    public static final int GL_COMPRESSED_RGBA_BPTC_UNORM = 0x8E8C;

    private static final byte[] KTX2_IDENTIFIER = {
        (byte) 0xAB, 'K', 'T', 'X', ' ', '2', '0', (byte) 0xBB, '\r', '\n', 0x1A, '\n'
    };
    private static final int KTX2_HEADER_BYTES = 80;
    private static final int BLOCK_BYTES = 16;
    private static final int[] WEIGHTS4 = {0, 4, 9, 13, 17, 21, 26, 30, 34, 38, 43, 47, 51, 55, 60, 64};

    private CompressedTextureLoader() {
    }

    /**
     * Ergebnis des Lesens einer KTX2-Datei.
     *
     * @param vkFormat Vulkan-Format der Nutzdaten
     * @param width Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param levelData Nutzdaten des ersten Mip-Levels
     */
    public record Ktx2Image(int vkFormat, int width, int height, byte[] levelData) {
    }

    /**
     * Liefert die Größe einer BC7-Textur ohne Mip-Kette.
     *
     * @param width Breite in Pixeln
     * @param height Höhe in Pixeln
     * @return Bytes ({@code ceil(w/4) * ceil(h/4) * 16})
     */
    public static long bc7Bytes(int width, int height) {
        return (long) ((width + 3) / 4) * ((height + 3) / 4) * BLOCK_BYTES;
    }

    /**
     * Komprimiert RGBA8 zu BC7 (Modus 6).
     *
     * @param width Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param rgba {@code width * height * 4} Bytes (R, G, B, A, Zeile 0 oben)
     * @return BC7-Blöcke, zeilenweise (Randblöcke werden durch Randpixel-Wiederholung aufgefüllt)
     * @throws IllegalArgumentException bei unpassender Puffergröße
     */
    public static byte[] encodeBc7(int width, int height, byte[] rgba) {
        Objects.requireNonNull(rgba, "rgba");
        if (width <= 0 || height <= 0 || rgba.length != width * height * 4) {
            throw new IllegalArgumentException("rgba muss width*height*4 Bytes haben");
        }
        int bw = (width + 3) / 4;
        int bh = (height + 3) / 4;
        byte[] out = new byte[bw * bh * BLOCK_BYTES];
        int[] px = new int[64];
        for (int by = 0; by < bh; by++) {
            for (int bx = 0; bx < bw; bx++) {
                for (int i = 0; i < 16; i++) {
                    int x = Math.min(width - 1, bx * 4 + (i & 3));
                    int y = Math.min(height - 1, by * 4 + (i >> 2));
                    for (int c = 0; c < 4; c++) {
                        px[i * 4 + c] = rgba[(y * width + x) * 4 + c] & 0xFF;
                    }
                }
                encodeBlock(px, out, (by * bw + bx) * BLOCK_BYTES);
            }
        }
        return out;
    }

    /**
     * Decodiert BC7-Blöcke im Modus 6 zu RGBA8.
     *
     * @param width Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param blocks BC7-Daten
     * @return {@code width * height * 4} Bytes
     * @throws IllegalArgumentException bei zu wenigen Daten oder einem anderen BC7-Modus als 6
     */
    public static byte[] decodeBc7(int width, int height, byte[] blocks) {
        int bw = (width + 3) / 4;
        int bh = (height + 3) / 4;
        if (blocks.length < bw * bh * BLOCK_BYTES) {
            throw new IllegalArgumentException("BC7-Daten zu kurz");
        }
        byte[] out = new byte[width * height * 4];
        for (int by = 0; by < bh; by++) {
            for (int bx = 0; bx < bw; bx++) {
                int base = (by * bw + bx) * BLOCK_BYTES;
                long lo = readLong(blocks, base);
                long hi = readLong(blocks, base + 8);
                if ((lo & 0x7F) != 0x40) {
                    throw new IllegalArgumentException("Nur BC7-Modus 6 wird decodiert");
                }
                int[] e = new int[8];
                int pos = 7;
                for (int i = 0; i < 8; i++) {
                    e[i] = (int) (bits(lo, hi, pos, 7));
                    pos += 7;
                }
                int p0 = (int) bits(lo, hi, pos++, 1);
                int p1 = (int) bits(lo, hi, pos++, 1);
                int[] c0 = new int[4];
                int[] c1 = new int[4];
                for (int c = 0; c < 4; c++) {
                    c0[c] = (e[c * 2] << 1) | p0;
                    c1[c] = (e[c * 2 + 1] << 1) | p1;
                }
                for (int i = 0; i < 16; i++) {
                    int n = i == 0 ? 3 : 4;
                    int idx = (int) bits(lo, hi, pos, n);
                    pos += n;
                    int x = bx * 4 + (i & 3);
                    int y = by * 4 + (i >> 2);
                    if (x < width && y < height) {
                        for (int c = 0; c < 4; c++) {
                            out[(y * width + x) * 4 + c] =
                                    (byte) (((64 - WEIGHTS4[idx]) * c0[c] + WEIGHTS4[idx] * c1[c] + 32) >> 6);
                        }
                    }
                }
            }
        }
        return out;
    }

    /**
     * Berechnet das PSNR über alle Kanäle zweier gleich großer 8-Bit-Puffer.
     *
     * @param reference Referenzdaten
     * @param test Vergleichsdaten
     * @return PSNR in dB ({@link Double#POSITIVE_INFINITY} bei Gleichheit)
     * @throws IllegalArgumentException bei unterschiedlicher Länge
     */
    public static double psnr(byte[] reference, byte[] test) {
        if (reference.length != test.length || reference.length == 0) {
            throw new IllegalArgumentException("Puffer müssen gleich lang und nicht leer sein");
        }
        double sum = 0.0;
        for (int i = 0; i < reference.length; i++) {
            double d = (reference[i] & 0xFF) - (test[i] & 0xFF);
            sum += d * d;
        }
        double mse = sum / reference.length;
        return mse == 0.0 ? Double.POSITIVE_INFINITY : 10.0 * Math.log10(255.0 * 255.0 / mse);
    }

    /**
     * Schreibt eine KTX2-Datei mit einem BC7-Mip-Level (ohne Supercompression, ohne DFD/KVD).
     *
     * @param width Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param blocks BC7-Daten
     * @return KTX2-Bytes
     */
    public static byte[] writeKtx2(int width, int height, byte[] blocks) {
        return writeKtx2(VK_FORMAT_BC7_UNORM_BLOCK, width, height, List.of(blocks));
    }

    /**
     * Schreibt eine KTX2-Datei mit Mip-Kette (ohne Supercompression, ohne DFD/KVD); wie in KTX2 üblich liegt die
     * kleinste Stufe zuerst in der Datei.
     *
     * @param vkFormat Vulkan-Format der Nutzdaten
     * @param width Breite der Stufe 0
     * @param height Höhe der Stufe 0
     * @param levels Nutzdaten je Stufe, Stufe 0 zuerst
     * @return KTX2-Bytes
     */
    public static byte[] writeKtx2(int vkFormat, int width, int height, List<byte[]> levels) {
        int dataStart = KTX2_HEADER_BYTES + 24 * levels.size();
        long[] offsets = new long[levels.size()];
        int total = dataStart;
        for (int i = levels.size() - 1; i >= 0; i--) {
            offsets[i] = total;
            total += levels.get(i).length;
        }
        ByteBuffer b = ByteBuffer.allocate(total).order(ByteOrder.LITTLE_ENDIAN);
        b.put(KTX2_IDENTIFIER);
        b.putInt(vkFormat).putInt(1).putInt(width).putInt(height).putInt(0).putInt(0).putInt(1)
                .putInt(levels.size()).putInt(0);
        b.putInt(0).putInt(0).putInt(0).putInt(0).putLong(0).putLong(0);
        for (int i = 0; i < levels.size(); i++) {
            b.putLong(offsets[i]).putLong(levels.get(i).length).putLong(levels.get(i).length);
        }
        for (int i = levels.size() - 1; i >= 0; i--) {
            b.put(levels.get(i));
        }
        return b.array();
    }

    /**
     * Liest eine KTX2-Datei mit unkomprimierten (supercompression = 0) Nutzdaten.
     *
     * @param data KTX2-Bytes
     * @return erstes Mip-Level
     * @throws IllegalArgumentException bei ungültigem Container oder Supercompression
     */
    public static Ktx2Image readKtx2(byte[] data) {
        if (data.length < KTX2_HEADER_BYTES + 24
                || !Arrays.equals(Arrays.copyOf(data, KTX2_IDENTIFIER.length), KTX2_IDENTIFIER)) {
            throw new IllegalArgumentException("Kein KTX2-Container");
        }
        ByteBuffer b = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        int vkFormat = b.getInt(12);
        int width = b.getInt(20);
        int height = b.getInt(24);
        int supercompression = b.getInt(44);
        if (supercompression != 0) {
            throw new IllegalArgumentException("Supercompression " + supercompression + " nicht unterstützt");
        }
        long offset = b.getLong(KTX2_HEADER_BYTES);
        long length = b.getLong(KTX2_HEADER_BYTES + 8);
        if (offset < 0 || length < 0 || offset + length > data.length) {
            throw new IllegalArgumentException("Level-Index außerhalb der Datei");
        }
        return new Ktx2Image(vkFormat, width, height, Arrays.copyOfRange(data, (int) offset, (int) (offset + length)));
    }

    private static long readLong(byte[] a, int off) {
        long v = 0;
        for (int i = 7; i >= 0; i--) {
            v = (v << 8) | (a[off + i] & 0xFF);
        }
        return v;
    }

    private static long bits(long lo, long hi, int pos, int count) {
        long mask = (1L << count) - 1;
        if (pos >= 64) {
            return (hi >>> (pos - 64)) & mask;
        }
        if (pos + count <= 64) {
            return (lo >>> pos) & mask;
        }
        int low = 64 - pos;
        return ((lo >>> pos) | (hi << low)) & mask;
    }

    private static void encodeBlock(int[] px, byte[] out, int off) {
        double[] e0 = new double[4];
        double[] e1 = new double[4];
        initEndpoints(px, e0, e1);
        int[] idx = new int[16];
        for (int iter = 0; iter < 6; iter++) {
            assign(px, e0, e1, idx);
            if (!refine(px, idx, e0, e1)) {
                break;
            }
        }
        int[] q0 = new int[4];
        int[] q1 = new int[4];
        int p0 = quantize(e0, q0);
        int p1 = quantize(e1, q1);
        double[] f0 = new double[4];
        double[] f1 = new double[4];
        for (int c = 0; c < 4; c++) {
            f0[c] = (q0[c] << 1) | p0;
            f1[c] = (q1[c] << 1) | p1;
        }
        assign(px, f0, f1, idx);
        if (idx[0] >= 8) {
            int[] t = q0;
            q0 = q1;
            q1 = t;
            int tp = p0;
            p0 = p1;
            p1 = tp;
            for (int i = 0; i < 16; i++) {
                idx[i] = 15 - idx[i];
            }
        }
        long lo = 0x40L;
        long hi = 0L;
        int pos = 7;
        for (int c = 0; c < 4; c++) {
            for (int k = 0; k < 2; k++) {
                long v = k == 0 ? q0[c] : q1[c];
                if (pos < 64) {
                    lo |= v << pos;
                } else {
                    hi |= v << (pos - 64);
                }
                pos += 7;
            }
        }
        // pos == 63 nach 8 Endpunkten; P-Bits und Indizes überspannen die 64-Bit-Grenze
        long[] w = {lo, hi};
        pos = put(w, pos, p0, 1);
        pos = put(w, pos, p1, 1);
        for (int i = 0; i < 16; i++) {
            pos = put(w, pos, idx[i], i == 0 ? 3 : 4);
        }
        for (int i = 0; i < 8; i++) {
            out[off + i] = (byte) (w[0] >>> (8 * i));
            out[off + 8 + i] = (byte) (w[1] >>> (8 * i));
        }
    }

    private static int put(long[] w, int pos, long value, int count) {
        for (int i = 0; i < count; i++) {
            long bit = (value >>> i) & 1L;
            int p = pos + i;
            w[p >> 6] |= bit << (p & 63);
        }
        return pos + count;
    }

    private static void initEndpoints(int[] px, double[] e0, double[] e1) {
        double[] mean = new double[4];
        for (int i = 0; i < 16; i++) {
            for (int c = 0; c < 4; c++) {
                mean[c] += px[i * 4 + c] / 16.0;
            }
        }
        double[] axis = {1.0, 1.0, 1.0, 1.0};
        for (int it = 0; it < 6; it++) {
            double[] next = new double[4];
            for (int i = 0; i < 16; i++) {
                double dot = 0.0;
                for (int c = 0; c < 4; c++) {
                    dot += (px[i * 4 + c] - mean[c]) * axis[c];
                }
                for (int c = 0; c < 4; c++) {
                    next[c] += dot * (px[i * 4 + c] - mean[c]);
                }
            }
            double len = Math.sqrt(next[0] * next[0] + next[1] * next[1] + next[2] * next[2] + next[3] * next[3]);
            if (len < 1.0e-9) {
                break;
            }
            for (int c = 0; c < 4; c++) {
                axis[c] = next[c] / len;
            }
        }
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (int i = 0; i < 16; i++) {
            double t = 0.0;
            for (int c = 0; c < 4; c++) {
                t += (px[i * 4 + c] - mean[c]) * axis[c];
            }
            min = Math.min(min, t);
            max = Math.max(max, t);
        }
        for (int c = 0; c < 4; c++) {
            e0[c] = clamp(mean[c] + axis[c] * min);
            e1[c] = clamp(mean[c] + axis[c] * max);
        }
    }

    private static double clamp(double v) {
        return Math.max(0.0, Math.min(255.0, v));
    }

    private static void assign(int[] px, double[] e0, double[] e1, int[] idx) {
        for (int i = 0; i < 16; i++) {
            double best = Double.MAX_VALUE;
            int bi = 0;
            for (int k = 0; k < 16; k++) {
                double w = WEIGHTS4[k] / 64.0;
                double err = 0.0;
                for (int c = 0; c < 4; c++) {
                    double d = px[i * 4 + c] - ((1.0 - w) * e0[c] + w * e1[c]);
                    err += d * d;
                }
                if (err < best) {
                    best = err;
                    bi = k;
                }
            }
            idx[i] = bi;
        }
    }

    private static boolean refine(int[] px, int[] idx, double[] e0, double[] e1) {
        double aa = 0.0;
        double ab = 0.0;
        double bb = 0.0;
        double[] ax = new double[4];
        double[] bx = new double[4];
        for (int i = 0; i < 16; i++) {
            double w = WEIGHTS4[idx[i]] / 64.0;
            double a = 1.0 - w;
            aa += a * a;
            ab += a * w;
            bb += w * w;
            for (int c = 0; c < 4; c++) {
                ax[c] += a * px[i * 4 + c];
                bx[c] += w * px[i * 4 + c];
            }
        }
        double det = aa * bb - ab * ab;
        if (Math.abs(det) < 1.0e-9) {
            return false;
        }
        for (int c = 0; c < 4; c++) {
            e0[c] = clamp((ax[c] * bb - bx[c] * ab) / det);
            e1[c] = clamp((bx[c] * aa - ax[c] * ab) / det);
        }
        return true;
    }

    /** Quantisiert einen Endpunkt auf 7 Bit + gemeinsames P-Bit und liefert das P-Bit mit kleinerem Fehler. */
    private static int quantize(double[] e, int[] q) {
        double bestErr = Double.MAX_VALUE;
        int bestP = 0;
        int[] cand = new int[4];
        for (int p = 0; p < 2; p++) {
            double err = 0.0;
            for (int c = 0; c < 4; c++) {
                int v = (int) Math.round((e[c] - p) / 2.0);
                v = Math.max(0, Math.min(127, v));
                cand[c] = v;
                double d = e[c] - ((v << 1) | p);
                err += d * d;
            }
            if (err < bestErr) {
                bestErr = err;
                bestP = p;
                System.arraycopy(cand, 0, q, 0, 4);
            }
        }
        return bestP;
    }
}

package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Kleiner ASTC-LDR-Encoder in reinem Java für die Presets aus {@code #5639} (4×4- und 6×6-Blöcke).
 *
 * <p>Verwendet genau einen Blockmodus: eine Partition, CEM 12 (LDR RGBA direkt) mit 8-Bit-Endpunkten und ein
 * 4×4-Gewichtsraster mit 2 Bit je Gewicht (Blockmodus {@code 0x42}). Das ist spezifikationskonform, nutzt die
 * Qualitätsreserven von ASTC aber nicht aus. {@link #decode(int, int, byte[], int)} liest nur diesen Modus.</p>
 *
 * <p>Alle Methoden sind zustandslos und threadsicher.</p>
 */
public final class AstcEncoder {

    private static final int BLOCK_MODE = 0x42;
    private static final int CEM_RGBA_DIRECT = 12;
    private static final int GRID = 4;
    private static final int[] WEIGHTS = {0, 21, 43, 64};

    private AstcEncoder() {
    }

    /**
     * Komprimiert RGBA8 zu ASTC-Blöcken.
     *
     * @param width Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param rgba {@code width * height * 4} Bytes
     * @param blockSize Kantenlänge des Blocks (4 oder 6)
     * @return Blöcke zu je 16 Bytes, zeilenweise
     * @throws IllegalArgumentException bei unpassenden Argumenten
     */
    public static byte[] encode(int width, int height, byte[] rgba, int blockSize) {
        Objects.requireNonNull(rgba, "rgba");
        requireBlockSize(blockSize);
        if (width <= 0 || height <= 0 || rgba.length != width * height * 4) {
            throw new IllegalArgumentException("rgba muss width*height*4 Bytes haben");
        }
        int bw = (width + blockSize - 1) / blockSize;
        int bh = (height + blockSize - 1) / blockSize;
        byte[] out = new byte[bw * bh * 16];
        int[][] infill = infill(blockSize);
        int[] px = new int[blockSize * blockSize * 4];
        for (int by = 0; by < bh; by++) {
            for (int bx = 0; bx < bw; bx++) {
                for (int i = 0; i < blockSize * blockSize; i++) {
                    int x = Math.min(width - 1, bx * blockSize + i % blockSize);
                    int y = Math.min(height - 1, by * blockSize + i / blockSize);
                    for (int c = 0; c < 4; c++) {
                        px[i * 4 + c] = rgba[(y * width + x) * 4 + c] & 0xFF;
                    }
                }
                encodeBlock(px, infill, out, (by * bw + bx) * 16);
            }
        }
        return out;
    }

    /**
     * Decodiert Blöcke, die {@link #encode(int, int, byte[], int)} erzeugt hat.
     *
     * @param width Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param blocks ASTC-Daten
     * @param blockSize Kantenlänge des Blocks (4 oder 6)
     * @return {@code width * height * 4} Bytes
     * @throws IllegalArgumentException bei zu wenigen Daten oder einem anderen Blockmodus
     */
    public static byte[] decode(int width, int height, byte[] blocks, int blockSize) {
        requireBlockSize(blockSize);
        int bw = (width + blockSize - 1) / blockSize;
        int bh = (height + blockSize - 1) / blockSize;
        if (blocks.length < bw * bh * 16) {
            throw new IllegalArgumentException("ASTC-Daten zu kurz");
        }
        byte[] out = new byte[width * height * 4];
        int[][] infill = infill(blockSize);
        for (int by = 0; by < bh; by++) {
            for (int bx = 0; bx < bw; bx++) {
                int base = (by * bw + bx) * 16;
                if (get(blocks, base, 0, 11) != BLOCK_MODE || get(blocks, base, 11, 2) != 0
                        || get(blocks, base, 13, 4) != CEM_RGBA_DIRECT) {
                    throw new IllegalArgumentException("Nur der Blockmodus dieses Encoders wird decodiert");
                }
                int[] grid = new int[GRID * GRID];
                for (int g = 0; g < grid.length; g++) {
                    grid[g] = WEIGHTS[get(blocks, base, 127 - 2 * g, 1) | get(blocks, base, 126 - 2 * g, 1) << 1];
                }
                for (int i = 0; i < blockSize * blockSize; i++) {
                    int x = bx * blockSize + i % blockSize;
                    int y = by * blockSize + i / blockSize;
                    if (x >= width || y >= height) {
                        continue;
                    }
                    int weight = interpolate(grid, infill[i]);
                    for (int c = 0; c < 4; c++) {
                        int e0 = get(blocks, base, 17 + c * 16, 8) * 257;
                        int e1 = get(blocks, base, 25 + c * 16, 8) * 257;
                        out[(y * width + x) * 4 + c] = (byte) ((e0 * (64 - weight) + e1 * weight + 32) >> 6 >> 8);
                    }
                }
            }
        }
        return out;
    }

    private static void requireBlockSize(int blockSize) {
        if (blockSize != 4 && blockSize != 6) {
            throw new IllegalArgumentException("Blockgröße muss 4 oder 6 sein: " + blockSize);
        }
    }

    /** Gewichts-Infill laut ASTC-Spezifikation: je Texel vier Rasterindizes und vier Anteile (Summe 16). */
    private static int[][] infill(int blockSize) {
        int[][] result = new int[blockSize * blockSize][8];
        int step = (1024 + blockSize / 2) / (blockSize - 1);
        for (int t = 0; t < blockSize; t++) {
            for (int s = 0; s < blockSize; s++) {
                int gs = (step * s * (GRID - 1) + 32) >> 6;
                int gt = (step * t * (GRID - 1) + 32) >> 6;
                int fs = gs & 0xF;
                int ft = gt & 0xF;
                int v0 = (gs >> 4) + (gt >> 4) * GRID;
                int w11 = (fs * ft + 8) >> 4;
                int[] entry = {v0, v0 + 1, v0 + GRID, v0 + GRID + 1, 16 - fs - ft + w11, fs - w11, ft - w11, w11};
                for (int k = 0; k < 4; k++) {
                    // Anteile außerhalb des Rasters sind stets 0
                    entry[k] = Math.min(entry[k], GRID * GRID - 1);
                }
                result[t * blockSize + s] = entry;
            }
        }
        return result;
    }

    private static int interpolate(int[] grid, int[] entry) {
        int sum = 8;
        for (int k = 0; k < 4; k++) {
            sum += grid[entry[k]] * entry[4 + k];
        }
        return sum >> 4;
    }

    private static void encodeBlock(int[] px, int[][] infill, byte[] out, int off) {
        int texels = infill.length;
        double[] mean = new double[4];
        for (int i = 0; i < texels * 4; i++) {
            mean[i % 4] += px[i] / (double) texels;
        }
        double[] axis = {1.0, 1.0, 1.0, 1.0};
        for (int iteration = 0; iteration < 6; iteration++) {
            double[] next = new double[4];
            for (int i = 0; i < texels; i++) {
                double dot = project(px, i, mean, axis);
                for (int c = 0; c < 4; c++) {
                    next[c] += dot * (px[i * 4 + c] - mean[c]);
                }
            }
            double length = Math.sqrt(next[0] * next[0] + next[1] * next[1] + next[2] * next[2] + next[3] * next[3]);
            if (length < 1.0e-9) {
                break;
            }
            for (int c = 0; c < 4; c++) {
                axis[c] = next[c] / length;
            }
        }
        double norm = axis[0] * axis[0] + axis[1] * axis[1] + axis[2] * axis[2] + axis[3] * axis[3];
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (int i = 0; i < texels; i++) {
            double t = project(px, i, mean, axis) / norm;
            min = Math.min(min, t);
            max = Math.max(max, t);
        }
        int[] e0 = new int[4];
        int[] e1 = new int[4];
        for (int c = 0; c < 4; c++) {
            e0[c] = (int) Math.round(Math.max(0, Math.min(255, mean[c] + axis[c] * min)));
            e1[c] = (int) Math.round(Math.max(0, Math.min(255, mean[c] + axis[c] * max)));
        }
        // Reihenfolge ohne "Blue Contraction": Summe RGB von e1 darf nicht kleiner sein als die von e0
        if (e1[0] + e1[1] + e1[2] < e0[0] + e0[1] + e0[2]) {
            int[] swap = e0;
            e0 = e1;
            e1 = swap;
        }
        double[] sum = new double[GRID * GRID];
        double[] count = new double[GRID * GRID];
        for (int i = 0; i < texels; i++) {
            double dot = 0.0;
            double length = 0.0;
            for (int c = 0; c < 4; c++) {
                double d = e1[c] - e0[c];
                dot += (px[i * 4 + c] - e0[c]) * d;
                length += d * d;
            }
            double ideal = length == 0.0 ? 0.0 : Math.max(0.0, Math.min(1.0, dot / length));
            for (int k = 0; k < 4; k++) {
                sum[infill[i][k]] += ideal * infill[i][4 + k];
                count[infill[i][k]] += infill[i][4 + k];
            }
        }
        put(out, off, 0, 11, BLOCK_MODE);
        put(out, off, 13, 4, CEM_RGBA_DIRECT);
        for (int c = 0; c < 4; c++) {
            put(out, off, 17 + c * 16, 8, e0[c]);
            put(out, off, 25 + c * 16, 8, e1[c]);
        }
        for (int g = 0; g < GRID * GRID; g++) {
            int index = (int) Math.round(3.0 * (count[g] == 0.0 ? 0.0 : sum[g] / count[g]));
            // Gewichte liegen bitgespiegelt am Blockende
            put(out, off, 127 - 2 * g, 1, index & 1);
            put(out, off, 126 - 2 * g, 1, index >> 1);
        }
    }

    private static double project(int[] px, int texel, double[] mean, double[] axis) {
        double dot = 0.0;
        for (int c = 0; c < 4; c++) {
            dot += (px[texel * 4 + c] - mean[c]) * axis[c];
        }
        return dot;
    }

    private static void put(byte[] data, int off, int pos, int count, int value) {
        for (int i = 0; i < count; i++) {
            data[off + (pos + i) / 8] |= (byte) (((value >> i) & 1) << ((pos + i) % 8));
        }
    }

    private static int get(byte[] data, int off, int pos, int count) {
        int value = 0;
        for (int i = 0; i < count; i++) {
            value |= ((data[off + (pos + i) / 8] >> ((pos + i) % 8)) & 1) << i;
        }
        return value;
    }
}

package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;
import java.util.zip.Deflater;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests von {@link HeightmapLoader} und {@link HeightmapNormals} ({@code #3834}): verlustfreier R16-/EXR-Import und
 * treppenfreie Normalen auf glatten 16-Bit-Höhenkarten (im Gegensatz zu 8-Bit-Quantisierung).
 */
class HeightmapLoaderTest {

    @TempDir
    Path tmp;

    private static short[] randomR16(int n, long seed) {
        Random rnd = new Random(seed);
        short[] v = new short[n];
        for (int i = 0; i < n; i++) {
            v[i] = (short) rnd.nextInt(65536);
        }
        v[0] = 0;
        v[1] = (short) 65535;
        v[2] = 1;
        v[3] = (short) 32768;
        return v;
    }

    @Test
    void r16ImportIsLosslessInBothByteOrdersAndFromAMappedFile() throws IOException {
        int w = 37;
        int h = 29;
        short[] values = randomR16(w * h, 3834);
        for (ByteOrder order : new ByteOrder[] {ByteOrder.LITTLE_ENDIAN, ByteOrder.BIG_ENDIAN}) {
            ByteBuffer raw = ByteBuffer.allocateDirect(w * h * 2).order(order);
            for (short s : values) {
                raw.putShort(s);
            }
            raw.flip();
            HeightGrid grid = HeightmapLoader.loadR16(raw, w, h, order);
            assertTrue(grid.integerSource());
            assertArrayEquals(values, grid.toR16(), order.toString());
            assertEquals(0f, grid.at(0, 0));
            assertEquals(1f, grid.at(1, 0));
        }
        Path file = tmp.resolve("tile.r16");
        ByteBuffer le = ByteBuffer.allocate(w * h * 2).order(ByteOrder.LITTLE_ENDIAN);
        for (short s : values) {
            le.putShort(s);
        }
        Files.write(file, le.array());
        ByteBuffer mapped = HeightmapLoader.mapR16(file, w, h);
        assertTrue(mapped.isDirect());
        assertArrayEquals(values, HeightmapLoader.loadR16(mapped, w, h, ByteOrder.LITTLE_ENDIAN).toR16());
        assertThrows(IllegalArgumentException.class, () -> HeightmapLoader.mapR16(file, w + 1, h));
    }

    // ---------------------------------------------------------------------------------------------------------
    // EXR
    // ---------------------------------------------------------------------------------------------------------

    private static void attr(ByteArrayOutputStream out, String name, String type, byte[] data) throws IOException {
        out.write(name.getBytes(StandardCharsets.US_ASCII));
        out.write(0);
        out.write(type.getBytes(StandardCharsets.US_ASCII));
        out.write(0);
        out.write(ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(data.length).array());
        out.write(data);
    }

    private static ByteBuffer le(int capacity) {
        return ByteBuffer.allocate(capacity).order(ByteOrder.LITTLE_ENDIAN);
    }

    /** Schreibt eine einkanalige ("Y") EXR-Scanline-Datei; {@code compression}: 0 = NONE, 2 = ZIPS, 3 = ZIP. */
    static byte[] writeExr(int w, int h, float[] data, int compression, boolean half) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(new byte[] {0x76, 0x2f, 0x31, 0x01, 2, 0, 0, 0});
        ByteBuffer ch = le(64);
        ch.put((byte) 'Y').put((byte) 0).putInt(half ? 1 : 2).put((byte) 0).put(new byte[3]).putInt(1).putInt(1)
                .put((byte) 0);
        attr(out, "channels", "chlist", java.util.Arrays.copyOf(ch.array(), ch.position()));
        attr(out, "compression", "compression", new byte[] {(byte) compression});
        byte[] box = le(16).putInt(0).putInt(0).putInt(w - 1).putInt(h - 1).array();
        attr(out, "dataWindow", "box2i", box);
        attr(out, "displayWindow", "box2i", box);
        attr(out, "lineOrder", "lineOrder", new byte[] {0});
        attr(out, "pixelAspectRatio", "float", le(4).putFloat(1f).array());
        attr(out, "screenWindowCenter", "v2f", le(8).putFloat(0f).putFloat(0f).array());
        attr(out, "screenWindowWidth", "float", le(4).putFloat(1f).array());
        out.write(0);
        int lines = compression == 3 ? 16 : 1;
        int blocks = (h + lines - 1) / lines;
        int bytes = half ? 2 : 4;
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        long[] offsets = new long[blocks];
        long base = out.size() + 8L * blocks;
        for (int b = 0; b < blocks; b++) {
            int y0 = b * lines;
            int n = Math.min(lines, h - y0);
            ByteBuffer raw = le(n * w * bytes);
            for (int i = 0; i < n * w; i++) {
                float v = data[y0 * w + i];
                if (half) {
                    raw.putShort(Float.floatToFloat16(v));
                } else {
                    raw.putFloat(v);
                }
            }
            byte[] payload = raw.array();
            if (compression != 0) {
                payload = zip(payload);
                if (payload.length >= raw.capacity()) {
                    payload = raw.array();
                }
            }
            offsets[b] = base + body.size();
            body.write(le(8).putInt(y0).putInt(payload.length).array());
            body.write(payload);
        }
        ByteBuffer table = le(8 * blocks);
        for (long o : offsets) {
            table.putLong(o);
        }
        out.write(table.array());
        out.write(body.toByteArray());
        return out.toByteArray();
    }

    private static byte[] zip(byte[] raw) {
        int n = raw.length;
        byte[] t = new byte[n];
        int half = (n + 1) / 2;
        for (int i = 0; i < half; i++) {
            t[i] = raw[2 * i];
            if (2 * i + 1 < n) {
                t[half + i] = raw[2 * i + 1];
            }
        }
        for (int i = n - 1; i >= 1; i--) {
            t[i] = (byte) (t[i] - t[i - 1] + 128);
        }
        Deflater d = new Deflater();
        d.setInput(t);
        d.finish();
        byte[] buf = new byte[n + 64];
        int len = d.deflate(buf);
        d.end();
        return java.util.Arrays.copyOf(buf, len);
    }

    private static float[] floats(int n, long seed) {
        Random rnd = new Random(seed);
        float[] f = new float[n];
        for (int i = 0; i < n; i++) {
            f[i] = (float) (Math.sin(i * 0.01) * 500.0 + rnd.nextGaussian() * 0.001);
        }
        f[0] = Float.MIN_VALUE;
        f[1] = -0.0f;
        f[2] = 1234.5678f;
        return f;
    }

    @Test
    void exrFloatImportIsBitExactForNoneZipsAndZip() throws IOException {
        int w = 53;
        int h = 41;
        float[] data = floats(w * h, 1);
        for (int compression : new int[] {0, 2, 3}) {
            byte[] file = writeExr(w, h, data, compression, false);
            HeightGrid grid = HeightmapLoader.loadExr(ByteBuffer.wrap(file));
            assertFalse(grid.integerSource());
            assertEquals(w, grid.width());
            assertEquals(h, grid.height());
            for (int i = 0; i < data.length; i++) {
                assertEquals(Float.floatToRawIntBits(data[i]), Float.floatToRawIntBits(grid.samples()[i]),
                        "Kompression " + compression + " Sample " + i);
            }
        }
    }

    @Test
    void exrHalfChannelsAreWidenedExactlyAndUnsupportedCompressionIsRejected() throws IOException {
        int w = 20;
        int h = 18;
        float[] data = floats(w * h, 2);
        HeightGrid grid = HeightmapLoader.loadExr(ByteBuffer.wrap(writeExr(w, h, data, 3, true)));
        for (int i = 0; i < data.length; i++) {
            assertEquals(Float.float16ToFloat(Float.floatToFloat16(data[i])), grid.samples()[i], 0f);
        }
        byte[] piz = writeExr(w, h, data, 0, false);
        // Kompression-Byte der Attributdaten auf PIZ (4) setzen.
        String text = new String(piz, StandardCharsets.ISO_8859_1);
        int at = text.indexOf("compression\0compression\0") + "compression\0compression\0".length() + 4;
        piz[at] = 4;
        assertThrows(IOException.class, () -> HeightmapLoader.loadExr(ByteBuffer.wrap(piz)));
        assertThrows(IOException.class, () -> HeightmapLoader.loadExr(ByteBuffer.wrap(new byte[16])));
    }

    // ---------------------------------------------------------------------------------------------------------
    // Normalen
    // ---------------------------------------------------------------------------------------------------------

    private static final int N = 384;
    private static final double SPACING = 2.0;
    private static final double SCALE = 300.0;

    /** Glatte Höhenfläche in {@code [0, 1]} und ihre analytischen Ableitungen (je Meter, ohne Höhenfaktor). */
    private static double surface(double x, double z) {
        return 0.5 + 0.25 * Math.sin(x / 90.0) * Math.cos(z / 110.0) + 0.1 * Math.sin((x + z) / 60.0);
    }

    private static double[] slope(double x, double z) {
        double dx = 0.25 * Math.cos(x / 90.0) / 90.0 * Math.cos(z / 110.0) + 0.1 * Math.cos((x + z) / 60.0) / 60.0;
        double dz = -0.25 * Math.sin(x / 90.0) * Math.sin(z / 110.0) / 110.0 + 0.1 * Math.cos((x + z) / 60.0) / 60.0;
        return new double[] {dx * SCALE, dz * SCALE};
    }

    private static HeightGrid quantized(int levels) {
        float[] s = new float[N * N];
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                double v = surface(x * SPACING, y * SPACING);
                s[y * N + x] = (float) (Math.round(v * (levels - 1)) / (double) (levels - 1));
            }
        }
        return new HeightGrid(N, N, s, true);
    }

    /**
     * {@code {max. Winkelfehler zur analytischen Normale, max. Abweichung des Winkelsprungs benachbarter Texel vom
     * analytischen Sprung}} in Grad (die echte Krümmung erzeugt einen legitimen Sprung; Treppen erzeugen mehr).
     */
    private static double[] errors(HeightGrid grid) {
        float[] n = HeightmapNormals.bake(grid, SPACING, SCALE)[0];
        double maxError = 0.0;
        double maxJump = 0.0;
        for (int y = 2; y < N - 2; y++) {
            for (int x = 2; x < N - 2; x++) {
                double[] sl = slope(x * SPACING, y * SPACING);
                double len = Math.sqrt(sl[0] * sl[0] + 1.0 + sl[1] * sl[1]);
                double ax = -sl[0] / len;
                double az = -sl[1] / len;
                double ay = 1.0 / len;
                int o = 2 * (y * N + x);
                double ny = Math.sqrt(Math.max(0.0, 1.0 - n[o] * n[o] - n[o + 1] * n[o + 1]));
                maxError = Math.max(maxError, angle(n[o], ny, n[o + 1], ax, ay, az));
                int p = 2 * (y * N + x - 1);
                double py = Math.sqrt(Math.max(0.0, 1.0 - n[p] * n[p] - n[p + 1] * n[p + 1]));
                double[] sp = slope((x - 1) * SPACING, y * SPACING);
                double lp = Math.sqrt(sp[0] * sp[0] + 1.0 + sp[1] * sp[1]);
                double bakedJump = angle(n[o], ny, n[o + 1], n[p], py, n[p + 1]);
                double trueJump = angle(ax, ay, az, -sp[0] / lp, 1.0 / lp, -sp[1] / lp);
                maxJump = Math.max(maxJump, Math.abs(bakedJump - trueJump));
            }
        }
        return new double[] {maxError, maxJump};
    }

    private static double angle(double ax, double ay, double az, double bx, double by, double bz) {
        double dot = ax * bx + ay * by + az * bz;
        return Math.toDegrees(Math.acos(Math.max(-1.0, Math.min(1.0, dot))));
    }

    @Test
    void sixteenBitHeightsBakeStaircaseFreeNormalsUnlikeEightBit() {
        double[] r16 = errors(quantized(65536));
        double[] r8 = errors(quantized(256));
        System.out.printf("[#3834] Normalen vs. analytisch: 16 Bit max. Fehler %.4f°, max. Sprung %.4f°; "
                + "8 Bit max. Fehler %.3f°, max. Sprung %.3f°%n", r16[0], r16[1], r8[0], r8[1]);
        assertTrue(r16[0] < 0.1, "16-Bit-Fehler " + r16[0]);
        assertTrue(r16[1] < 0.15, "16-Bit-Sprungabweichung " + r16[1]);
        assertTrue(r8[1] > 20.0 * r16[1], "8-Bit-Kontrolle muss Treppen zeigen: " + r8[1]);
    }

    @Test
    void tangentIsOrthogonalToNormalAndUnitLength() {
        float[][] maps = HeightmapNormals.bake(quantized(65536), SPACING, SCALE);
        for (int i = 0; i < N * N; i += 97) {
            double nx = maps[0][2 * i];
            double nz = maps[0][2 * i + 1];
            double ny = Math.sqrt(1.0 - nx * nx - nz * nz);
            double tx = maps[1][2 * i];
            double ty = maps[1][2 * i + 1];
            assertEquals(1.0, tx * tx + ty * ty, 1e-5);
            assertEquals(0.0, nx * tx + ny * ty, 1e-5);
        }
    }
}

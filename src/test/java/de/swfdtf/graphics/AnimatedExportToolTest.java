package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AnimatedExportToolTest {

    /** Ein dekodierter Frame: RGBA-Bytes und Verzögerung in Millisekunden. */
    private record DecodedFrame(byte[] rgba, int delayMs) {
    }

    private static byte[] encode(int width, int height, List<AnimatedExportTool.Frame> frames) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        AnimatedExportTool.writeGif(out, width, height, frames);
        return out.toByteArray();
    }

    /** Erwarteter Kanalwert nach Quantisierung auf den 6er-Würfel. */
    private static int quantized(int value) {
        return ((value * 5 + 127) / 255) * 51;
    }

    private static int le16(byte[] b, int pos) {
        return (b[pos] & 0xFF) | ((b[pos + 1] & 0xFF) << 8);
    }

    /** Überspringt Sub-Blöcke bis zum Terminator und liefert die Position danach. */
    private static int skipSubBlocks(byte[] gif, int pos) {
        int p = pos;
        while (true) {
            int size = gif[p++] & 0xFF;
            if (size == 0) {
                return p;
            }
            p += size;
        }
    }

    /**
     * Eigenständiger GIF-Leser für den Test (ohne nativen Decoder). Liest globale Palette, Grafiksteuerblöcke
     * (Verzögerung, Transparenz) und die LZW-kodierten Bilddaten jedes Frames.
     */
    private static List<DecodedFrame> decodeGif(byte[] gif) {
        int w = le16(gif, 6);
        int h = le16(gif, 8);
        int packed = gif[10] & 0xFF;
        int pos = 13;
        int[] palette = new int[256];
        if ((packed & 0x80) != 0) {
            int n = 1 << ((packed & 7) + 1);
            for (int i = 0; i < n; i++) {
                palette[i] = (gif[pos + 3 * i] & 0xFF) << 16 | (gif[pos + 3 * i + 1] & 0xFF) << 8
                        | (gif[pos + 3 * i + 2] & 0xFF);
            }
            pos += 3 * n;
        }
        List<DecodedFrame> frames = new ArrayList<>();
        int delay = 0;
        int transparent = -1;
        while (true) {
            int block = gif[pos++] & 0xFF;
            if (block == 0x3B) {
                break;
            }
            if (block == 0x21) {
                int label = gif[pos++] & 0xFF;
                if (label == 0xF9) {
                    int flags = gif[pos + 1] & 0xFF;
                    delay = le16(gif, pos + 2) * 10;
                    transparent = (flags & 1) != 0 ? gif[pos + 4] & 0xFF : -1;
                }
                pos = skipSubBlocks(gif, pos);
                continue;
            }
            // Bildbeschreibung (0x2C): Position, Größe, Paketfeld; lokale Tabelle wird nicht erzeugt.
            pos += 9;
            int minCode = gif[pos++] & 0xFF;
            ByteArrayOutputStream data = new ByteArrayOutputStream();
            while (true) {
                int size = gif[pos++] & 0xFF;
                if (size == 0) {
                    break;
                }
                data.write(gif, pos, size);
                pos += size;
            }
            byte[] indices = lzwDecode(data.toByteArray(), minCode, w * h);
            byte[] rgba = new byte[w * h * 4];
            for (int i = 0; i < w * h; i++) {
                int idx = indices[i] & 0xFF;
                int rgb = palette[idx];
                rgba[i * 4] = (byte) (rgb >>> 16);
                rgba[i * 4 + 1] = (byte) (rgb >>> 8);
                rgba[i * 4 + 2] = (byte) rgb;
                rgba[i * 4 + 3] = (byte) (idx == transparent ? 0 : 0xFF);
            }
            frames.add(new DecodedFrame(rgba, delay));
            delay = 0;
            transparent = -1;
        }
        return frames;
    }

    /** Standard-GIF-LZW-Dekodierung mit variabler Codebreite, LSB-first. */
    private static byte[] lzwDecode(byte[] data, int minCode, int count) {
        int clear = 1 << minCode;
        int eoi = clear + 1;
        int codeSize = minCode + 1;
        int next = eoi + 1;
        int[] prefix = new int[4096];
        byte[] suffix = new byte[4096];
        Arrays.fill(prefix, -1);
        for (int i = 0; i < clear; i++) {
            suffix[i] = (byte) i;
        }
        byte[] out = new byte[count];
        int outPos = 0;
        int prev = -1;
        long buf = 0;
        int bits = 0;
        int dataPos = 0;
        while (outPos < count) {
            while (bits < codeSize && dataPos < data.length) {
                buf |= (long) (data[dataPos++] & 0xFF) << bits;
                bits += 8;
            }
            if (bits < codeSize) {
                break;
            }
            int code = (int) (buf & ((1 << codeSize) - 1));
            buf >>>= codeSize;
            bits -= codeSize;
            if (code == clear) {
                codeSize = minCode + 1;
                next = eoi + 1;
                prev = -1;
                continue;
            }
            if (code == eoi) {
                break;
            }
            byte[] s;
            if (prev < 0) {
                s = entry(prefix, suffix, code);
            } else if (code < next) {
                s = entry(prefix, suffix, code);
                addEntry(prefix, suffix, prev, s[0], next);
                next++;
            } else {
                byte[] p = entry(prefix, suffix, prev);
                s = Arrays.copyOf(p, p.length + 1);
                s[p.length] = p[0];
                addEntry(prefix, suffix, prev, p[0], next);
                next++;
            }
            for (byte b : s) {
                if (outPos < count) {
                    out[outPos++] = b;
                }
            }
            if (prev >= 0 && next == (1 << codeSize) && codeSize < 12) {
                codeSize++;
            }
            prev = code;
        }
        return out;
    }

    private static void addEntry(int[] prefix, byte[] suffix, int p, byte last, int index) {
        if (index < 4096) {
            prefix[index] = p;
            suffix[index] = last;
        }
    }

    /** Liefert den Byte-String eines Codes durch Rückverfolgung der Präfixkette. */
    private static byte[] entry(int[] prefix, byte[] suffix, int code) {
        int len = 0;
        for (int c = code; c != -1; c = prefix[c]) {
            len++;
        }
        byte[] r = new byte[len];
        int i = len - 1;
        for (int c = code; c != -1; c = prefix[c]) {
            r[i--] = suffix[c];
        }
        return r;
    }

    @Test
    void framesKeepDelaysAlphaTransparencyAndColors() throws IOException {
        int[] first = {
            0xFFFF0000, 0x00000000, 0xFF00FF00, 0xFF0000FF, 0xFFFFFFFF,
            0xFF000000, 0xFFFF0000, 0x20FFFFFF, 0xFF00FF00, 0xFF0000FF,
            0xFFFF0000, 0xFF00FF00, 0xFF0000FF, 0xFFFFFFFF, 0xFF000000};
        int[] second = new int[first.length];
        Arrays.fill(second, 0xFFFFFFFF);
        byte[] gif = encode(5, 3, List.of(
                new AnimatedExportTool.Frame(first, 100),
                new AnimatedExportTool.Frame(second, 250)));

        List<DecodedFrame> frames = decodeGif(gif);
        assertEquals(2, frames.size());
        assertEquals(100, frames.get(0).delayMs());
        assertEquals(250, frames.get(1).delayMs());

        byte[] px = frames.get(0).rgba();
        assertEquals(255, px[0] & 0xFF);
        assertEquals(0, px[1] & 0xFF);
        assertEquals(255, px[3] & 0xFF);
        assertEquals(0, px[4 * 1 + 3] & 0xFF, "vollständig transparenter Pixel bleibt transparent");
        assertEquals(255, px[4 * 2 + 1] & 0xFF, "Grün bleibt Grün");
    }

    @Test
    void largeFrameDecodesExactlyAcrossLzwCodeWidthGrowthAndTableReset() throws IOException {
        int w = 200;
        int h = 150;
        Random random = new Random(42);
        int[] argb = new int[w * h];
        for (int i = 0; i < argb.length; i++) {
            argb[i] = 0xFF000000 | random.nextInt(0xFFFFFF);
        }
        byte[] gif = encode(w, h, List.of(new AnimatedExportTool.Frame(argb, 40)));
        List<DecodedFrame> frames = decodeGif(gif);
        assertEquals(1, frames.size());
        byte[] px = frames.get(0).rgba();
        for (int i = 0; i < argb.length; i++) {
            int p = argb[i];
            assertEquals(quantized((p >>> 16) & 0xFF), px[i * 4] & 0xFF, "R bei Pixel " + i);
            assertEquals(quantized((p >>> 8) & 0xFF), px[i * 4 + 1] & 0xFF, "G bei Pixel " + i);
            assertEquals(quantized(p & 0xFF), px[i * 4 + 2] & 0xFF, "B bei Pixel " + i);
        }
    }

    @Test
    void wrongPixelCountAndEmptyFrameListAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> encode(2, 2, List.of(new AnimatedExportTool.Frame(new int[3], 10))));
        assertThrows(IllegalArgumentException.class, () -> encode(2, 2, List.of()));
    }
}

package de.swfdtf.graphics;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Schreibt Frame-Folgen als animiertes GIF89a mit Alpha-Transparenz und Frame-Verzögerungen (#1565).
 *
 * <p>Die Farben werden auf einen 6×6×6-Farbwürfel (216 Farben) quantisiert. Pixel mit Alpha unter 128 erhalten den
 * reservierten Transparenz-Index 216. Jeder Frame nutzt Disposal „auf Hintergrund wiederherstellen“, damit
 * transparente Bereiche nicht nachleuchten. Das Ergebnis ist eine endlos wiederholte Schleife. APNG und der direkte
 * Zugriff auf den Render-Graph sind noch nicht umgesetzt.</p>
 */
public final class AnimatedExportTool {

    /** Index der Transparenzfarbe in der globalen Farbtabelle. */
    static final int TRANSPARENT_INDEX = 216;

    /** Kantenlänge des Farbwürfels; 6 Stufen je Kanal ergeben 216 Farben. */
    private static final int CUBE = 6;

    /**
     * Ein Frame der Ausgabe.
     *
     * @param argb    Pixel als ARGB, zeilenweise, Länge {@code width * height}
     * @param delayMs Anzeigedauer in Millisekunden; wird auf 10-ms-Schritte gerundet
     */
    public record Frame(int[] argb, int delayMs) {

        /**
         * Erzeugt einen Frame mit defensiver Kopie der Pixel.
         */
        public Frame {
            argb = argb.clone();
        }

        /**
         * Liefert eine Kopie der Pixel.
         *
         * @return ARGB-Pixel
         */
        @Override
        public int[] argb() {
            return argb.clone();
        }
    }

    private AnimatedExportTool() {
    }

    /**
     * Schreibt alle Frames als animiertes GIF in den Zielstrom.
     *
     * @param out    Zielstrom; wird nicht geschlossen
     * @param width  Bildbreite (1 bis 65535)
     * @param height Bildhöhe (1 bis 65535)
     * @param frames Frames in Abspielreihenfolge, mindestens einer
     * @throws IOException              bei Schreibfehlern
     * @throws IllegalArgumentException bei ungültigen Maßen, leerer Frameliste oder falscher Pixelanzahl
     */
    public static void writeGif(OutputStream out, int width, int height, List<Frame> frames) throws IOException {
        if (width < 1 || height < 1 || width > 65535 || height > 65535) {
            throw new IllegalArgumentException("Ungültige GIF-Größe: " + width + "x" + height);
        }
        if (frames.isEmpty()) {
            throw new IllegalArgumentException("Mindestens ein Frame erforderlich");
        }
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        buf.write(new byte[] {'G', 'I', 'F', '8', '9', 'a'});
        writeLe16(buf, width);
        writeLe16(buf, height);
        buf.write(0xF7);
        buf.write(0);
        buf.write(0);
        writeGlobalPalette(buf);
        buf.write(new byte[] {
            0x21, (byte) 0xFF, 0x0B,
            'N', 'E', 'T', 'S', 'C', 'A', 'P', 'E', '2', '.', '0',
            0x03, 0x01, 0x00, 0x00, 0x00
        });
        for (Frame frame : frames) {
            if (frame.argb().length != width * height) {
                throw new IllegalArgumentException("Frame hat falsche Pixelanzahl");
            }
            writeFrame(buf, width, height, frame);
        }
        buf.write(0x3B);
        buf.writeTo(out);
    }

    /**
     * Schreibt die globale 256er-Farbtabelle; Index 216 bis 255 bleiben schwarz und Index 216 ist transparent.
     *
     * @param buf Ziel
     */
    private static void writeGlobalPalette(ByteArrayOutputStream buf) {
        for (int i = 0; i < 256; i++) {
            if (i < CUBE * CUBE * CUBE) {
                buf.write(channelValue(i / (CUBE * CUBE)));
                buf.write(channelValue((i / CUBE) % CUBE));
                buf.write(channelValue(i % CUBE));
            } else {
                buf.write(0);
                buf.write(0);
                buf.write(0);
            }
        }
    }

    /**
     * Rechnet eine Würfelstufe in einen 8-Bit-Kanalwert um.
     *
     * @param step Stufe 0 bis 5
     * @return Kanalwert 0 bis 255
     */
    private static int channelValue(int step) {
        return step * 255 / (CUBE - 1);
    }

    /**
     * Schreibt Grafiksteuerblock, Bildkopf und LZW-Daten eines Frames.
     *
     * @param buf    Ziel
     * @param width  Bildbreite
     * @param height Bildhöhe
     * @param frame  Frame
     */
    private static void writeFrame(ByteArrayOutputStream buf, int width, int height, Frame frame) {
        int centiseconds = Math.max(0, (frame.delayMs() + 5) / 10);
        buf.write(0x21);
        buf.write(0xF9);
        buf.write(0x04);
        buf.write(0x09);
        writeLe16(buf, centiseconds);
        buf.write(TRANSPARENT_INDEX);
        buf.write(0x00);
        buf.write(0x2C);
        writeLe16(buf, 0);
        writeLe16(buf, 0);
        writeLe16(buf, width);
        writeLe16(buf, height);
        buf.write(0x00);
        buf.write(8);
        byte[] indices = toIndices(frame.argb());
        byte[] lzw = lzwEncode(indices);
        int pos = 0;
        while (pos < lzw.length) {
            int n = Math.min(255, lzw.length - pos);
            buf.write(n);
            buf.write(lzw, pos, n);
            pos += n;
        }
        buf.write(0x00);
    }

    /**
     * Ordnet jedem Pixel einen Palettenindex zu.
     *
     * @param argb Pixel
     * @return Palettenindizes
     */
    static byte[] toIndices(int[] argb) {
        byte[] out = new byte[argb.length];
        for (int i = 0; i < argb.length; i++) {
            int p = argb[i];
            if (((p >>> 24) & 0xFF) < 128) {
                out[i] = (byte) TRANSPARENT_INDEX;
                continue;
            }
            int r = quantize((p >>> 16) & 0xFF);
            int g = quantize((p >>> 8) & 0xFF);
            int b = quantize(p & 0xFF);
            out[i] = (byte) (r * CUBE * CUBE + g * CUBE + b);
        }
        return out;
    }

    /**
     * Quantisiert einen Kanalwert auf die Würfelstufen 0 bis 5.
     *
     * @param value Kanalwert 0 bis 255
     * @return Stufe 0 bis 5
     */
    private static int quantize(int value) {
        return (value * (CUBE - 1) + 127) / 255;
    }

    /**
     * Kodiert Palettenindizes nach GIF-LZW mit variabler Codebreite (9 bis 12 Bit).
     *
     * @param indices Palettenindizes
     * @return gepackte LZW-Bytes ohne Sub-Block-Rahmen
     */
    static byte[] lzwEncode(byte[] indices) {
        final int clear = 256;
        final int eoi = 257;
        BitWriter bits = new BitWriter();
        Map<Integer, Integer> dict = new HashMap<>();
        int codeSize = 9;
        int next = 258;
        bits.write(clear, codeSize);
        int prefix = indices[0] & 0xFF;
        for (int i = 1; i < indices.length; i++) {
            int c = indices[i] & 0xFF;
            int key = (prefix << 8) | c;
            Integer code = dict.get(key);
            if (code != null) {
                prefix = code;
                continue;
            }
            bits.write(prefix, codeSize);
            if (next < 4096) {
                dict.put(key, next);
                next++;
                if (next == (1 << codeSize) + 1 && codeSize < 12) {
                    codeSize++;
                }
            } else {
                bits.write(clear, codeSize);
                dict.clear();
                next = 258;
                codeSize = 9;
            }
            prefix = c;
        }
        bits.write(prefix, codeSize);
        bits.write(eoi, codeSize);
        return bits.toByteArray();
    }

    /**
     * Schreibt eine 16-Bit-Zahl little-endian.
     *
     * @param buf   Ziel
     * @param value Wert 0 bis 65535
     */
    private static void writeLe16(ByteArrayOutputStream buf, int value) {
        buf.write(value & 0xFF);
        buf.write((value >>> 8) & 0xFF);
    }

    /** Packt Codes LSB-first in Bytes, wie GIF es verlangt. */
    private static final class BitWriter {
        private final ByteArrayOutputStream out = new ByteArrayOutputStream();
        private long acc;
        private int count;

        void write(int code, int width) {
            acc |= ((long) code) << count;
            count += width;
            while (count >= 8) {
                out.write((int) (acc & 0xFF));
                acc >>>= 8;
                count -= 8;
            }
        }

        byte[] toByteArray() {
            if (count > 0) {
                out.write((int) (acc & 0xFF));
                acc = 0;
                count = 0;
            }
            return out.toByteArray();
        }
    }
}

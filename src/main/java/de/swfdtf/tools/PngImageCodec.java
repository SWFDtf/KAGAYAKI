package de.swfdtf.tools;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Objects;
import java.util.zip.CRC32;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * Minimaler, deterministischer PNG-Kodierer/-Dekodierer in reinem Java (ohne {@code javax.imageio}) für
 * Golden-Images der Bildregression ({@code #3226}).
 *
 * <p>Schreibt 8-Bit-RGBA ohne Interlacing mit Filter {@code Up}/{@code None} und festen Deflate-Parametern
 * (bit-identische Ausgabe bei gleichem Inhalt, keine Zeitstempel-Chunks). Liest 8-Bit-Graustufen, Graustufen+Alpha,
 * RGB und RGBA ohne Interlacing mit allen fünf Zeilenfiltern.</p>
 */
public final class PngImageCodec {

    private static final byte[] SIGNATURE = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    private PngImageCodec() {
    }

    /**
     * Ein RGBA8-Bild, Zeile 0 = oben.
     *
     * @param width  Breite
     * @param height Höhe
     * @param rgba   {@code width · height · 4} Bytes
     */
    public record Image(int width, int height, byte[] rgba) {

        /**
         * Validiert und kopiert die Pixel.
         *
         * @param width  Breite
         * @param height Höhe
         * @param rgba   Pixel
         */
        public Image {
            Objects.requireNonNull(rgba, "rgba");
            if (width <= 0 || height <= 0 || rgba.length != width * height * 4) {
                throw new IllegalArgumentException("Ungültige Bildgröße " + width + "x" + height);
            }
            rgba = rgba.clone();
        }

        /**
         * Pixel als Kopie.
         *
         * @return RGBA8-Bytes
         */
        @Override
        public byte[] rgba() {
            return rgba.clone();
        }

        /**
         * Kanalwert eines Pixels.
         *
         * @param x       Spalte
         * @param y       Zeile (0 = oben)
         * @param channel Kanal 0..3
         * @return Wert 0..255
         */
        public int channel(int x, int y, int channel) {
            return rgba[(y * width + x) * 4 + channel] & 0xFF;
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Image that && width == that.width && height == that.height
                    && Arrays.equals(rgba, that.rgba);
        }

        @Override
        public int hashCode() {
            return 31 * (31 * width + height) + Arrays.hashCode(rgba);
        }

        @Override
        public String toString() {
            return "Image[" + width + "x" + height + "]";
        }
    }

    /**
     * Kodiert ein Bild als PNG.
     *
     * @param image Bild
     * @return PNG-Bytes
     */
    public static byte[] encode(Image image) {
        int stride = image.width() * 4;
        byte[] pixels = image.rgba;
        byte[] raw = new byte[(stride + 1) * image.height()];
        for (int y = 0; y < image.height(); y++) {
            int out = y * (stride + 1);
            raw[out] = (byte) (y == 0 ? 0 : 2);
            for (int i = 0; i < stride; i++) {
                int value = pixels[y * stride + i] & 0xFF;
                int up = y == 0 ? 0 : pixels[(y - 1) * stride + i] & 0xFF;
                raw[out + 1 + i] = (byte) (value - up);
            }
        }
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION);
        deflater.setInput(raw);
        deflater.finish();
        ByteArrayOutputStream compressed = new ByteArrayOutputStream();
        byte[] buffer = new byte[64 * 1024];
        while (!deflater.finished()) {
            compressed.write(buffer, 0, deflater.deflate(buffer));
        }
        deflater.end();

        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.write(SIGNATURE);
            ByteBuffer ihdr = ByteBuffer.allocate(13);
            ihdr.putInt(image.width()).putInt(image.height()).put((byte) 8).put((byte) 6)
                    .put((byte) 0).put((byte) 0).put((byte) 0);
            writeChunk(out, "IHDR", ihdr.array());
            writeChunk(out, "IDAT", compressed.toByteArray());
            writeChunk(out, "IEND", new byte[0]);
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return bytes.toByteArray();
    }

    /**
     * Dekodiert ein PNG (8 Bit, ohne Interlacing, ohne Palette).
     *
     * @param png PNG-Bytes
     * @return RGBA8-Bild
     * @throws IOException bei ungültigem oder nicht unterstütztem PNG
     */
    public static Image decode(byte[] png) throws IOException {
        ByteBuffer in = ByteBuffer.wrap(png);
        byte[] signature = new byte[8];
        if (png.length < 8) {
            throw new IOException("Kein PNG");
        }
        in.get(signature);
        if (!Arrays.equals(signature, SIGNATURE)) {
            throw new IOException("Kein PNG (Signatur fehlt)");
        }
        int width = 0;
        int height = 0;
        int colorType = -1;
        ByteArrayOutputStream idat = new ByteArrayOutputStream();
        while (in.remaining() >= 12) {
            int length = in.getInt();
            byte[] type = new byte[4];
            in.get(type);
            if (length < 0 || length > in.remaining() - 4) {
                throw new IOException("Beschädigter PNG-Chunk");
            }
            byte[] data = new byte[length];
            in.get(data);
            int crc = in.getInt();
            CRC32 check = new CRC32();
            check.update(type);
            check.update(data);
            if ((int) check.getValue() != crc) {
                throw new IOException("CRC-Fehler in Chunk " + new String(type, StandardCharsets.US_ASCII));
            }
            String name = new String(type, StandardCharsets.US_ASCII);
            if (name.equals("IHDR")) {
                ByteBuffer h = ByteBuffer.wrap(data);
                width = h.getInt();
                height = h.getInt();
                int depth = h.get();
                colorType = h.get();
                h.get();
                h.get();
                int interlace = h.get();
                if (depth != 8 || interlace != 0 || colorType == 3) {
                    throw new IOException("Nicht unterstütztes PNG (Tiefe " + depth + ", Typ " + colorType + ")");
                }
            } else if (name.equals("IDAT")) {
                idat.write(data);
            } else if (name.equals("IEND")) {
                break;
            }
        }
        int channels = switch (colorType) {
            case 0 -> 1;
            case 4 -> 2;
            case 2 -> 3;
            case 6 -> 4;
            default -> throw new IOException("Fehlender oder ungültiger IHDR-Chunk");
        };
        int stride = width * channels;
        byte[] raw = new byte[(stride + 1) * height];
        Inflater inflater = new Inflater();
        inflater.setInput(idat.toByteArray());
        try {
            int read = 0;
            while (read < raw.length && !inflater.finished()) {
                int n = inflater.inflate(raw, read, raw.length - read);
                if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                    break;
                }
                read += n;
            }
            if (read != raw.length) {
                throw new IOException("Zu wenige Bilddaten");
            }
        } catch (DataFormatException e) {
            throw new IOException("Beschädigte Bilddaten", e);
        } finally {
            inflater.end();
        }
        byte[] pixels = unfilter(raw, stride, height, channels);
        byte[] rgba = new byte[width * height * 4];
        for (int i = 0; i < width * height; i++) {
            int s = i * channels;
            int d = i * 4;
            switch (channels) {
                case 1, 2 -> {
                    rgba[d] = pixels[s];
                    rgba[d + 1] = pixels[s];
                    rgba[d + 2] = pixels[s];
                    rgba[d + 3] = channels == 2 ? pixels[s + 1] : (byte) 0xFF;
                }
                default -> {
                    rgba[d] = pixels[s];
                    rgba[d + 1] = pixels[s + 1];
                    rgba[d + 2] = pixels[s + 2];
                    rgba[d + 3] = channels == 4 ? pixels[s + 3] : (byte) 0xFF;
                }
            }
        }
        return new Image(width, height, rgba);
    }

    private static byte[] unfilter(byte[] raw, int stride, int height, int bpp) throws IOException {
        byte[] out = new byte[stride * height];
        for (int y = 0; y < height; y++) {
            int filter = raw[y * (stride + 1)];
            int src = y * (stride + 1) + 1;
            int dst = y * stride;
            for (int i = 0; i < stride; i++) {
                int x = raw[src + i] & 0xFF;
                int a = i >= bpp ? out[dst + i - bpp] & 0xFF : 0;
                int b = y > 0 ? out[dst - stride + i] & 0xFF : 0;
                int c = i >= bpp && y > 0 ? out[dst - stride + i - bpp] & 0xFF : 0;
                int value = switch (filter) {
                    case 0 -> x;
                    case 1 -> x + a;
                    case 2 -> x + b;
                    case 3 -> x + ((a + b) >>> 1);
                    case 4 -> x + paeth(a, b, c);
                    default -> throw new IOException("Unbekannter PNG-Filter " + filter);
                };
                out[dst + i] = (byte) value;
            }
        }
        return out;
    }

    private static int paeth(int a, int b, int c) {
        int p = a + b - c;
        int pa = Math.abs(p - a);
        int pb = Math.abs(p - b);
        int pc = Math.abs(p - c);
        if (pa <= pb && pa <= pc) {
            return a;
        }
        return pb <= pc ? b : c;
    }

    private static void writeChunk(DataOutputStream out, String type, byte[] data) throws IOException {
        byte[] typeBytes = type.getBytes(StandardCharsets.US_ASCII);
        out.writeInt(data.length);
        out.write(typeBytes);
        out.write(data);
        CRC32 crc = new CRC32();
        crc.update(typeBytes);
        crc.update(data);
        out.writeInt((int) crc.getValue());
    }
}

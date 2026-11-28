package de.swfdtf.assets;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/**
 * Deterministischer Referenz-Importer für Netpbm-Bilder (PPM {@code P3}/{@code P6}, PGM {@code P2}/{@code P5})
 * ({@code #5624}).
 *
 * <p>Erzeugt das Artefakt {@code texture.rgba}: Header {@code KTEX} (Little Endian: Breite, Höhe, Mip-Anzahl)
 * gefolgt von allen Mip-Stufen als RGBA8. Mip-Stufen entstehen per 2×2-Box-Filter in reiner
 * Ganzzahl-Arithmetik ({@code (a+b+c+d+2)/4}), ungerade Kanten werden geklemmt. Einstellungen:
 * {@code mipmaps} (Standard {@code true}) und {@code flipY} (Standard {@code false}). Kein AWT, keine
 * Gleitkommazahlen, keine Umgebungsabhängigkeit.</p>
 */
public final class PpmTextureImporter implements AssetImporter {

    /** Importer-ID. */
    public static final String ID = "kagayaki.texture.netpbm";

    /** Name des erzeugten Artefakts. */
    public static final String ARTIFACT = "texture.rgba";

    /** Erstellt den Importer. */
    public PpmTextureImporter() {
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public int version() {
        return 1;
    }

    @Override
    public void importAsset(byte[] source, ImportSettings settings, ImportContext context) {
        Image image = decode(source);
        if (settings.getBoolean("flipY", false)) {
            image = flip(image);
        }
        boolean mipmaps = settings.getBoolean("mipmaps", true);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int levels = mipmaps ? mipCount(image.width, image.height) : 1;
        ByteBuffer header = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN);
        header.put("KTEX".getBytes(StandardCharsets.US_ASCII)).putInt(image.width).putInt(image.height)
                .putInt(levels);
        out.writeBytes(header.array());
        Image level = image;
        for (int i = 0; i < levels; i++) {
            out.writeBytes(level.rgba);
            if (i + 1 < levels) {
                level = downsample(level);
            }
        }
        context.writeArtifact(ARTIFACT, out.toByteArray());
    }

    private record Image(int width, int height, byte[] rgba) {
    }

    private static int mipCount(int width, int height) {
        int levels = 1;
        int w = width;
        int h = height;
        while (w > 1 || h > 1) {
            w = Math.max(1, w / 2);
            h = Math.max(1, h / 2);
            levels++;
        }
        return levels;
    }

    private static Image downsample(Image src) {
        int w = Math.max(1, src.width / 2);
        int h = Math.max(1, src.height / 2);
        byte[] dst = new byte[w * h * 4];
        for (int y = 0; y < h; y++) {
            int y0 = Math.min(2 * y, src.height - 1);
            int y1 = Math.min(2 * y + 1, src.height - 1);
            for (int x = 0; x < w; x++) {
                int x0 = Math.min(2 * x, src.width - 1);
                int x1 = Math.min(2 * x + 1, src.width - 1);
                for (int c = 0; c < 4; c++) {
                    int sum = px(src, x0, y0, c) + px(src, x1, y0, c) + px(src, x0, y1, c) + px(src, x1, y1, c);
                    dst[(y * w + x) * 4 + c] = (byte) ((sum + 2) >> 2);
                }
            }
        }
        return new Image(w, h, dst);
    }

    private static int px(Image img, int x, int y, int c) {
        return img.rgba[(y * img.width + x) * 4 + c] & 0xFF;
    }

    private static Image flip(Image img) {
        byte[] out = new byte[img.rgba.length];
        int row = img.width * 4;
        for (int y = 0; y < img.height; y++) {
            System.arraycopy(img.rgba, y * row, out, (img.height - 1 - y) * row, row);
        }
        return new Image(img.width, img.height, out);
    }

    private static Image decode(byte[] src) {
        Cursor cur = new Cursor(src);
        String magic = cur.token();
        boolean ascii = "P3".equals(magic) || "P2".equals(magic);
        boolean gray = "P2".equals(magic) || "P5".equals(magic);
        if (!ascii && !gray && !"P6".equals(magic)) {
            throw new IllegalArgumentException("Kein unterstütztes Netpbm-Format: " + magic);
        }
        int width = cur.number();
        int height = cur.number();
        int maxVal = cur.number();
        if (width <= 0 || height <= 0 || (long) width * height > (1L << 26) || maxVal <= 0 || maxVal > 255) {
            throw new IllegalArgumentException("Ungültiger Netpbm-Header");
        }
        if (!ascii) {
            cur.pos++;
        }
        int channels = gray ? 1 : 3;
        byte[] rgba = new byte[width * height * 4];
        for (int i = 0; i < width * height; i++) {
            int[] v = new int[3];
            for (int c = 0; c < channels; c++) {
                int raw = ascii ? cur.number() : cur.rawByte();
                if (raw > maxVal) {
                    throw new IllegalArgumentException("Pixelwert > maxVal");
                }
                v[c] = (raw * 255 + maxVal / 2) / maxVal;
            }
            if (gray) {
                v[1] = v[0];
                v[2] = v[0];
            }
            rgba[i * 4] = (byte) v[0];
            rgba[i * 4 + 1] = (byte) v[1];
            rgba[i * 4 + 2] = (byte) v[2];
            rgba[i * 4 + 3] = (byte) 0xFF;
        }
        return new Image(width, height, rgba);
    }

    /** Minimaler Netpbm-Tokenizer (ASCII-Header mit {@code #}-Kommentaren). */
    private static final class Cursor {
        private final byte[] data;
        private int pos;

        Cursor(byte[] data) {
            this.data = data;
        }

        String token() {
            skipSpaceAndComments();
            int start = pos;
            while (pos < data.length && !Character.isWhitespace(data[pos]) && data[pos] != '#') {
                pos++;
            }
            if (start == pos) {
                throw new IllegalArgumentException("Unerwartetes Dateiende");
            }
            return new String(data, start, pos - start, StandardCharsets.US_ASCII);
        }

        int number() {
            String token = token();
            int value = 0;
            for (int i = 0; i < token.length(); i++) {
                char ch = token.charAt(i);
                if (ch < '0' || ch > '9' || value > 100_000_000) {
                    throw new IllegalArgumentException("Ungültige Zahl: " + token);
                }
                value = value * 10 + (ch - '0');
            }
            return value;
        }

        int rawByte() {
            if (pos >= data.length) {
                throw new IllegalArgumentException("Unerwartetes Dateiende");
            }
            return data[pos++] & 0xFF;
        }

        private void skipSpaceAndComments() {
            while (pos < data.length) {
                if (data[pos] == '#') {
                    while (pos < data.length && data[pos] != '\n') {
                        pos++;
                    }
                } else if (Character.isWhitespace(data[pos])) {
                    pos++;
                } else {
                    return;
                }
            }
        }
    }
}

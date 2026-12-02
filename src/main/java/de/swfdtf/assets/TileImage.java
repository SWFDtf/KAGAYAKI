package de.swfdtf.assets;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

/**
 * Unveränderliches CPU-Bild aus ARGB-Pixeln (nicht vormultipliziert), Eingabe und Ausgabe des
 * {@link TiledMapRenderer}s.
 *
 * @param width Breite in Pixeln
 * @param height Höhe in Pixeln
 * @param argb {@code width * height} Pixel im Format {@code 0xAARRGGBB}, zeilenweise
 */
public record TileImage(int width, int height, int[] argb) {

    /**
     * Prüft die Größe und kopiert die Pixel.
     *
     * @param width Breite
     * @param height Höhe
     * @param argb Pixel
     */
    public TileImage {
        if (width < 0 || height < 0 || argb.length != width * height) {
            throw new IllegalArgumentException("Pixelanzahl passt nicht zu " + width + "x" + height);
        }
        argb = argb.clone();
    }

    /**
     * Liefert eine Kopie der Pixel.
     *
     * @return {@code width * height} ARGB-Werte
     */
    @Override
    public int[] argb() {
        return argb.clone();
    }

    /**
     * Liefert ein Pixel.
     *
     * @param x Spalte
     * @param y Zeile
     * @return {@code 0xAARRGGBB}
     */
    public int pixel(int x, int y) {
        return argb[y * width + x];
    }

    /**
     * Dekodiert die oberste Mip-Stufe eines {@code texture.rgba}-Artefakts des {@link PpmTextureImporter}.
     *
     * @param ktex Artefakt-Bytes ({@code KTEX}, Breite, Höhe, Mips, RGBA8)
     * @return Bild
     * @throws IllegalArgumentException bei ungültigem Format
     */
    public static TileImage fromKtex(byte[] ktex) {
        if (ktex.length < 16 || !"KTEX".equals(new String(ktex, 0, 4, StandardCharsets.US_ASCII))) {
            throw new IllegalArgumentException("Kein KTEX-Artefakt");
        }
        ByteBuffer buffer = ByteBuffer.wrap(ktex).order(ByteOrder.LITTLE_ENDIAN);
        int width = buffer.getInt(4);
        int height = buffer.getInt(8);
        if (width < 0 || height < 0 || 16L + 4L * width * height > ktex.length) {
            throw new IllegalArgumentException("KTEX-Größe ungültig");
        }
        int[] pixels = new int[width * height];
        for (int i = 0; i < pixels.length; i++) {
            int o = 16 + 4 * i;
            pixels[i] = (ktex[o + 3] & 0xFF) << 24 | (ktex[o] & 0xFF) << 16 | (ktex[o + 1] & 0xFF) << 8
                    | (ktex[o + 2] & 0xFF);
        }
        return new TileImage(width, height, pixels);
    }
}

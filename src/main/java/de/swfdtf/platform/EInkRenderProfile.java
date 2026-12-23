package de.swfdtf.platform;

import java.nio.ByteBuffer;
import java.util.Objects;

/**
 * Renderprofil für E-Ink-Lesegeräte ({@code #5604}): wandelt ein RGBA-Bild der Engine in Graustufen mit
 * geordnetem 4×4-Bayer-Dithering. Geordnetes Dithering ist ortsfest: unveränderte Bildbereiche ergeben
 * unveränderte Ausgabepixel, sodass ein Teil-Refresh nur die wirklich geänderten Kacheln anfassen muss.
 *
 * @param levels Anzahl darstellbarer Graustufen (2 bis 256, typisch 16)
 */
public record EInkRenderProfile(int levels) {

    private static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};

    /**
     * Prüft die Stufenzahl.
     */
    public EInkRenderProfile {
        if (levels < 2 || levels > 256) {
            throw new IllegalArgumentException("levels muss zwischen 2 und 256 liegen: " + levels);
        }
    }

    /**
     * Wandelt RGBA-Pixel um.
     *
     * @param rgba     RGBA-Daten ab Position 0, {@code width * height * 4} Bytes
     * @param width    Breite
     * @param height   Höhe
     * @param bottomUp {@code true}, wenn die erste Zeile die unterste ist ({@code glReadPixels})
     * @return Graustufenbild, oberste Zeile zuerst
     */
    public EInkImage convert(ByteBuffer rgba, int width, int height, boolean bottomUp) {
        Objects.requireNonNull(rgba, "rgba");
        byte[] out = new byte[width * height];
        int steps = levels - 1;
        for (int y = 0; y < height; y++) {
            int row = bottomUp ? height - 1 - y : y;
            for (int x = 0; x < width; x++) {
                int i = (row * width + x) * 4;
                double luma = 0.2126 * (rgba.get(i) & 0xFF) + 0.7152 * (rgba.get(i + 1) & 0xFF)
                        + 0.0722 * (rgba.get(i + 2) & 0xFF);
                double threshold = (BAYER[(y & 3) * 4 + (x & 3)] + 0.5) / 16.0;
                int level = Math.min(steps, (int) Math.floor(luma / 255.0 * steps + threshold));
                out[y * width + x] = (byte) Math.round(level * 255.0 / steps);
            }
        }
        return new EInkImage(width, height, out);
    }
}

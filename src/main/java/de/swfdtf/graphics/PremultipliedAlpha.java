package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Kantenausblutung und Umwandlung nach vormultipliziertem Alpha ({@code #5650}).
 *
 * <p>{@link #bleedEdges(int, int, byte[])} füllt die Farbe voll transparenter Texel ringweise mit den Farben des
 * Sprite-Randes; das schützt alle Verarbeitungsschritte im nicht vormultiplizierten Raum (Filterung, Mipmaps,
 * Blockkompression, {@code SRC_ALPHA}-Blending) vor dunklen Säumen. {@link #convert(int, int, byte[])} liefert das
 * vormultiplizierte Ergebnis für {@code GL_ONE, GL_ONE_MINUS_SRC_ALPHA}; dort sind transparente Texel
 * definitionsgemäß wieder {@code (0, 0, 0, 0)}.</p>
 */
public final class PremultipliedAlpha {

    private PremultipliedAlpha() {
    }

    /**
     * Blutet die Randfarben in alle voll transparenten Texel aus; Alpha bleibt unverändert.
     *
     * @param width Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param rgba nicht vormultipliziertes RGBA8
     * @return neue Kopie mit ausgebluteten Farben
     * @throws IllegalArgumentException bei unpassender Puffergröße
     */
    public static byte[] bleedEdges(int width, int height, byte[] rgba) {
        Objects.requireNonNull(rgba, "rgba");
        if (width <= 0 || height <= 0 || rgba.length != width * height * 4) {
            throw new IllegalArgumentException("rgba muss width*height*4 Bytes haben");
        }
        byte[] out = rgba.clone();
        boolean[] filled = new boolean[width * height];
        boolean[] queued = new boolean[width * height];
        List<Integer> ring = new ArrayList<>();
        for (int i = 0; i < filled.length; i++) {
            filled[i] = out[i * 4 + 3] != 0;
        }
        for (int i = 0; i < filled.length; i++) {
            if (filled[i]) {
                enqueueNeighbours(i, width, height, filled, queued, ring);
            }
        }
        while (!ring.isEmpty()) {
            for (int index : ring) {
                average(index, width, height, filled, out);
            }
            List<Integer> next = new ArrayList<>();
            for (int index : ring) {
                filled[index] = true;
            }
            for (int index : ring) {
                enqueueNeighbours(index, width, height, filled, queued, next);
            }
            ring = next;
        }
        return out;
    }

    /**
     * Wandelt eine Textur nach vormultipliziertem Alpha um (nach vorheriger Kantenausblutung).
     *
     * @param width Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param rgba nicht vormultipliziertes RGBA8
     * @return vormultipliziertes RGBA8
     */
    public static byte[] convert(int width, int height, byte[] rgba) {
        return Texture.premultiplyRgba(bleedEdges(width, height, rgba));
    }

    private static void enqueueNeighbours(int index, int width, int height, boolean[] filled, boolean[] queued,
            List<Integer> target) {
        int x = index % width;
        int y = index / width;
        for (int ny = Math.max(0, y - 1); ny <= Math.min(height - 1, y + 1); ny++) {
            for (int nx = Math.max(0, x - 1); nx <= Math.min(width - 1, x + 1); nx++) {
                int n = ny * width + nx;
                if (!filled[n] && !queued[n]) {
                    queued[n] = true;
                    target.add(n);
                }
            }
        }
    }

    private static void average(int index, int width, int height, boolean[] filled, byte[] rgba) {
        int x = index % width;
        int y = index / width;
        int[] sum = new int[3];
        int count = 0;
        for (int ny = Math.max(0, y - 1); ny <= Math.min(height - 1, y + 1); ny++) {
            for (int nx = Math.max(0, x - 1); nx <= Math.min(width - 1, x + 1); nx++) {
                int n = ny * width + nx;
                if (filled[n]) {
                    for (int c = 0; c < 3; c++) {
                        sum[c] += rgba[n * 4 + c] & 0xFF;
                    }
                    count++;
                }
            }
        }
        for (int c = 0; c < 3; c++) {
            rgba[index * 4 + c] = (byte) ((sum[c] + count / 2) / count);
        }
    }
}

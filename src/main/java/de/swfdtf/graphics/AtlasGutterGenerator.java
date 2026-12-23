package de.swfdtf.graphics;

import de.swfdtf.math.Rect2f;

/**
 * Mipmap-Bleed-Guard ({@code #1502}): extrudiert die Randpixel jedes Sprites um {@value #GUTTER} px und richtet
 * Kachelgröße und -position auf {@value #ALIGNMENT} px (ein Texel auf Mip-Level 3) aus, bevor es in einen
 * {@link DynamicTextureAtlas} <b>ohne</b> zusätzliches Padding gepackt wird.
 */
public final class AtlasGutterGenerator {

    /** Extrusionsbreite in Pixeln. */
    public static final int GUTTER = 8;
    /** Ausrichtung der Kacheln in Pixeln ({@code 2^3}). */
    public static final int ALIGNMENT = 8;

    /**
     * Gepolstertes Sprite.
     *
     * @param width Breite inklusive Rand
     * @param height Höhe inklusive Rand
     * @param rgba gerade RGBA8-Pixel
     */
    public record Padded(int width, int height, byte[] rgba) {
    }

    private AtlasGutterGenerator() {
    }

    private static int paddedSize(int size) {
        return (size + 2 * GUTTER + ALIGNMENT - 1) / ALIGNMENT * ALIGNMENT;
    }

    /**
     * Extrudiert die Randpixel; der Inhalt liegt bei {@code (GUTTER, GUTTER)}.
     *
     * @param width Breite
     * @param height Höhe
     * @param rgba RGBA8-Pixel
     * @return gepolstertes Bild
     * @throws IllegalArgumentException bei unpassender Puffergröße
     */
    public static Padded extrude(int width, int height, byte[] rgba) {
        if (width <= 0 || height <= 0 || rgba.length != width * height * 4) {
            throw new IllegalArgumentException("Ungültiges Bild " + width + "x" + height);
        }
        int pw = paddedSize(width);
        int ph = paddedSize(height);
        byte[] out = new byte[pw * ph * 4];
        for (int y = 0; y < ph; y++) {
            int sy = Math.min(Math.max(y - GUTTER, 0), height - 1);
            for (int x = 0; x < pw; x++) {
                int sx = Math.min(Math.max(x - GUTTER, 0), width - 1);
                System.arraycopy(rgba, (sy * width + sx) * 4, out, (y * pw + x) * 4, 4);
            }
        }
        return new Padded(pw, ph, out);
    }

    /**
     * Erzeugt einen passenden Atlas (Padding 0, damit die Ausrichtung erhalten bleibt).
     *
     * @param initialSize Startgröße (Vielfaches von 8)
     * @param maxSize Höchstgröße
     * @return Atlas
     */
    public static DynamicTextureAtlas createAtlas(int initialSize, int maxSize) {
        if (initialSize % ALIGNMENT != 0 || maxSize % ALIGNMENT != 0) {
            throw new IllegalArgumentException("Atlasgrößen müssen Vielfache von " + ALIGNMENT + " sein");
        }
        return new DynamicTextureAtlas(initialSize, maxSize, 0);
    }

    /**
     * Packt ein Sprite samt extrudiertem Rand.
     *
     * @param atlas Atlas aus {@link #createAtlas}
     * @param key Schlüssel
     * @param width Breite
     * @param height Höhe
     * @param rgba RGBA8-Pixel
     * @throws IllegalStateException wenn der Atlas die Ausrichtung nicht einhält
     */
    public static void pack(DynamicTextureAtlas atlas, String key, int width, int height, byte[] rgba) {
        Padded p = extrude(width, height, rgba);
        DynamicTextureAtlas.AtlasRegion r = atlas.pack(key, p.width(), p.height(), p.rgba());
        if (r.x() % ALIGNMENT != 0 || r.y() % ALIGNMENT != 0) {
            throw new IllegalStateException("Kachel nicht ausgerichtet: " + r.x() + "," + r.y());
        }
    }

    /**
     * Liefert die UVs des eigentlichen Inhalts; bei jeder Verwendung neu abfragen, da der Atlas wachsen kann.
     *
     * @param atlas Atlas
     * @param key Schlüssel
     * @param width Inhaltsbreite
     * @param height Inhaltshöhe
     * @return normierte UVs
     */
    public static Rect2f contentUv(DynamicTextureAtlas atlas, String key, int width, int height) {
        DynamicTextureAtlas.AtlasRegion r = atlas.getRegion(key)
                .orElseThrow(() -> new IllegalArgumentException("Unbekannt: " + key));
        float aw = atlas.getAtlasWidth();
        float ah = atlas.getAtlasHeight();
        return new Rect2f((r.x() + GUTTER) / aw, (r.y() + GUTTER) / ah, width / aw, height / ah);
    }
}

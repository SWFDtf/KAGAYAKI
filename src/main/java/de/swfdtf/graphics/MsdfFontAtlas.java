package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * CPU-seitiger MSDF-Schriftatlas für den {@link MsdfFontRenderer} ({@code #1847}).
 *
 * <p>Erzeugt je Glyphe ein MTSDF ({@link MsdfGlyphGenerator}), packt alle Glyphen mit Shelf-Packing in eine
 * Bitmap (Zeile 0 unten, y nach oben) und berechnet das Layout als Instanzdaten für
 * {@link MsdfTextGlRenderer} ({@value MsdfTextGlRenderer#INSTANCE_FLOATS} Floats je Glyphe: Rechteck und
 * UV-Rechteck). Alle Stil- und Layoutgrößen sind in Em angegeben und damit unabhängig von der Atlasauflösung —
 * eine Vergrößerung ändert nur den Em-Pixelfaktor, nie die Atlasdaten.</p>
 */
public final class MsdfFontAtlas {

    /** Abstand zwischen Glyphen im Atlas in Texeln (verhindert Bluten durch bilineare Filterung). */
    private static final int GUTTER = 2;
    private static final int ATLAS_WIDTH = 512;

    private record Entry(double advanceEm, float u0, float v0, float u1, float v1, double quadX, double quadY,
                         double quadW, double quadH, boolean visible, int glyphId) {
    }

    /**
     * Ergebnis eines Text-Layouts.
     *
     * @param instances  Instanzdaten ({@value MsdfTextGlRenderer#INSTANCE_FLOATS} Floats je Glyphe)
     * @param count      Anzahl der sichtbaren Glyphen
     * @param advancePx  Gesamtvorschub des Texts in Pixeln
     */
    public record TextLayout(float[] instances, int count, float advancePx) {
    }

    private final OpenTypeFontFile font;
    private final int atlasEmPx;
    private final double pxRange;
    private final MsdfGlyphGenerator.MsdfBitmap bitmap;
    private final Map<Integer, Entry> entries;

    private MsdfFontAtlas(OpenTypeFontFile font, int atlasEmPx, double pxRange,
                          MsdfGlyphGenerator.MsdfBitmap bitmap, Map<Integer, Entry> entries) {
        this.font = font;
        this.atlasEmPx = atlasEmPx;
        this.pxRange = pxRange;
        this.bitmap = bitmap;
        this.entries = entries;
    }

    /**
     * Erzeugt den Atlas für die gegebenen Code Points.
     *
     * @param font        geparste Schrift
     * @param codePoints  Code Points, die der Atlas enthalten soll
     * @param atlasEmPx   Atlasauflösung in Pixeln je Em ({@code >= 8})
     * @param pxRange     Distanzbereich in Texeln ({@code > 0}); Effekte (Kontur, Schatten, Glühen) wirken bis
     *                    {@code pxRange / 2} Texel
     * @return Atlas
     */
    public static MsdfFontAtlas build(OpenTypeFontFile font, int[] codePoints, int atlasEmPx, double pxRange) {
        Objects.requireNonNull(font, "font");
        Objects.requireNonNull(codePoints, "codePoints");
        if (atlasEmPx < 8 || pxRange <= 0) {
            throw new IllegalArgumentException("atlasEmPx >= 8 und pxRange > 0 erforderlich");
        }
        double scale = (double) atlasEmPx / font.unitsPerEm();
        double upm = font.unitsPerEm();
        Map<Integer, Entry> entries = new HashMap<>();
        List<Integer> keys = new ArrayList<>();
        List<MsdfGlyphGenerator.MsdfBitmap> bitmaps = new ArrayList<>();
        int widest = ATLAS_WIDTH;
        for (int cp : codePoints) {
            if (entries.containsKey(cp) || keys.contains(cp)) {
                continue;
            }
            int glyph = font.glyphForCodepoint(cp);
            OpenTypeFontFile.GlyphOutline outline = font.outline(glyph);
            if (outline.contours().isEmpty()) {
                entries.put(cp, new Entry(font.advanceWidth(glyph) / upm, 0, 0, 0, 0, 0, 0, 0, 0, false, glyph));
                continue;
            }
            MsdfGlyphGenerator.MsdfBitmap bm = MsdfGlyphGenerator.generate(outline, scale, pxRange);
            widest = Math.max(widest, bm.width());
            keys.add(cp);
            bitmaps.add(bm);
        }
        int atlasW = widest;
        int[][] placements = new int[bitmaps.size()][];
        int x = 0;
        int y = 0;
        int rowHeight = 0;
        for (int i = 0; i < bitmaps.size(); i++) {
            MsdfGlyphGenerator.MsdfBitmap bm = bitmaps.get(i);
            if (x + bm.width() > atlasW) {
                x = 0;
                y += rowHeight + GUTTER;
                rowHeight = 0;
            }
            placements[i] = new int[] {x, y};
            x += bm.width() + GUTTER;
            rowHeight = Math.max(rowHeight, bm.height());
        }
        int atlasH = Math.max(1, y + rowHeight);
        float[] channels = new float[atlasW * atlasH * 4];
        for (int i = 0; i < bitmaps.size(); i++) {
            MsdfGlyphGenerator.MsdfBitmap bm = bitmaps.get(i);
            int ox = placements[i][0];
            int oy = placements[i][1];
            for (int row = 0; row < bm.height(); row++) {
                for (int col = 0; col < bm.width(); col++) {
                    for (int c = 0; c < 4; c++) {
                        channels[((oy + row) * atlasW + ox + col) * 4 + c] = bm.texel(col, row, c);
                    }
                }
            }
            int cp = keys.get(i);
            int glyph = font.glyphForCodepoint(cp);
            entries.put(cp, new Entry(font.advanceWidth(glyph) / upm,
                    (float) ox / atlasW, (float) oy / atlasH, (float) (ox + bm.width()) / atlasW,
                    (float) (oy + bm.height()) / atlasH,
                    -bm.translateX() / upm, -bm.translateY() / upm,
                    (double) bm.width() / atlasEmPx, (double) bm.height() / atlasEmPx, true, glyph));
        }
        MsdfGlyphGenerator.MsdfBitmap atlas = new MsdfGlyphGenerator.MsdfBitmap(atlasW, atlasH, channels, scale,
                0, 0, pxRange);
        return new MsdfFontAtlas(font, atlasEmPx, pxRange, atlas, entries);
    }

    /**
     * Liefert die Atlas-Bitmap (für {@link MsdfTextGlRenderer#uploadRgba16f}).
     *
     * @return Atlas-Bitmap, Zeile 0 unten
     */
    public MsdfGlyphGenerator.MsdfBitmap bitmap() {
        return bitmap;
    }

    /**
     * Liefert die Atlasauflösung.
     *
     * @return Pixel je Em im Atlas
     */
    public int atlasEmPx() {
        return atlasEmPx;
    }

    /**
     * Liefert den Distanzbereich.
     *
     * @return Distanzbereich in Texeln
     */
    public double pxRange() {
        return pxRange;
    }

    /**
     * Liefert die größte Wirkdistanz für Kontur, Schatten und Glühen.
     *
     * @return Distanz in Em ({@code pxRange / 2 / atlasEmPx})
     */
    public double maxEffectEm() {
        return pxRange / 2.0 / atlasEmPx;
    }

    /**
     * Prüft, ob der Atlas den Code Point enthält (auch Leerzeichen ohne Kontur).
     *
     * @param codePoint Code Point
     * @return {@code true}, wenn enthalten
     */
    public boolean contains(int codePoint) {
        return entries.containsKey(codePoint);
    }

    /**
     * Berechnet das Layout eines Texts (ein Vorschub je Code Point plus Legacy-{@code kern}).
     *
     * @param text  Text
     * @param penX  x der Grundlinie am Textanfang in Pixeln
     * @param penY  y der Grundlinie in Pixeln (y nach oben wie im Framebuffer)
     * @param emPx  Schriftgröße in Pixeln je Em (Atlasgröße mal Vergrößerungsfaktor)
     * @return Instanzdaten, Anzahl und Vorschub
     */
    public TextLayout layout(String text, float penX, float penY, float emPx) {
        Objects.requireNonNull(text, "text");
        int[] cps = text.codePoints().toArray();
        float[] instances = new float[cps.length * MsdfTextGlRenderer.INSTANCE_FLOATS];
        int count = 0;
        double pen = penX;
        int previousGlyph = -1;
        for (int cp : cps) {
            Entry e = entries.get(cp);
            if (e == null) {
                e = entries.get(0xFFFD);
            }
            if (e == null) {
                continue;
            }
            if (previousGlyph >= 0) {
                pen += (double) font.legacyKerning(previousGlyph, e.glyphId()) / font.unitsPerEm() * emPx;
            }
            if (e.visible()) {
                int base = count * MsdfTextGlRenderer.INSTANCE_FLOATS;
                instances[base] = (float) (pen + e.quadX() * emPx);
                instances[base + 1] = (float) (penY + e.quadY() * emPx);
                instances[base + 2] = (float) (e.quadW() * emPx);
                instances[base + 3] = (float) (e.quadH() * emPx);
                instances[base + 4] = e.u0();
                instances[base + 5] = e.v0();
                instances[base + 6] = e.u1();
                instances[base + 7] = e.v1();
                count++;
            }
            pen += e.advanceEm() * emPx;
            previousGlyph = e.glyphId();
        }
        return new TextLayout(instances, count, (float) (pen - penX));
    }
}

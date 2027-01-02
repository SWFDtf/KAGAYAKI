package de.swfdtf.graphics;

import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.function.BiFunction;

/**
 * Dekodiert Farbglyphen einer OpenType-Schrift ({@code #2651}) zu vormultiplizierten RGBA8-Bitmaps:
 *
 * <ul>
 *   <li>{@code COLR} v0 (Schichtliste) und {@code CPAL} (Paletten),</li>
 *   <li>{@code COLR} v1 (Paint-Graph): {@code PaintColrLayers}, {@code PaintSolid}, {@code PaintLinearGradient},
 *       {@code PaintGlyph}, {@code PaintColrGlyph}; weitere Paint-Formate (Radial-/Sweep-Verlauf, Transformationen,
 *       Composite) werden übersprungen und in {@link #unsupportedPaintCount()} gezählt,</li>
 *   <li>{@code CBLC}/{@code CBDT} (eingebettete PNG-Bitmaps, Index-Formate 1 und 3, Bildformate 17/18),</li>
 *   <li>{@code sbix} (PNG-Strikes).</li>
 * </ul>
 *
 * <p>PNG-Daten werden per STB dekodiert und beim Dekodieren vormultipliziert, damit bilineare Filterung am
 * Rand keine dunklen Säume ("Alpha-Halos") erzeugt.</p>
 */
public final class ColorGlyphDecoder {

    /** Art der Farbglyphen-Quelle. */
    public enum Kind {
        /** {@code COLR} Version 0. */
        COLR_V0,
        /** {@code COLR} Version 1. */
        COLR_V1,
        /** {@code CBDT}/{@code CBLC}-PNG. */
        CBDT,
        /** {@code sbix}-PNG. */
        SBIX
    }

    /**
     * Gerenderte Farbglyphe.
     *
     * @param width      Bitmap-Breite in Pixeln
     * @param height     Bitmap-Höhe in Pixeln
     * @param rgba       vormultiplizierte RGBA8-Pixel, zeilenweise von oben
     * @param left       linke Kante relativ zum Pen-Ursprung in Zielpixeln
     * @param top        obere Kante über der Grundlinie in Zielpixeln (nach oben positiv)
     * @param drawWidth  Breite auf dem Bildschirm in Zielpixeln
     * @param drawHeight Höhe auf dem Bildschirm in Zielpixeln
     * @param kind       Quelle der Glyphe
     */
    public record ColorBitmap(int width, int height, byte[] rgba, float left, float top, float drawWidth,
                              float drawHeight, Kind kind) {
    }

    private final OpenTypeFontFile font;
    private final ByteBuffer colr;
    private final ByteBuffer cpal;
    private final ByteBuffer cblc;
    private final ByteBuffer cbdt;
    private final ByteBuffer sbix;
    private int unsupportedPaints;
    private final int colrVersion;

    private ColorGlyphDecoder(OpenTypeFontFile font) {
        this.font = font;
        this.colr = buffer(font, "COLR");
        this.cpal = buffer(font, "CPAL");
        this.cblc = buffer(font, "CBLC");
        this.cbdt = buffer(font, "CBDT");
        this.sbix = buffer(font, "sbix");
        this.colrVersion = colr != null ? u16(colr, 0) : -1;
    }

    private static ByteBuffer buffer(OpenTypeFontFile font, String tag) {
        return font.hasTable(tag) ? ByteBuffer.wrap(font.tableBytes(tag)).order(ByteOrder.BIG_ENDIAN) : null;
    }

    /**
     * Öffnet die Farbtabellen einer Schrift.
     *
     * @param font geparste Schrift
     * @return Dekodierer (auch für Schriften ohne Farbtabellen; dann liefert {@link #kind(int)} stets {@code null})
     */
    public static ColorGlyphDecoder of(OpenTypeFontFile font) {
        return new ColorGlyphDecoder(Objects.requireNonNull(font, "font"));
    }

    private static int u8(ByteBuffer b, int pos) {
        return b.get(pos) & 0xFF;
    }

    private static int u16(ByteBuffer b, int pos) {
        return b.getShort(pos) & 0xFFFF;
    }

    private static long u32(ByteBuffer b, int pos) {
        return b.getInt(pos) & 0xFFFFFFFFL;
    }

    private static int u24(ByteBuffer b, int pos) {
        return (u8(b, pos) << 16) | (u8(b, pos + 1) << 8) | u8(b, pos + 2);
    }

    /**
     * Liefert die Zahl der bisher übersprungenen, nicht unterstützten {@code COLRv1}-Paint-Knoten.
     *
     * @return Anzahl
     */
    public int unsupportedPaintCount() {
        return unsupportedPaints;
    }

    // ------------------------------------------------------------------ Erkennung

    /**
     * Ermittelt, wie die Glyphe als Farbglyphe vorliegt (Priorität: COLRv1, COLRv0, CBDT, sbix).
     *
     * @param glyphId Glyph-ID
     * @return Quelle oder {@code null}, wenn die Glyphe keine Farbdaten besitzt
     */
    public Kind kind(int glyphId) {
        if (colr != null && cpal != null) {
            if (colrVersion >= 1 && findBasePaint(glyphId) >= 0) {
                return Kind.COLR_V1;
            }
            if (findBaseRecord(glyphId) >= 0) {
                return Kind.COLR_V0;
            }
        }
        if (cblc != null && cbdt != null && findCbdt(glyphId, Integer.MAX_VALUE) != null) {
            return Kind.CBDT;
        }
        if (sbix != null && sbixData(glyphId, Integer.MAX_VALUE) != null) {
            return Kind.SBIX;
        }
        return null;
    }

    // ------------------------------------------------------------------ Rendering

    /**
     * Rendert eine Farbglyphe.
     *
     * @param glyphId   Glyph-ID
     * @param pixelSize Zielgröße (Em in Pixeln)
     * @return Bitmap oder {@code null}, wenn die Glyphe keine Farbdaten besitzt oder nicht dekodierbar ist
     */
    public ColorBitmap render(int glyphId, float pixelSize) {
        Kind kind = kind(glyphId);
        if (kind == null) {
            return null;
        }
        return switch (kind) {
            case COLR_V0, COLR_V1 -> renderVector(glyphId, pixelSize, kind);
            case CBDT -> renderCbdt(glyphId, pixelSize);
            case SBIX -> renderSbix(glyphId, pixelSize);
        };
    }

    // ------------------------------------------------------------------ COLR / CPAL

    private int paletteNumber;

    /**
     * Wählt eine der {@code CPAL}-Paletten der Schrift für die folgenden Glyphen ({@code #2778}).
     *
     * @param number Nummer der Palette; jenseits der vorhandenen gilt die letzte
     */
    public void selectPalette(int number) {
        int palettes = cpal == null ? 1 : u16(cpal, 4);
        this.paletteNumber = Math.clamp(number, 0, Math.max(0, palettes - 1));
    }

    private int[] palette(int paletteIndex) {
        if (cpal == null || paletteIndex == 0xFFFF) {
            return new int[] {255, 255, 255, 255};
        }
        int entries = u16(cpal, 2);
        int firstRecord = u16(cpal, 12 + paletteNumber * 2);
        long recordsOffset = u32(cpal, 8);
        int pos = (int) recordsOffset + (firstRecord + Math.min(paletteIndex, entries - 1)) * 4;
        return new int[] {u8(cpal, pos + 2), u8(cpal, pos + 1), u8(cpal, pos), u8(cpal, pos + 3)};
    }

    private int findBaseRecord(int glyphId) {
        int count = u16(colr, 2);
        int base = (int) u32(colr, 4);
        int lo = 0;
        int hi = count - 1;
        while (lo <= hi) {
            int mid = (lo + hi) >>> 1;
            int gid = u16(colr, base + mid * 6);
            if (gid == glyphId) {
                return base + mid * 6;
            }
            if (gid < glyphId) {
                lo = mid + 1;
            } else {
                hi = mid - 1;
            }
        }
        return -1;
    }

    private int baseGlyphListOffset() {
        return (int) u32(colr, 14);
    }

    private int findBasePaint(int glyphId) {
        int list = baseGlyphListOffset();
        if (list == 0) {
            return -1;
        }
        long count = u32(colr, list);
        for (int i = 0; i < count; i++) {
            int rec = list + 4 + i * 6;
            if (u16(colr, rec) == glyphId) {
                return list + (int) u32(colr, rec + 2);
            }
        }
        return -1;
    }

    private ColorBitmap renderVector(int glyphId, float pixelSize, Kind kind) {
        double scale = pixelSize / font.unitsPerEm();
        List<Integer> involved = new ArrayList<>();
        collectGlyphs(glyphId, kind, involved, 0);
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        for (int g : involved) {
            OpenTypeFontFile.GlyphOutline o = font.outline(g);
            if (o.isEmpty()) {
                continue;
            }
            minX = Math.min(minX, o.xMin() * scale);
            maxX = Math.max(maxX, o.xMax() * scale);
            minY = Math.min(minY, o.yMin() * scale);
            maxY = Math.max(maxY, o.yMax() * scale);
        }
        if (minX > maxX) {
            return null;
        }
        int left = (int) Math.floor(minX) - 1;
        int top = (int) Math.ceil(maxY) + 1;
        int w = (int) Math.ceil(maxX) + 1 - left;
        int h = top - ((int) Math.floor(minY) - 1);
        Canvas canvas = new Canvas(w, h, -left, top, scale);
        if (kind == Kind.COLR_V1) {
            paint(findBasePaint(glyphId), canvas, null, 0);
        } else {
            int rec = findBaseRecord(glyphId);
            int first = u16(colr, rec + 2);
            int num = u16(colr, rec + 4);
            int layers = (int) u32(colr, 8);
            for (int i = 0; i < num; i++) {
                int lp = layers + (first + i) * 4;
                canvas.fill(font.outline(u16(colr, lp)), palette(u16(colr, lp + 2)), 1f, null);
            }
        }
        return new ColorBitmap(w, h, canvas.toPremultipliedBytes(), left, top, w, h, kind);
    }

    private void collectGlyphs(int glyphId, Kind kind, List<Integer> out, int depth) {
        if (depth > 8) {
            return;
        }
        if (kind == Kind.COLR_V0) {
            int rec = findBaseRecord(glyphId);
            int first = u16(colr, rec + 2);
            int num = u16(colr, rec + 4);
            int layers = (int) u32(colr, 8);
            for (int i = 0; i < num; i++) {
                out.add(u16(colr, layers + (first + i) * 4));
            }
        } else {
            collectPaintGlyphs(findBasePaint(glyphId), out, depth);
        }
    }

    private void collectPaintGlyphs(int paint, List<Integer> out, int depth) {
        if (paint < 0 || depth > 8) {
            return;
        }
        int format = u8(colr, paint);
        switch (format) {
            case 1 -> {
                int n = u8(colr, paint + 1);
                int first = (int) u32(colr, paint + 2);
                int layerList = (int) u32(colr, 18);
                for (int i = 0; i < n; i++) {
                    collectPaintGlyphs(layerList + (int) u32(colr, layerList + 4 + (first + i) * 4), out, depth + 1);
                }
            }
            case 10 -> {
                out.add(u16(colr, paint + 4));
                collectPaintGlyphs(paint + u24(colr, paint + 1), out, depth + 1);
            }
            case 11 -> collectPaintGlyphs(findBasePaint(u16(colr, paint + 1)), out, depth + 1);
            default -> { }
        }
    }

    private void paint(int paint, Canvas canvas, float[] mask, int depth) {
        if (paint < 0 || depth > 16) {
            return;
        }
        int format = u8(colr, paint);
        switch (format) {
            case 1 -> {
                int n = u8(colr, paint + 1);
                int first = (int) u32(colr, paint + 2);
                int layerList = (int) u32(colr, 18);
                for (int i = 0; i < n; i++) {
                    paint(layerList + (int) u32(colr, layerList + 4 + (first + i) * 4), canvas, mask, depth + 1);
                }
            }
            case 2 -> canvas.fillMask(mask, palette(u16(colr, paint + 1)), u16(colr, paint + 3) / 16384f);
            case 4 -> paintLinearGradient(paint, canvas, mask);
            case 10 -> {
                float[] coverage = canvas.coverage(font.outline(u16(colr, paint + 4)));
                if (mask != null) {
                    for (int i = 0; i < coverage.length; i++) {
                        coverage[i] *= mask[i];
                    }
                }
                paint(paint + u24(colr, paint + 1), canvas, coverage, depth + 1);
            }
            case 11 -> paint(findBasePaint(u16(colr, paint + 1)), canvas, mask, depth + 1);
            default -> unsupportedPaints++;
        }
    }

    private void paintLinearGradient(int paint, Canvas canvas, float[] mask) {
        int line = paint + u24(colr, paint + 1);
        double x0 = colr.getShort(paint + 4);
        double y0 = colr.getShort(paint + 6);
        double x1 = colr.getShort(paint + 8);
        double y1 = colr.getShort(paint + 10);
        double x2 = colr.getShort(paint + 12);
        double y2 = colr.getShort(paint + 14);
        int extend = u8(colr, line);
        int stops = u16(colr, line + 1);
        List<double[]> list = new ArrayList<>();
        for (int i = 0; i < stops; i++) {
            int s = line + 3 + i * 6;
            int[] c = palette(u16(colr, s + 2));
            double alpha = c[3] / 255.0 * (colr.getShort(s + 4) / 16384.0);
            list.add(new double[] {colr.getShort(s) / 16384.0, c[0], c[1], c[2], alpha});
        }
        list.sort(Comparator.comparingDouble(a -> a[0]));
        double d1x = x1 - x0;
        double d1y = y1 - y0;
        double d2x = x2 - x0;
        double d2y = y2 - y0;
        double nx = -d2y;
        double ny = d2x;
        double nn = nx * nx + ny * ny;
        if (stops == 0 || nn == 0) {
            unsupportedPaints++;
            return;
        }
        double k = (d1x * nx + d1y * ny) / nn;
        double gx = nx * k;
        double gy = ny * k;
        double gg = gx * gx + gy * gy;
        if (gg == 0) {
            unsupportedPaints++;
            return;
        }
        canvas.fillGradient(mask, (ux, uy) -> {
            double t = ((ux - x0) * gx + (uy - y0) * gy) / gg;
            if (extend == 1) {
                t = t - Math.floor(t);
            } else if (extend == 2) {
                double m = t - 2 * Math.floor(t / 2);
                t = m > 1 ? 2 - m : m;
            } else {
                t = Math.max(0, Math.min(1, t));
            }
            double[] prev = list.get(0);
            if (t <= prev[0]) {
                return new double[] {prev[1], prev[2], prev[3], prev[4]};
            }
            for (int i = 1; i < list.size(); i++) {
                double[] cur = list.get(i);
                if (t <= cur[0]) {
                    double f = cur[0] == prev[0] ? 1 : (t - prev[0]) / (cur[0] - prev[0]);
                    return new double[] {prev[1] + (cur[1] - prev[1]) * f, prev[2] + (cur[2] - prev[2]) * f,
                            prev[3] + (cur[3] - prev[3]) * f, prev[4] + (cur[4] - prev[4]) * f};
                }
                prev = cur;
            }
            return new double[] {prev[1], prev[2], prev[3], prev[4]};
        });
    }

    /** Float-Leinwand (vormultipliziert) für Vektor-Farbglyphen. */
    private static final class Canvas {
        private final int width;
        private final int height;
        private final double originX;
        private final double baseline;
        private final double scale;
        private final float[] rgba;

        Canvas(int width, int height, double originX, double baseline, double scale) {
            this.width = width;
            this.height = height;
            this.originX = originX;
            this.baseline = baseline;
            this.scale = scale;
            this.rgba = new float[width * height * 4];
        }

        float[] coverage(OpenTypeFontFile.GlyphOutline outline) {
            return outline.isEmpty() ? new float[width * height]
                    : OutlineRasterizer.coverage(outline, scale, width, height, originX, baseline);
        }

        void fill(OpenTypeFontFile.GlyphOutline outline, int[] color, float alpha, float[] mask) {
            float[] cov = coverage(outline);
            if (mask != null) {
                for (int i = 0; i < cov.length; i++) {
                    cov[i] *= mask[i];
                }
            }
            fillMask(cov, color, alpha);
        }

        void fillMask(float[] mask, int[] color, float alpha) {
            float a = color[3] / 255f * alpha;
            for (int i = 0; i < width * height; i++) {
                float m = mask == null ? 1f : mask[i];
                composite(i, color[0] / 255f, color[1] / 255f, color[2] / 255f, a * m);
            }
        }

        void fillGradient(float[] mask, BiFunction<Double, Double, double[]> color) {
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int i = y * width + x;
                    float m = mask == null ? 1f : mask[i];
                    if (m <= 0f) {
                        continue;
                    }
                    double ux = (x + 0.5 - originX) / scale;
                    double uy = (baseline - (y + 0.5)) / scale;
                    double[] c = color.apply(ux, uy);
                    composite(i, (float) (c[0] / 255), (float) (c[1] / 255), (float) (c[2] / 255),
                            (float) c[3] * m);
                }
            }
        }

        private void composite(int pixel, float r, float g, float b, float a) {
            if (a <= 0f) {
                return;
            }
            int o = pixel * 4;
            float inv = 1f - a;
            rgba[o] = r * a + rgba[o] * inv;
            rgba[o + 1] = g * a + rgba[o + 1] * inv;
            rgba[o + 2] = b * a + rgba[o + 2] * inv;
            rgba[o + 3] = a + rgba[o + 3] * inv;
        }

        byte[] toPremultipliedBytes() {
            byte[] out = new byte[rgba.length];
            for (int i = 0; i < rgba.length; i++) {
                out[i] = (byte) Math.round(Math.max(0f, Math.min(1f, rgba[i])) * 255f);
            }
            return out;
        }
    }

    // ------------------------------------------------------------------ CBDT / CBLC

    /** Gefundenes eingebettetes Bild. */
    private record Embedded(int ppem, int bearingX, int bearingY, byte[] png) {
    }

    private Embedded findCbdt(int glyphId, int wantedPpem) {
        long sizes = u32(cblc, 4);
        Embedded best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (int s = 0; s < sizes; s++) {
            int size = 8 + s * 48;
            int start = u16(cblc, size + 40);
            int end = u16(cblc, size + 42);
            if (glyphId < start || glyphId > end) {
                continue;
            }
            int ppem = u8(cblc, size + 44);
            Embedded candidate = lookupInStrike(size, glyphId, ppem);
            if (candidate == null) {
                continue;
            }
            int distance = ppem >= wantedPpem ? ppem - wantedPpem : 1000 + wantedPpem - ppem;
            if (wantedPpem == Integer.MAX_VALUE) {
                distance = 0;
            }
            if (distance < bestDistance) {
                bestDistance = distance;
                best = candidate;
            }
        }
        return best;
    }

    private Embedded lookupInStrike(int sizeRecord, int glyphId, int ppem) {
        int arrayOffset = (int) u32(cblc, sizeRecord);
        long tables = u32(cblc, sizeRecord + 8);
        for (int t = 0; t < tables; t++) {
            int entry = arrayOffset + t * 8;
            int first = u16(cblc, entry);
            int last = u16(cblc, entry + 2);
            if (glyphId < first || glyphId > last) {
                continue;
            }
            int sub = arrayOffset + (int) u32(cblc, entry + 4);
            int indexFormat = u16(cblc, sub);
            int imageFormat = u16(cblc, sub + 2);
            int imageOffset = (int) u32(cblc, sub + 4);
            int slot = glyphId - first;
            int from;
            int to;
            if (indexFormat == 1) {
                from = (int) u32(cblc, sub + 8 + slot * 4);
                to = (int) u32(cblc, sub + 8 + (slot + 1) * 4);
            } else if (indexFormat == 3) {
                from = u16(cblc, sub + 8 + slot * 2);
                to = u16(cblc, sub + 8 + (slot + 1) * 2);
            } else {
                return null;
            }
            if (to <= from) {
                return null;
            }
            int pos = imageOffset + from;
            int bearingX;
            int bearingY;
            if (imageFormat == 17) {
                bearingX = cbdt.get(pos + 2);
                bearingY = cbdt.get(pos + 3);
                pos += 5;
            } else if (imageFormat == 18) {
                bearingX = cbdt.get(pos + 2);
                bearingY = cbdt.get(pos + 3);
                pos += 8;
            } else {
                return null;
            }
            int len = (int) u32(cbdt, pos);
            byte[] png = new byte[len];
            cbdt.get(pos + 4, png);
            return new Embedded(ppem, bearingX, bearingY, png);
        }
        return null;
    }

    private ColorBitmap renderCbdt(int glyphId, float pixelSize) {
        Embedded e = findCbdt(glyphId, Math.round(pixelSize));
        if (e == null) {
            return null;
        }
        return fromPng(e.png(), e.bearingX(), e.bearingY(), pixelSize / e.ppem(), Kind.CBDT);
    }

    // ------------------------------------------------------------------ sbix

    private record SbixImage(int ppem, int originX, int originY, byte[] png) {
    }

    private SbixImage sbixData(int glyphId, int wantedPpem) {
        long strikes = u32(sbix, 4);
        SbixImage best = null;
        int bestDistance = Integer.MAX_VALUE;
        int numGlyphs = font.numGlyphs();
        for (int s = 0; s < strikes; s++) {
            int strike = (int) u32(sbix, 8 + s * 4);
            int ppem = u16(sbix, strike);
            if (glyphId + 1 > numGlyphs) {
                continue;
            }
            int from = (int) u32(sbix, strike + 4 + glyphId * 4);
            int to = (int) u32(sbix, strike + 4 + (glyphId + 1) * 4);
            if (to - from <= 8) {
                continue;
            }
            int pos = strike + from;
            if (u8(sbix, pos + 4) != 'p' || u8(sbix, pos + 5) != 'n' || u8(sbix, pos + 6) != 'g') {
                continue;
            }
            byte[] png = new byte[to - from - 8];
            sbix.get(pos + 8, png);
            int distance = wantedPpem == Integer.MAX_VALUE ? 0
                    : ppem >= wantedPpem ? ppem - wantedPpem : 1000 + wantedPpem - ppem;
            if (distance < bestDistance) {
                bestDistance = distance;
                best = new SbixImage(ppem, sbix.getShort(pos), sbix.getShort(pos + 2), png);
            }
        }
        return best;
    }

    private ColorBitmap renderSbix(int glyphId, float pixelSize) {
        SbixImage image = sbixData(glyphId, Math.round(pixelSize));
        if (image == null) {
            return null;
        }
        float scale = pixelSize / image.ppem();
        ColorBitmap raw = fromPng(image.png(), image.originX(), 0, scale, Kind.SBIX);
        if (raw == null) {
            return null;
        }
        return new ColorBitmap(raw.width(), raw.height(), raw.rgba(), image.originX() * scale,
                (image.originY() + raw.height()) * scale, raw.drawWidth(), raw.drawHeight(), Kind.SBIX);
    }

    private static ColorBitmap fromPng(byte[] png, int bearingX, int bearingY, float scale, Kind kind) {
        ByteBuffer data = MemoryUtil.memAlloc(png.length);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            data.put(png).flip();
            IntBuffer w = stack.mallocInt(1);
            IntBuffer h = stack.mallocInt(1);
            IntBuffer c = stack.mallocInt(1);
            ByteBuffer pixels = STBImage.stbi_load_from_memory(data, w, h, c, 4);
            if (pixels == null) {
                return null;
            }
            try {
                byte[] out = new byte[w.get(0) * h.get(0) * 4];
                for (int i = 0; i < out.length; i += 4) {
                    int a = pixels.get(i + 3) & 0xFF;
                    out[i] = (byte) (((pixels.get(i) & 0xFF) * a + 127) / 255);
                    out[i + 1] = (byte) (((pixels.get(i + 1) & 0xFF) * a + 127) / 255);
                    out[i + 2] = (byte) (((pixels.get(i + 2) & 0xFF) * a + 127) / 255);
                    out[i + 3] = (byte) a;
                }
                return new ColorBitmap(w.get(0), h.get(0), out, bearingX * scale, bearingY * scale,
                        w.get(0) * scale, h.get(0) * scale, kind);
            } finally {
                STBImage.stbi_image_free(pixels);
            }
        } finally {
            MemoryUtil.memFree(data);
        }
    }
}

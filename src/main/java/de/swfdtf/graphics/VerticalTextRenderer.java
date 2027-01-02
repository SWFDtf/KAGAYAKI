package de.swfdtf.graphics;

import de.swfdtf.math.ColorMatrix4f;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Setzt Text senkrecht ({@code #2700}): Spalten von rechts nach links nach {@link VerticalTextLayout}, mit Furigana
 * rechts ({@code {ruby=…}}) und zusätzlich links nach {@code |} ({@code #2655}), Zhuyin neben jedem Zeichen
 * ({@code #2663}) und Lesemarken links unten ({@code {kunten=レ}}, {@code #2712}).
 */
public final class VerticalTextRenderer {

    /** Spaltenabstand in Schriftgrößen: Zelle plus je eine halbe Lesehilfe beiderseits. */
    public static final float PITCH = 2.0f;

    private static final float RUBY = 0.5f;
    private static final float ZHUYIN = 0.3f;
    private static final float KUNTEN = 0.4f;
    private static final float BASELINE = 0.88f;

    private VerticalTextRenderer() {
    }

    /** Rolle eines Zeichens. */
    public enum Role {
        /** Grundtext. */
        BASE,
        /** Lesehilfe rechts. */
        OVER,
        /** Lesehilfe links. */
        UNDER,
        /** Zhuyin-Zeichen. */
        ZHUYIN,
        /** Zhuyin-Ton neben der Zhuyin-Spalte. */
        TONE,
        /** Lesemarke. */
        KUNTEN
    }

    /**
     * Ein gesetztes Zeichen.
     *
     * @param codePoint Zeichen
     * @param role      Rolle
     * @param column    Spalte, 0 steht ganz rechts (Mongolisch: ganz links)
     * @param charIndex Zeichen des Grundtexts, für die Schreibmaschine
     * @param cell      Feld des Zeichens vor der Drehung
     * @param glyph     Bild vor der Drehung; leer ohne Kontur
     * @param pivot     Drehpunkt
     * @param degrees   Drehung im Uhrzeigersinn
     * @param atlas     Glyphen-Seite
     * @param uv        Ausschnitt
     * @param color     Farbe
     */
    public record Glyph(int codePoint, Role role, int column, int charIndex, Rect2f cell, Rect2f glyph, Vec2f pivot,
            float degrees, FontAtlas atlas, Rect2f uv, float[] color) {
    }

    /**
     * Ergebnis.
     *
     * @param glyphs  Zeichen
     * @param columns Anzahl Spalten
     * @param pitch   Spaltenbreite in Pixeln
     */
    public record Layout(List<Glyph> glyphs, int columns, float pitch) {
    }

    private record Annotation(int start, int end, String reading) {
    }

    /**
     * Setzt den Text.
     *
     * @param text     Text mit Tags
     * @param fonts    Schriften
     * @param size     Schriftgröße in Pixeln
     * @param right    rechte Kante der ersten Spalte
     * @param top      Oberkante
     * @param height   Spaltenhöhe
     * @param colorHex Grundfarbe
     * @param uploadGl Atlanten hochladen
     * @return Zeichen in Lesereihenfolge
     */
    public static Layout layout(TextTagParser.ParsedRichText text, FontManager fonts, float size, float right,
            float top, float height, String colorHex, boolean uploadGl) {
        String plain = text.plainText();
        float scaled = fonts.scaleFontSize(size);
        FontAtlas atlas = fonts.getAtlas(null, scaled, uploadGl);
        Map<Integer, float[]> colors = new HashMap<>();
        for (StyledTextLayout.GlyphQuad quad : StyledTextLayout.layout(text, fonts, Float.POSITIVE_INFINITY, size,
                1.0f, colorHex, uploadGl).getGlyphQuads()) {
            colors.put(quad.charIndex(), quad.colorRgba());
        }
        float[] base = SceneNode.parseHexRgba(colorHex);
        if (isMongolian(plain) && atlas.openType() != null) {
            return mongolian(plain, atlas, scaled, right, top, height, colors, base);
        }
        List<Glyph> out = new ArrayList<>();
        List<VerticalTextLayout.Column> columns = VerticalTextLayout.layoutColumns(plain,
                Math.max(1.0f, height / scaled), metrics(fonts, atlas, scaled, uploadGl),
                VerticalTextLayout.Options.DEFAULT);
        float pitch = scaled * PITCH;
        List<Annotation> annotations = annotations(text);
        for (int c = 0; c < columns.size(); c++) {
            float center = right - (c + 0.5f) * pitch;
            List<VerticalTextLayout.Cell> cells = columns.get(c).cells();
            for (VerticalTextLayout.Cell cell : cells) {
                float[] color = colors.getOrDefault(cell.start(), base);
                Rect2f box = new Rect2f(center - scaled * 0.5f, top + (float) cell.y() * scaled, scaled,
                        (float) cell.advance() * scaled);
                if (cell.kind() == VerticalTextLayout.CellKind.TATECHUYOKO) {
                    for (VerticalTextLayout.TcyGlyph tcy : cell.tcyGlyphs()) {
                        add(out, fonts, tcy.codePoint(), Role.BASE, c, cell.start(), box,
                                center + (float) tcy.originX() * scaled, top + (float) cell.originY() * scaled,
                                scaled, (float) tcy.scaleX(), 0, color, uploadGl);
                    }
                } else {
                    add(out, fonts, cell.codePoint(), Role.BASE, c, cell.start(), box,
                            center + (float) cell.originX() * scaled, top + (float) cell.originY() * scaled, scaled,
                            1.0f, cell.rotationDegrees(), color, uploadGl);
                }
            }
            for (Annotation annotation : annotations) {
                annotate(out, fonts, annotation, cells, c, center, top, scaled, base, uploadGl);
            }
        }
        return new Layout(List.copyOf(out), columns.size(), pitch);
    }

    /**
     * Zeichnet die Glyphen bis zum Schreibmaschinenstand.
     *
     * @param pipeline Pipeline
     * @param layout   Ergebnis von {@link #layout}
     * @param visible  sichtbare Grundzeichen, negativ für alle
     * @param alpha    Deckkraft
     */
    public static void render(RenderPipeline2D pipeline, Layout layout, int visible, float alpha) {
        for (Glyph glyph : layout.glyphs()) {
            if (visible >= 0 && glyph.charIndex() >= visible || glyph.glyph().width() <= 0) {
                continue;
            }
            float[] color = glyph.color().clone();
            color[3] *= alpha;
            // Der Atlas kann seit dem Layout gewachsen sein.
            FontAtlas.GlyphMetrics gm = glyph.atlas().getGlyph(glyph.codePoint());
            pipeline.drawTexturedQuadPivot(glyph.atlas().getGlTextureId(), glyph.glyph().x(), glyph.glyph().y(),
                    glyph.glyph().width(), glyph.glyph().height(), new Rect2f(gm.u0(), gm.v0(), gm.u1() - gm.u0(),
                            gm.v1() - gm.v0()), color, ColorMatrix4f.identity(),
                    glyph.degrees(), glyph.pivot().x(), glyph.pivot().y());
        }
    }

    private static boolean isMongolian(String text) {
        return text.codePoints().anyMatch(cp -> Character.UnicodeScript.of(cp) == Character.UnicodeScript.MONGOLIAN
                && Character.isLetter(cp));
    }

    /**
     * Mongolisch ({@code #2713}): jedes Wort wird waagerecht verbunden gesetzt und um 90° gedreht; die Spalten
     * laufen von links nach rechts. {@code right} bleibt die rechte Kante der ersten Spalte, die damit links beginnt
     * bei {@code right - pitch}.
     */
    private static Layout mongolian(String plain, FontAtlas atlas, float size, float right, float top, float height,
            Map<Integer, float[]> colors, float[] base) {
        OpenTypeShaper shaper = new OpenTypeShaper(atlas.openType());
        float scale = size / atlas.getBaseSize();
        float units = atlas.unitScale() * scale;
        float pitch = size * PITCH;
        List<Glyph> out = new ArrayList<>();
        int column = 0;
        float y = 0;
        int start = 0;
        while (start < plain.length()) {
            if (plain.charAt(start) == '\n') {
                column++;
                y = 0;
                start++;
                continue;
            }
            int end = start;
            while (end < plain.length() && plain.charAt(end) != ' ' && plain.charAt(end) != '\n') {
                end++;
            }
            // Das Leerzeichen hinter dem Wort gehört dazu.
            end = end < plain.length() && plain.charAt(end) == ' ' ? end + 1 : end;
            List<TextShaper.ShapedGlyph> word = shaper.shape(plain.substring(start, end), "mong",
                    TextShaper.Direction.LTR).glyphs();
            float length = 0;
            for (TextShaper.ShapedGlyph g : word) {
                length += g.xAdvance() * units;
            }
            if (y > 0 && y + length > height) {
                column++;
                y = 0;
            }
            float baseline = right - pitch + column * pitch + size * 0.2f;
            for (TextShaper.ShapedGlyph g : word) {
                FontAtlas.GlyphMetrics gm = atlas.getGlyph(FontAtlas.GLYPH_BASE + g.glyphId());
                float pen = top + y + g.xOffset() * units;
                float line = baseline + g.yOffset() * units;
                Rect2f quad = new Rect2f(line + gm.x0() * scale, pen + gm.y0() * scale, gm.width() * scale,
                        gm.height() * scale);
                int charIndex = start + g.cluster();
                out.add(new Glyph(FontAtlas.GLYPH_BASE + g.glyphId(), Role.BASE, column, charIndex,
                        new Rect2f(baseline - size * 0.2f, top + y, size, g.xAdvance() * units), quad,
                        new Vec2f(line, pen), 90, atlas, new Rect2f(gm.u0(), gm.v0(), gm.u1() - gm.u0(),
                                gm.v1() - gm.v0()), colors.getOrDefault(charIndex, base)));
                y += g.xAdvance() * units;
            }
            start = end;
        }
        return new Layout(List.copyOf(out), column + 1, pitch);
    }

    private static List<Annotation> annotations(TextTagParser.ParsedRichText text) {
        List<Annotation> result = new ArrayList<>();
        int at = 0;
        for (TextTagParser.TextSpan span : text.spans()) {
            if (span.inlineImagePath() != null) {
                continue;
            }
            int end = at + span.text().length();
            String reading = span.rubyReading();
            if (reading != null) {
                Annotation last = result.isEmpty() ? null : result.get(result.size() - 1);
                if (last != null && last.end() == at && last.reading().equals(reading)) {
                    result.set(result.size() - 1, new Annotation(last.start(), end, reading));
                } else {
                    result.add(new Annotation(at, end, reading));
                }
            }
            at = end;
        }
        return result;
    }

    private static void annotate(List<Glyph> out, FontManager fonts, Annotation annotation,
            List<VerticalTextLayout.Cell> cells, int column, float center, float top, float size, float[] color,
            boolean uploadGl) {
        List<VerticalTextLayout.Cell> base = cells.stream()
                .filter(cell -> cell.start() >= annotation.start() && cell.start() < annotation.end()).toList();
        if (base.isEmpty()) {
            return;
        }
        float from = top + (float) base.get(0).y() * size;
        float to = top + (float) (base.get(base.size() - 1).y() + base.get(base.size() - 1).advance()) * size;
        String reading = annotation.reading();
        if (reading.startsWith(TextTagParser.KUNTEN_MARK)) {
            String mark = reading.substring(TextTagParser.KUNTEN_MARK.length());
            // Auch zwei Marken bleiben im unteren linken Viertel.
            float small = Math.min(size * KUNTEN, size * 0.5f / mark.length());
            stack(out, fonts, mark, Role.KUNTEN, column, annotation.start(), center - size * 0.5f,
                    to - small * mark.length(), small, color, uploadGl);
        } else if (isZhuyin(reading)) {
            String[] syllables = reading.trim().split("\\s+");
            for (int i = 0; i < syllables.length && i < base.size(); i++) {
                zhuyin(out, fonts, syllables[i], column, base.get(i).start(), center + size * 0.5f,
                        top + (float) base.get(i).y() * size, size, color, uploadGl);
            }
        } else {
            int bar = reading.indexOf('|');
            float small = size * RUBY;
            String over = bar < 0 ? reading : reading.substring(0, bar);
            ruby(out, fonts, over, Role.OVER, column, annotation.start(), center + size * 0.5f, from, to, small, color,
                    uploadGl);
            if (bar >= 0) {
                ruby(out, fonts, reading.substring(bar + 1), Role.UNDER, column, annotation.start(),
                        center - size * 0.5f - small, from, to, small, color, uploadGl);
            }
        }
    }

    // Mittig zur Basis; reicht die Länge nicht, rücken die Zeichen enger statt in die Nachbarn zu ragen.
    private static void ruby(List<Glyph> out, FontManager fonts, String reading, Role role, int column, int charIndex,
            float left, float from, float to, float size, float[] color, boolean uploadGl) {
        int count = reading.codePointCount(0, reading.length());
        if (count == 0) {
            return;
        }
        float step = Math.min(size, (to - from) / count);
        if (count * size > to - from) {
            size = Math.max(step, size * 0.75f);
            step = Math.min(size, (to - from) / count);
        }
        float y = from + (to - from - step * count) * 0.5f;
        for (int cp : reading.codePoints().toArray()) {
            upright(out, fonts, cp, role, column, charIndex, left, y, size, color, uploadGl);
            y += step;
        }
    }

    private static void stack(List<Glyph> out, FontManager fonts, String text, Role role, int column, int charIndex,
            float left, float y, float size, float[] color, boolean uploadGl) {
        for (int cp : text.codePoints().toArray()) {
            upright(out, fonts, cp, role, column, charIndex, left, y, size, color, uploadGl);
            y += size;
        }
    }

    static boolean isZhuyin(String reading) {
        return reading.codePoints().anyMatch(cp -> cp >= 0x3105 && cp <= 0x312F)
                && reading.codePoints().allMatch(cp -> cp >= 0x3105 && cp <= 0x312F || Character.isWhitespace(cp)
                        || isTone(cp));
    }

    private static boolean isTone(int cp) {
        return cp == 0x02CA || cp == 0x02C7 || cp == 0x02CB || cp == 0x02D9;
    }

    private static void zhuyin(List<Glyph> out, FontManager fonts, String syllable, int column, int charIndex,
            float left, float cellTop, float size, float[] color, boolean uploadGl) {
        float small = size * ZHUYIN;
        int[] symbols = syllable.codePoints().filter(cp -> !isTone(cp)).toArray();
        float y = cellTop + (size - small * symbols.length) * 0.5f;
        float first = y;
        for (int cp : symbols) {
            upright(out, fonts, cp, Role.ZHUYIN, column, charIndex, left, y, small, color, uploadGl);
            y += small;
        }
        for (int cp : syllable.codePoints().filter(VerticalTextRenderer::isTone).toArray()) {
            // Der leichte Ton steht über der Spalte, die übrigen rechts neben dem letzten Zeichen.
            boolean light = cp == 0x02D9;
            upright(out, fonts, cp, Role.TONE, column, charIndex, light ? left : left + small,
                    light ? first - small * 0.5f : y - small * 1.25f, small, color, uploadGl);
        }
    }

    private static void upright(List<Glyph> out, FontManager fonts, int cp, Role role, int column, int charIndex,
            float left, float y, float size, float[] color, boolean uploadGl) {
        FontAtlas atlas = fonts.resolveAtlasForCodepoint(null, size, cp, uploadGl);
        atlas.ensureCodepoints(Character.toString(cp));
        float scale = size / atlas.getBaseSize();
        float advance = atlas.getGlyph(cp).advanceWidth() * scale;
        add(out, fonts, cp, role, column, charIndex, new Rect2f(left, y, size, size),
                left + (size - advance) * 0.5f, y + size * BASELINE, size, 1.0f, 0, color, uploadGl);
    }

    private static void add(List<Glyph> out, FontManager fonts, int cp, Role role, int column, int charIndex,
            Rect2f cell, float originX, float originY, float size, float squeeze, int degrees, float[] color,
            boolean uploadGl) {
        FontAtlas atlas = fonts.resolveAtlasForCodepoint(null, size, cp, uploadGl);
        atlas.ensureCodepoints(Character.toString(cp));
        FontAtlas.GlyphMetrics m = atlas.getGlyph(cp);
        float scale = size / atlas.getBaseSize();
        Rect2f glyph = new Rect2f(originX + m.x0() * scale * squeeze, originY + m.y0() * scale,
                m.width() * scale * squeeze, m.height() * scale);
        out.add(new Glyph(cp, role, column, charIndex, cell, glyph, new Vec2f(originX, originY), degrees, atlas,
                new Rect2f(m.u0(), m.v0(), m.u1() - m.u0(), m.v1() - m.v0()), color));
    }

    private static VerticalTextLayout.Metrics metrics(FontManager fonts, FontAtlas atlas, float size,
            boolean uploadGl) {
        float base = atlas.getBaseSize();
        return new VerticalTextLayout.Metrics() {
            private FontAtlas.GlyphMetrics glyph(int cp) {
                FontAtlas own = fonts.resolveAtlasForCodepoint(null, size, cp, uploadGl);
                own.ensureCodepoints(Character.toString(cp));
                return own.getGlyph(cp);
            }

            @Override
            public double horizontalAdvance(int cp, boolean vertical) {
                return glyph(cp).advanceWidth() / base;
            }

            @Override
            public double verticalAdvance(int cp, boolean vertical) {
                return 1.0;
            }

            @Override
            public double verticalOriginY(int cp, boolean vertical) {
                return BASELINE;
            }

            @Override
            public double[] ink(int cp, boolean vertical) {
                return null;
            }

            @Override
            public boolean hasVerticalForm(int cp) {
                return false;
            }

            @Override
            public double ascender() {
                return atlas.getAscent() / base;
            }

            @Override
            public double descender() {
                return -Math.abs(atlas.getDescent()) / base;
            }
        };
    }
}

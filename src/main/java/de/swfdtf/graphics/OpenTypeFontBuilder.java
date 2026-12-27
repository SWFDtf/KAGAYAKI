package de.swfdtf.graphics;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Deterministischer Schreiber für TrueType-Schriften mit {@code glyf}-Umrissen und optionalen
 * {@code GDEF}/{@code GSUB}/{@code GPOS}-Tabellen.
 *
 * <p>Dient als prozedurale Testfont-Quelle (kein Font-Download nötig) für Shaping ({@code #2622}),
 * MSDF ({@code #2625}) und Subsetting ({@code #2626}). {@link #assemble(Map)} wird zusätzlich vom
 * {@code FontSubsetterService} genutzt, um Tabellen zu einer gültigen {@code sfnt}-Datei mit Prüfsummen
 * zusammenzufügen. Zeitstempel in {@code head} sind 0, damit identische Eingaben bitidentische Dateien ergeben.</p>
 */
public final class OpenTypeFontBuilder {

    private record GlyphData(String name, int advance, List<OpenTypeFontFile.Contour> contours) {
    }

    private record LookupKey(boolean gsub, String script, String feature, int type, int flag) {
    }

    private static final class LookupData {
        private final LookupKey key;
        private final Map<Integer, Integer> single = new TreeMap<>();
        private final Map<Integer, List<int[]>> ligatures = new TreeMap<>();
        private final Map<Integer, Map<Integer, Integer>> pairs = new TreeMap<>();
        private final Map<Integer, OpenTypeFontFile.Anchor> markAnchors = new TreeMap<>();
        private final Map<Integer, OpenTypeFontFile.Anchor> baseAnchors = new TreeMap<>();

        LookupData(LookupKey key) {
            this.key = key;
        }
    }

    private final String familyName;
    private final int unitsPerEm;
    private final int ascender;
    private final int descender;
    private final List<GlyphData> glyphs = new ArrayList<>();
    private final SortedMap<Integer, Integer> cmap = new TreeMap<>();
    private final Set<Integer> markGlyphs = new TreeSet<>();
    private final Map<LookupKey, LookupData> lookups = new LinkedHashMap<>();
    private final Map<Integer, int[]> verticalMetrics = new TreeMap<>();
    private final Map<Integer, Integer> vertOrigins = new TreeMap<>();

    /**
     * Erzeugt einen Builder; Glyphe 0 ({@code .notdef}) wird als Rechteckrahmen angelegt.
     *
     * @param familyName Familienname für die {@code name}-Tabelle
     * @param unitsPerEm Einheiten pro Em (16–16384)
     * @param ascender   Ascender in Font-Einheiten
     * @param descender  Descender in Font-Einheiten (negativ)
     */
    public OpenTypeFontBuilder(String familyName, int unitsPerEm, int ascender, int descender) {
        this.familyName = Objects.requireNonNull(familyName, "familyName");
        if (unitsPerEm < 16 || unitsPerEm > 16384) {
            throw new IllegalArgumentException("unitsPerEm außerhalb 16..16384: " + unitsPerEm);
        }
        this.unitsPerEm = unitsPerEm;
        this.ascender = ascender;
        this.descender = descender;
        int w = unitsPerEm / 2;
        addGlyph(".notdef", w, List.of(rectangle(50, 0, w - 50, Math.max(100, ascender - 100))));
    }

    /**
     * Fügt eine Glyphe hinzu.
     *
     * @param name          Glyphname (nur informativ)
     * @param advanceWidth  Vorschubbreite
     * @param contours      Konturen (leer für Leerglyphen)
     * @return neue Glyph-ID
     */
    public int addGlyph(String name, int advanceWidth, List<OpenTypeFontFile.Contour> contours) {
        glyphs.add(new GlyphData(Objects.requireNonNull(name, "name"), advanceWidth, List.copyOf(contours)));
        return glyphs.size() - 1;
    }

    /**
     * Ordnet einem Codepoint eine Glyphe zu.
     *
     * @param codepoint Unicode-Codepoint
     * @param glyphId   Glyph-ID
     * @return dieser Builder
     */
    public OpenTypeFontBuilder mapCodepoint(int codepoint, int glyphId) {
        checkGlyph(glyphId);
        cmap.put(codepoint, glyphId);
        return this;
    }

    /**
     * Markiert eine Glyphe in {@code GDEF} als Mark (Klasse 3).
     *
     * @param glyphId Glyph-ID
     * @return dieser Builder
     */
    public OpenTypeFontBuilder markGlyph(int glyphId) {
        checkGlyph(glyphId);
        markGlyphs.add(glyphId);
        return this;
    }

    /**
     * Fügt eine Single-Substitution (GSUB 1) zum Lookup von Skript/Feature hinzu.
     *
     * @param script   Skript-Tag
     * @param feature  Feature-Tag
     * @param from     Eingabeglyphe
     * @param to       Ersatzglyphe
     * @return dieser Builder
     */
    public OpenTypeFontBuilder addSingleSubstitution(String script, String feature, int from, int to) {
        checkGlyph(from);
        checkGlyph(to);
        lookup(new LookupKey(true, script, feature, 1, 0)).single.put(from, to);
        return this;
    }

    /**
     * Fügt eine Ligatur (GSUB 4) hinzu; längere Ligaturen werden vor kürzeren geprüft.
     *
     * @param script     Skript-Tag
     * @param feature    Feature-Tag
     * @param ligature   Ergebnisglyphe
     * @param components Komponenten (mindestens zwei)
     * @return dieser Builder
     */
    public OpenTypeFontBuilder addLigature(String script, String feature, int ligature, int... components) {
        checkGlyph(ligature);
        if (components.length < 2) {
            throw new IllegalArgumentException("Ligatur benötigt mindestens zwei Komponenten");
        }
        for (int c : components) {
            checkGlyph(c);
        }
        int[] entry = new int[components.length + 1];
        entry[0] = ligature;
        System.arraycopy(components, 0, entry, 1, components.length);
        lookup(new LookupKey(true, script, feature, 4, 0)).ligatures
                .computeIfAbsent(components[0], k -> new ArrayList<>()).add(entry);
        return this;
    }

    /**
     * Fügt eine Paar-Anpassung (GPOS 2, Format 1, XAdvance der ersten Glyphe) hinzu.
     *
     * @param script   Skript-Tag
     * @param feature  Feature-Tag (typisch {@code kern})
     * @param left     erste Glyphe
     * @param right    zweite Glyphe
     * @param xAdvance Anpassung in Font-Einheiten
     * @return dieser Builder
     */
    public OpenTypeFontBuilder addPairAdjustment(String script, String feature, int left, int right, int xAdvance) {
        checkGlyph(left);
        checkGlyph(right);
        lookup(new LookupKey(false, script, feature, 2, 0)).pairs
                .computeIfAbsent(left, k -> new TreeMap<>()).put(right, xAdvance);
        return this;
    }

    /**
     * Fügt eine Mark-to-Base-Verankerung (GPOS 4, eine Mark-Klasse) hinzu.
     *
     * @param script      Skript-Tag
     * @param feature     Feature-Tag (typisch {@code mark}, {@code abvm}, {@code blwm})
     * @param base        Basisglyphe
     * @param baseAnchor  Anker an der Basis
     * @param mark        Markglyphe
     * @param markAnchor  Anker an der Mark
     * @return dieser Builder
     */
    public OpenTypeFontBuilder addMarkToBase(String script, String feature, int base,
                                             OpenTypeFontFile.Anchor baseAnchor, int mark,
                                             OpenTypeFontFile.Anchor markAnchor) {
        checkGlyph(base);
        checkGlyph(mark);
        LookupData data = lookup(new LookupKey(false, script, feature, 4, 0));
        data.baseAnchors.put(base, Objects.requireNonNull(baseAnchor, "baseAnchor"));
        data.markAnchors.put(mark, Objects.requireNonNull(markAnchor, "markAnchor"));
        return this;
    }

    private LookupData lookup(LookupKey key) {
        Objects.requireNonNull(key.script(), "script");
        Objects.requireNonNull(key.feature(), "feature");
        if (key.script().length() != 4 || key.feature().length() != 4) {
            throw new IllegalArgumentException("Skript- und Feature-Tags müssen 4 Zeichen lang sein");
        }
        return lookups.computeIfAbsent(key, LookupData::new);
    }

    private void checkGlyph(int glyphId) {
        if (glyphId < 0 || glyphId >= glyphs.size()) {
            throw new IllegalArgumentException("Unbekannte Glyph-ID: " + glyphId);
        }
    }

    /**
     * Liefert die aktuelle Glyphenanzahl.
     *
     * @return Anzahl Glyphen
     */
    public int glyphCount() {
        return glyphs.size();
    }

    /**
     * Erzeugt eine gefüllte rechteckige Kontur; die Punkte laufen wie bei TrueType-Außenkonturen
     * im Uhrzeigersinn (y nach oben).
     *
     * @param x0 linke Kante
     * @param y0 untere Kante
     * @param x1 rechte Kante
     * @param y1 obere Kante
     * @return Kontur
     */
    public static OpenTypeFontFile.Contour rectangle(int x0, int y0, int x1, int y1) {
        return new OpenTypeFontFile.Contour(new int[] {x0, x0, x1, x1}, new int[] {y0, y1, y1, y0},
                new boolean[] {true, true, true, true});
    }

    /**
     * Erzeugt eine geschlossene quadratische Kreis-/Ellipsenkontur aus acht Segmenten (im Uhrzeigersinn).
     *
     * @param cx Mittelpunkt x
     * @param cy Mittelpunkt y
     * @param rx Radius x
     * @param ry Radius y
     * @return Kontur
     */
    public static OpenTypeFontFile.Contour ellipse(int cx, int cy, int rx, int ry) {
        int n = 8;
        int[] xs = new int[n * 2];
        int[] ys = new int[n * 2];
        boolean[] on = new boolean[n * 2];
        double ctrl = 1.0 / Math.cos(Math.PI / n);
        for (int i = 0; i < n; i++) {
            double a = -2 * Math.PI * i / n;
            double am = -2 * Math.PI * (i + 0.5) / n;
            xs[2 * i] = (int) Math.round(cx + rx * Math.cos(a));
            ys[2 * i] = (int) Math.round(cy + ry * Math.sin(a));
            on[2 * i] = true;
            xs[2 * i + 1] = (int) Math.round(cx + rx * ctrl * Math.cos(am));
            ys[2 * i + 1] = (int) Math.round(cy + ry * ctrl * Math.sin(am));
            on[2 * i + 1] = false;
        }
        return new OpenTypeFontFile.Contour(xs, ys, on);
    }

    /**
     * Setzt vertikale Metriken einer Glyphe ({@code vmtx}); die Tabellen {@code vhea}/{@code vmtx} werden dann
     * mit {@code ascender - descender} als Standardvorschub für alle übrigen Glyphen geschrieben.
     *
     * @param glyphId        Glyph-ID
     * @param advanceHeight  vertikaler Vorschub in Font-Einheiten
     * @param topSideBearing oberer Seitenabstand in Font-Einheiten
     * @return dieser Builder
     */
    public OpenTypeFontBuilder setVerticalMetrics(int glyphId, int advanceHeight, int topSideBearing) {
        verticalMetrics.put(glyphId, new int[] {advanceHeight, topSideBearing});
        return this;
    }

    /**
     * Setzt den vertikalen Ursprung einer Glyphe ({@code VORG}); nicht gesetzte Glyphen erhalten den Ascender.
     *
     * @param glyphId Glyph-ID
     * @param originY y-Koordinate des vertikalen Ursprungs (y nach oben) in Font-Einheiten
     * @return dieser Builder
     */
    public OpenTypeFontBuilder setVertOriginY(int glyphId, int originY) {
        vertOrigins.put(glyphId, originY);
        return this;
    }

    /**
     * Serialisiert die Schrift.
     *
     * @return TrueType-Datei
     */
    public byte[] build() {
        Map<String, byte[]> tables = new TreeMap<>();
        Bin glyf = new Bin();
        int[] loca = new int[glyphs.size() + 1];
        int xMin = 0;
        int yMin = 0;
        int xMax = 0;
        int yMax = 0;
        int maxPoints = 0;
        int maxContours = 0;
        int[] lsb = new int[glyphs.size()];
        for (int g = 0; g < glyphs.size(); g++) {
            loca[g] = glyf.size();
            GlyphData data = glyphs.get(g);
            if (!data.contours().isEmpty()) {
                int[] box = encodeSimpleGlyph(glyf, data.contours());
                lsb[g] = box[0];
                xMin = Math.min(xMin, box[0]);
                yMin = Math.min(yMin, box[1]);
                xMax = Math.max(xMax, box[2]);
                yMax = Math.max(yMax, box[3]);
                maxPoints = Math.max(maxPoints, data.contours().stream().mapToInt(OpenTypeFontFile.Contour::size)
                        .sum());
                maxContours = Math.max(maxContours, data.contours().size());
            }
        }
        loca[glyphs.size()] = glyf.size();
        tables.put("glyf", glyf.toByteArray());
        Bin locaBin = new Bin();
        for (int offset : loca) {
            locaBin.u32(offset);
        }
        tables.put("loca", locaBin.toByteArray());

        int advanceMax = glyphs.stream().mapToInt(GlyphData::advance).max().orElse(0);
        tables.put("head", headTable(unitsPerEm, xMin, yMin, xMax, yMax, 1));
        Bin hhea = new Bin();
        hhea.u32(0x00010000).u16(ascender).u16(descender).u16(0).u16(advanceMax).u16(Math.min(0, xMin)).u16(0)
                .u16(xMax).u16(1).u16(0).u16(0).u16(0).u16(0).u16(0).u16(0).u16(0).u16(glyphs.size());
        tables.put("hhea", hhea.toByteArray());
        Bin maxp = new Bin();
        maxp.u32(0x00010000).u16(glyphs.size()).u16(maxPoints).u16(maxContours).u16(0).u16(0).u16(2)
                .u16(0).u16(0).u16(0).u16(0).u16(0).u16(0).u16(0).u16(0);
        tables.put("maxp", maxp.toByteArray());
        Bin hmtx = new Bin();
        for (int g = 0; g < glyphs.size(); g++) {
            hmtx.u16(glyphs.get(g).advance()).u16(lsb[g]);
        }
        tables.put("hmtx", hmtx.toByteArray());
        if (!verticalMetrics.isEmpty() || !vertOrigins.isEmpty()) {
            int defaultAdvance = ascender - descender;
            Bin vhea = new Bin();
            vhea.u32(0x00011000).u16(ascender).u16(descender).u16(0).u16(defaultAdvance).u16(0).u16(0).u16(0)
                    .u16(1).u16(0).u16(0).u16(0).u16(0).u16(0).u16(0).u16(0).u16(glyphs.size());
            tables.put("vhea", vhea.toByteArray());
            Bin vmtx = new Bin();
            for (int g = 0; g < glyphs.size(); g++) {
                int[] m = verticalMetrics.get(g);
                vmtx.u16(m != null ? m[0] : defaultAdvance).u16(m != null ? m[1] : 0);
            }
            tables.put("vmtx", vmtx.toByteArray());
        }
        if (!vertOrigins.isEmpty()) {
            Bin vorg = new Bin();
            vorg.u16(1).u16(0).u16(ascender).u16(vertOrigins.size());
            for (Map.Entry<Integer, Integer> e : vertOrigins.entrySet()) {
                vorg.u16(e.getKey()).u16(e.getValue());
            }
            tables.put("VORG", vorg.toByteArray());
        }
        tables.put("cmap", cmapTable(cmap));
        tables.put("name", nameTable(familyName));
        tables.put("post", postTable());
        if (!markGlyphs.isEmpty() || !lookups.isEmpty()) {
            tables.put("GDEF", gdefTable());
        }
        List<LookupData> gsubLookups = lookups.values().stream().filter(l -> l.key.gsub()).toList();
        List<LookupData> gposLookups = lookups.values().stream().filter(l -> !l.key.gsub()).toList();
        if (!gsubLookups.isEmpty()) {
            tables.put("GSUB", layoutTable(gsubLookups));
        }
        if (!gposLookups.isEmpty()) {
            tables.put("GPOS", layoutTable(gposLookups));
        }
        return assemble(tables);
    }

    private static int[] encodeSimpleGlyph(Bin out, List<OpenTypeFontFile.Contour> contours) {
        int xMin = Integer.MAX_VALUE;
        int yMin = Integer.MAX_VALUE;
        int xMax = Integer.MIN_VALUE;
        int yMax = Integer.MIN_VALUE;
        List<int[]> xs = new ArrayList<>();
        List<int[]> ys = new ArrayList<>();
        List<boolean[]> ons = new ArrayList<>();
        for (OpenTypeFontFile.Contour c : contours) {
            int[] x = c.x();
            int[] y = c.y();
            xs.add(x);
            ys.add(y);
            ons.add(c.onCurve());
            for (int i = 0; i < x.length; i++) {
                xMin = Math.min(xMin, x[i]);
                xMax = Math.max(xMax, x[i]);
                yMin = Math.min(yMin, y[i]);
                yMax = Math.max(yMax, y[i]);
            }
        }
        out.u16(contours.size()).u16(xMin).u16(yMin).u16(xMax).u16(yMax);
        int end = -1;
        for (int[] x : xs) {
            end += x.length;
            out.u16(end);
        }
        out.u16(0);
        for (boolean[] on : ons) {
            for (boolean b : on) {
                out.u8(b ? 1 : 0);
            }
        }
        int prev = 0;
        for (int[] x : xs) {
            for (int v : x) {
                out.u16(v - prev);
                prev = v;
            }
        }
        prev = 0;
        for (int[] y : ys) {
            for (int v : y) {
                out.u16(v - prev);
                prev = v;
            }
        }
        out.align(4);
        return new int[] {xMin, yMin, xMax, yMax};
    }

    /**
     * Erzeugt eine {@code head}-Tabelle (54 Byte) mit Zeitstempeln 0 und leerer Prüfsummenanpassung.
     *
     * @param unitsPerEm       Einheiten pro Em
     * @param xMin             globale Box
     * @param yMin             globale Box
     * @param xMax             globale Box
     * @param yMax             globale Box
     * @param indexToLocFormat 0 = kurze, 1 = lange {@code loca}-Offsets
     * @return Tabellenbytes
     */
    public static byte[] headTable(int unitsPerEm, int xMin, int yMin, int xMax, int yMax, int indexToLocFormat) {
        Bin head = new Bin();
        head.u32(0x00010000).u32(0x00010000).u32(0).u32(0x5F0F3CF5).u16(0x000B).u16(unitsPerEm)
                .u32(0).u32(0).u32(0).u32(0)
                .u16(xMin).u16(yMin).u16(xMax).u16(yMax)
                .u16(0).u16(8).u16(2).u16(indexToLocFormat).u16(0);
        return head.toByteArray();
    }

    /**
     * Erzeugt eine {@code cmap}-Tabelle mit Format 4 (BMP, sofern es in 64 KiB passt) und Format 12.
     *
     * @param mapping Codepoint → Glyph-ID
     * @return Tabellenbytes
     */
    public static byte[] cmapTable(SortedMap<Integer, Integer> mapping) {
        List<int[]> groups = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : mapping.entrySet()) {
            int cp = e.getKey();
            int gid = e.getValue();
            int[] last = groups.isEmpty() ? null : groups.get(groups.size() - 1);
            if (last != null && last[1] + 1 == cp && last[2] + (cp - last[0]) == gid) {
                last[1] = cp;
            } else {
                groups.add(new int[] {cp, cp, gid});
            }
        }
        Bin f12 = new Bin();
        f12.u16(12).u16(0).u32(16 + groups.size() * 12).u32(0).u32(groups.size());
        for (int[] g : groups) {
            f12.u32(g[0]).u32(g[1]).u32(g[2]);
        }
        List<int[]> bmp = new ArrayList<>();
        for (int[] g : groups) {
            if (g[0] <= 0xFFFE) {
                bmp.add(new int[] {g[0], Math.min(g[1], 0xFFFE), g[2]});
            }
        }
        bmp.add(new int[] {0xFFFF, 0xFFFF, 1});
        int segCount = bmp.size();
        int f4Length = 16 + segCount * 8;
        byte[] f4 = null;
        if (f4Length <= 0xFFFF) {
            Bin b = new Bin();
            int pow = Integer.highestOneBit(segCount);
            b.u16(4).u16(f4Length).u16(0).u16(segCount * 2).u16(pow * 2)
                    .u16(Integer.numberOfTrailingZeros(pow)).u16(segCount * 2 - pow * 2);
            for (int[] s : bmp) {
                b.u16(s[1]);
            }
            b.u16(0);
            for (int[] s : bmp) {
                b.u16(s[0]);
            }
            for (int[] s : bmp) {
                b.u16((s[2] - s[0]) & 0xFFFF);
            }
            for (int i = 0; i < segCount; i++) {
                b.u16(0);
            }
            f4 = b.toByteArray();
        }
        Bin out = new Bin();
        int numTables = f4 != null ? 2 : 1;
        out.u16(0).u16(numTables);
        int offset = 4 + numTables * 8;
        if (f4 != null) {
            out.u16(3).u16(1).u32(offset);
            offset += f4.length;
        }
        out.u16(3).u16(10).u32(offset);
        if (f4 != null) {
            out.bytes(f4);
        }
        out.bytes(f12.toByteArray());
        return out.toByteArray();
    }

    private static byte[] nameTable(String family) {
        String[] values = {family, "Regular", family + " Regular", family.replace(' ', '-')};
        int[] ids = {1, 2, 4, 6};
        Bin strings = new Bin();
        Bin out = new Bin();
        out.u16(0).u16(values.length).u16(6 + values.length * 12);
        for (int i = 0; i < values.length; i++) {
            byte[] utf16 = values[i].getBytes(StandardCharsets.UTF_16BE);
            out.u16(3).u16(1).u16(0x409).u16(ids[i]).u16(utf16.length).u16(strings.size());
            strings.bytes(utf16);
        }
        out.bytes(strings.toByteArray());
        return out.toByteArray();
    }

    /**
     * Erzeugt eine {@code post}-Tabelle Version 3.0 (ohne Glyphnamen).
     *
     * @return Tabellenbytes
     */
    public static byte[] postTable() {
        Bin post = new Bin();
        post.u32(0x00030000).u32(0).u16(-100).u16(50).u32(0).u32(0).u32(0).u32(0).u32(0);
        return post.toByteArray();
    }

    private byte[] gdefTable() {
        List<int[]> ranges = new ArrayList<>();
        for (int g = 1; g < glyphs.size(); g++) {
            int cls = markGlyphs.contains(g) ? OpenTypeFontFile.GLYPH_CLASS_MARK : OpenTypeFontFile.GLYPH_CLASS_BASE;
            int[] last = ranges.isEmpty() ? null : ranges.get(ranges.size() - 1);
            if (last != null && last[1] + 1 == g && last[2] == cls) {
                last[1] = g;
            } else {
                ranges.add(new int[] {g, g, cls});
            }
        }
        Bin out = new Bin();
        out.u16(1).u16(0).u16(12).u16(0).u16(0).u16(0);
        out.u16(2).u16(ranges.size());
        for (int[] r : ranges) {
            out.u16(r[0]).u16(r[1]).u16(r[2]);
        }
        return out.toByteArray();
    }

    private record FeatureEntry(String tag, String script, List<Integer> lookups) {
    }

    private static byte[] layoutTable(List<LookupData> lookupList) {
        Map<String, FeatureEntry> featureMap = new LinkedHashMap<>();
        for (int i = 0; i < lookupList.size(); i++) {
            LookupKey key = lookupList.get(i).key;
            featureMap.computeIfAbsent(key.script() + "/" + key.feature(),
                    k -> new FeatureEntry(key.feature(), key.script(), new ArrayList<>())).lookups().add(i);
        }
        List<FeatureEntry> features = new ArrayList<>(featureMap.values());
        features.sort(Comparator.comparing(FeatureEntry::tag).thenComparing(FeatureEntry::script));
        Map<String, List<Integer>> scriptFeatures = new TreeMap<>();
        for (int f = 0; f < features.size(); f++) {
            scriptFeatures.computeIfAbsent(features.get(f).script(), k -> new ArrayList<>()).add(f);
        }

        Bin scriptList = new Bin();
        scriptList.u16(scriptFeatures.size());
        int scriptOffset = 2 + scriptFeatures.size() * 6;
        List<byte[]> scriptTables = new ArrayList<>();
        for (Map.Entry<String, List<Integer>> e : scriptFeatures.entrySet()) {
            Bin script = new Bin();
            script.u16(4).u16(0).u16(0).u16(0xFFFF).u16(e.getValue().size());
            for (int f : e.getValue()) {
                script.u16(f);
            }
            scriptList.tag(e.getKey()).u16(scriptOffset);
            byte[] bytes = script.toByteArray();
            scriptTables.add(bytes);
            scriptOffset += bytes.length;
        }
        scriptTables.forEach(scriptList::bytes);

        Bin featureList = new Bin();
        featureList.u16(features.size());
        int featureOffset = 2 + features.size() * 6;
        for (FeatureEntry f : features) {
            featureList.tag(f.tag()).u16(featureOffset);
            featureOffset += 4 + f.lookups().size() * 2;
        }
        for (FeatureEntry f : features) {
            featureList.u16(0).u16(f.lookups().size());
            for (int l : f.lookups()) {
                featureList.u16(l);
            }
        }

        Bin lookupListBin = new Bin();
        lookupListBin.u16(lookupList.size());
        List<byte[]> lookupTables = new ArrayList<>();
        int lookupOffset = 2 + lookupList.size() * 2;
        for (LookupData data : lookupList) {
            byte[] sub = subtable(data);
            Bin lookup = new Bin();
            lookup.u16(data.key.type()).u16(data.key.flag()).u16(1).u16(8).bytes(sub);
            byte[] bytes = lookup.toByteArray();
            lookupListBin.u16(lookupOffset);
            lookupTables.add(bytes);
            lookupOffset += bytes.length;
        }
        lookupTables.forEach(lookupListBin::bytes);

        byte[] scripts = scriptList.toByteArray();
        byte[] feats = featureList.toByteArray();
        byte[] lks = lookupListBin.toByteArray();
        Bin out = new Bin();
        out.u16(1).u16(0).u16(10).u16(10 + scripts.length).u16(10 + scripts.length + feats.length);
        out.bytes(scripts).bytes(feats).bytes(lks);
        return out.toByteArray();
    }

    private static byte[] coverage(Set<Integer> glyphIds) {
        Bin cov = new Bin();
        cov.u16(1).u16(glyphIds.size());
        for (int g : new TreeSet<>(glyphIds)) {
            cov.u16(g);
        }
        return cov.toByteArray();
    }

    private static byte[] subtable(LookupData data) {
        return switch (data.key.gsub() ? data.key.type() : 100 + data.key.type()) {
            case 1 -> singleSubst(data.single);
            case 4 -> ligatureSubst(data.ligatures);
            case 102 -> pairPos(data.pairs);
            case 104 -> markBase(data.markAnchors, data.baseAnchors);
            default -> throw new IllegalStateException("Nicht unterstützter Lookup-Typ " + data.key.type());
        };
    }

    private static byte[] singleSubst(Map<Integer, Integer> mapping) {
        Bin out = new Bin();
        out.u16(2).u16(6 + mapping.size() * 2).u16(mapping.size());
        for (int to : mapping.values()) {
            out.u16(to);
        }
        out.bytes(coverage(mapping.keySet()));
        return out.toByteArray();
    }

    private static byte[] ligatureSubst(Map<Integer, List<int[]>> ligatures) {
        List<byte[]> sets = new ArrayList<>();
        for (List<int[]> list : ligatures.values()) {
            List<int[]> sorted = new ArrayList<>(list);
            sorted.sort(Comparator.comparingInt((int[] l) -> -l.length));
            Bin set = new Bin();
            set.u16(sorted.size());
            int offset = 2 + sorted.size() * 2;
            for (int[] lig : sorted) {
                set.u16(offset);
                offset += 4 + (lig.length - 2) * 2;
            }
            for (int[] lig : sorted) {
                set.u16(lig[0]).u16(lig.length - 1);
                for (int i = 2; i < lig.length; i++) {
                    set.u16(lig[i]);
                }
            }
            sets.add(set.toByteArray());
        }
        Bin out = new Bin();
        int headerSize = 6 + sets.size() * 2;
        int setsSize = sets.stream().mapToInt(b -> b.length).sum();
        out.u16(1).u16(headerSize + setsSize).u16(sets.size());
        int offset = headerSize;
        for (byte[] set : sets) {
            out.u16(offset);
            offset += set.length;
        }
        sets.forEach(out::bytes);
        out.bytes(coverage(ligatures.keySet()));
        return out.toByteArray();
    }

    private static byte[] pairPos(Map<Integer, Map<Integer, Integer>> pairs) {
        List<byte[]> sets = new ArrayList<>();
        for (Map<Integer, Integer> second : pairs.values()) {
            Bin set = new Bin();
            set.u16(second.size());
            for (Map.Entry<Integer, Integer> e : second.entrySet()) {
                set.u16(e.getKey()).u16(e.getValue());
            }
            sets.add(set.toByteArray());
        }
        int headerSize = 10 + sets.size() * 2;
        int setsSize = sets.stream().mapToInt(b -> b.length).sum();
        Bin out = new Bin();
        out.u16(1).u16(headerSize + setsSize).u16(0x0004).u16(0).u16(sets.size());
        int offset = headerSize;
        for (byte[] set : sets) {
            out.u16(offset);
            offset += set.length;
        }
        sets.forEach(out::bytes);
        out.bytes(coverage(pairs.keySet()));
        return out.toByteArray();
    }

    private static byte[] markBase(Map<Integer, OpenTypeFontFile.Anchor> marks,
                                   Map<Integer, OpenTypeFontFile.Anchor> bases) {
        Bin markArray = new Bin();
        markArray.u16(marks.size());
        int anchorOffset = 2 + marks.size() * 4;
        for (int i = 0; i < marks.size(); i++) {
            markArray.u16(0).u16(anchorOffset + i * 6);
        }
        for (OpenTypeFontFile.Anchor a : marks.values()) {
            markArray.u16(1).u16(a.x()).u16(a.y());
        }
        Bin baseArray = new Bin();
        baseArray.u16(bases.size());
        int baseAnchorOffset = 2 + bases.size() * 2;
        for (int i = 0; i < bases.size(); i++) {
            baseArray.u16(baseAnchorOffset + i * 6);
        }
        for (OpenTypeFontFile.Anchor a : bases.values()) {
            baseArray.u16(1).u16(a.x()).u16(a.y());
        }
        byte[] markCov = coverage(marks.keySet());
        byte[] baseCov = coverage(bases.keySet());
        byte[] ma = markArray.toByteArray();
        byte[] ba = baseArray.toByteArray();
        Bin out = new Bin();
        int pos = 12;
        out.u16(1).u16(pos).u16(pos + markCov.length).u16(1).u16(pos + markCov.length + baseCov.length)
                .u16(pos + markCov.length + baseCov.length + ma.length);
        out.bytes(markCov).bytes(baseCov).bytes(ma).bytes(ba);
        return out.toByteArray();
    }

    /**
     * Fügt Tabellen zu einer {@code sfnt}-Datei zusammen (Tags sortiert, 4-Byte-Ausrichtung, Prüfsummen,
     * {@code head.checkSumAdjustment}).
     *
     * @param tables Tabellen nach Tag
     * @return Schriftdatei
     */
    public static byte[] assemble(Map<String, byte[]> tables) {
        Map<String, byte[]> sorted = new TreeMap<>();
        tables.forEach((tag, bytes) -> {
            if (tag.length() != 4) {
                throw new IllegalArgumentException("Ungültiges Tabellen-Tag: " + tag);
            }
            sorted.put(tag, bytes.clone());
        });
        if (sorted.containsKey("head") && sorted.get("head").length >= 12) {
            byte[] head = sorted.get("head");
            head[8] = 0;
            head[9] = 0;
            head[10] = 0;
            head[11] = 0;
        }
        int numTables = sorted.size();
        int pow = Integer.highestOneBit(Math.max(1, numTables));
        Bin out = new Bin();
        int version = sorted.containsKey("CFF ") ? 0x4F54544F : 0x00010000; // "OTTO" bei CFF-Umrissen
        out.u32(version).u16(numTables).u16(pow * 16).u16(Integer.numberOfTrailingZeros(pow))
                .u16(numTables * 16 - pow * 16);
        int offset = 12 + numTables * 16;
        Map<String, Integer> offsets = new HashMap<>();
        for (Map.Entry<String, byte[]> e : sorted.entrySet()) {
            byte[] bytes = e.getValue();
            out.tag(e.getKey()).u32((int) checksum(bytes)).u32(offset).u32(bytes.length);
            offsets.put(e.getKey(), offset);
            offset += (bytes.length + 3) & ~3;
        }
        for (byte[] bytes : sorted.values()) {
            out.bytes(bytes);
            out.align(4);
        }
        byte[] font = out.toByteArray();
        Integer headOffset = offsets.get("head");
        if (headOffset != null) {
            long adjust = (0xB1B0AFBAL - checksum(font)) & 0xFFFFFFFFL;
            font[headOffset + 8] = (byte) (adjust >>> 24);
            font[headOffset + 9] = (byte) (adjust >>> 16);
            font[headOffset + 10] = (byte) (adjust >>> 8);
            font[headOffset + 11] = (byte) adjust;
        }
        return font;
    }

    /**
     * Berechnet die OpenType-Tabellenprüfsumme (Summe der Big-Endian-{@code uint32}, auf 4 Byte aufgefüllt).
     *
     * @param bytes Daten
     * @return Prüfsumme (32 Bit, vorzeichenlos)
     */
    public static long checksum(byte[] bytes) {
        long sum = 0;
        for (int i = 0; i < bytes.length; i += 4) {
            long word = 0;
            for (int j = 0; j < 4; j++) {
                word = (word << 8) | (i + j < bytes.length ? bytes[i + j] & 0xFF : 0);
            }
            sum = (sum + word) & 0xFFFFFFFFL;
        }
        return sum;
    }

    /** Minimaler Big-Endian-Bytepuffer. */
    private static final class Bin {
        private final ByteArrayOutputStream out = new ByteArrayOutputStream();

        Bin u8(int v) {
            out.write(v & 0xFF);
            return this;
        }

        Bin u16(int v) {
            out.write((v >>> 8) & 0xFF);
            out.write(v & 0xFF);
            return this;
        }

        Bin u32(int v) {
            u16(v >>> 16);
            return u16(v);
        }

        Bin tag(String tag) {
            out.writeBytes(tag.getBytes(StandardCharsets.ISO_8859_1));
            return this;
        }

        Bin bytes(byte[] b) {
            out.writeBytes(b);
            return this;
        }

        void align(int alignment) {
            while (out.size() % alignment != 0) {
                out.write(0);
            }
        }

        int size() {
            return out.size();
        }

        byte[] toByteArray() {
            return out.toByteArray();
        }
    }
}

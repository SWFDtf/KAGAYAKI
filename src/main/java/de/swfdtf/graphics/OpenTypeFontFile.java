package de.swfdtf.graphics;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Reiner Java-Parser für TrueType-/OpenType-Schriften ({@code sfnt}) als Grundlage der Shaping-Referenz
 * ({@code #2622}), der MSDF-Pipeline ({@code #2625}) und des Font-Subsettings ({@code #2626}).
 *
 * <p>Unterstützt: Tabellenverzeichnis, {@code head}/{@code hhea}/{@code maxp}/{@code hmtx}, {@code cmap}
 * (Formate 4 und 12), {@code loca}/{@code glyf} (einfache und zusammengesetzte Glyphen), {@code GDEF}-Glyphklassen,
 * {@code GSUB}-Lookups 1 (Single) und 4 (Ligatur), {@code GPOS}-Lookups 2 (Paar-Anpassung, Formate 1 und 2),
 * 4 (Mark-to-Base) und 6 (Mark-to-Mark) inklusive Extension-Lookups sowie die Legacy-{@code kern}-Tabelle
 * (Format 0). Kontextuelle Lookups (5/6/8) werden als {@link UnsupportedLookup} erkannt, aber nicht angewendet.</p>
 */
public final class OpenTypeFontFile {

    /** GDEF-Glyphklasse „Basis“. */
    public static final int GLYPH_CLASS_BASE = 1;
    /** GDEF-Glyphklasse „Ligatur“. */
    public static final int GLYPH_CLASS_LIGATURE = 2;
    /** GDEF-Glyphklasse „Mark“. */
    public static final int GLYPH_CLASS_MARK = 3;
    /** Lookup-Flag {@code IgnoreMarks}. */
    public static final int LOOKUP_FLAG_IGNORE_MARKS = 0x0008;

    /**
     * Einzelne Kontur in Font-Einheiten (TrueType-Quadratik: Off-Curve-Punkte sind Bézier-Kontrollpunkte).
     *
     * @param x       x-Koordinaten
     * @param y       y-Koordinaten
     * @param onCurve {@code true}, wenn der Punkt auf der Kurve liegt
     */
    public record Contour(int[] x, int[] y, boolean[] onCurve) {
        /**
         * Validiert und kopiert die Punktfelder.
         *
         * @param x       x-Koordinaten
         * @param y       y-Koordinaten
         * @param onCurve On-Curve-Flags
         */
        public Contour {
            Objects.requireNonNull(x, "x");
            Objects.requireNonNull(y, "y");
            Objects.requireNonNull(onCurve, "onCurve");
            if (x.length != y.length || x.length != onCurve.length || x.length == 0) {
                throw new IllegalArgumentException("Kontur benötigt gleich lange, nicht leere Punktfelder");
            }
            x = x.clone();
            y = y.clone();
            onCurve = onCurve.clone();
        }

        /**
         * Liefert die Punktanzahl.
         *
         * @return Anzahl Punkte
         */
        public int size() {
            return x.length;
        }

        /**
         * Liefert eine Kopie der x-Koordinaten.
         *
         * @return x-Koordinaten
         */
        @Override
        public int[] x() {
            return x.clone();
        }

        /**
         * Liefert eine Kopie der y-Koordinaten.
         *
         * @return y-Koordinaten
         */
        @Override
        public int[] y() {
            return y.clone();
        }

        /**
         * Liefert eine Kopie der On-Curve-Flags.
         *
         * @return On-Curve-Flags
         */
        @Override
        public boolean[] onCurve() {
            return onCurve.clone();
        }

        @Override
        public boolean equals(Object other) {
            return other instanceof Contour c && Arrays.equals(x, c.x) && Arrays.equals(y, c.y)
                    && Arrays.equals(onCurve, c.onCurve);
        }

        @Override
        public int hashCode() {
            return Objects.hash(Arrays.hashCode(x), Arrays.hashCode(y), Arrays.hashCode(onCurve));
        }

        @Override
        public String toString() {
            return "Contour[" + x.length + " Punkte]";
        }
    }

    /**
     * Glyphenumriss (bereits aufgelöste Komponenten bei zusammengesetzten Glyphen).
     *
     * @param contours Konturen
     * @param xMin     minimale x-Koordinate
     * @param yMin     minimale y-Koordinate
     * @param xMax     maximale x-Koordinate
     * @param yMax     maximale y-Koordinate
     */
    public record GlyphOutline(List<Contour> contours, int xMin, int yMin, int xMax, int yMax) {
        /**
         * Kopiert die Konturliste.
         *
         * @param contours Konturen
         * @param xMin     minimale x-Koordinate
         * @param yMin     minimale y-Koordinate
         * @param xMax     maximale x-Koordinate
         * @param yMax     maximale y-Koordinate
         */
        public GlyphOutline {
            contours = List.copyOf(contours);
        }

        /**
         * Liefert einen leeren Umriss (z. B. Leerzeichen).
         *
         * @return leerer Umriss
         */
        public static GlyphOutline empty() {
            return new GlyphOutline(List.of(), 0, 0, 0, 0);
        }

        /**
         * Gibt an, ob der Umriss keine Konturen hat.
         *
         * @return {@code true} bei leerem Umriss
         */
        public boolean isEmpty() {
            return contours.isEmpty();
        }
    }

    /**
     * OpenType-Anker (Format 1, Font-Einheiten).
     *
     * @param x x-Koordinate
     * @param y y-Koordinate
     */
    public record Anchor(int x, int y) {
    }

    /** Geparster GSUB-/GPOS-Lookup. */
    public sealed interface Lookup permits SingleSubstLookup, LigatureSubstLookup, PairPosLookup,
            MarkAttachmentLookup, UnsupportedLookup {
        /**
         * Liefert den OpenType-Lookup-Typ (nach Auflösung von Extension-Lookups).
         *
         * @return Lookup-Typ
         */
        int type();

        /**
         * Liefert die Lookup-Flags.
         *
         * @return Lookup-Flags
         */
        int flag();
    }

    /**
     * GSUB-Lookup-Typ 1 (Single Substitution).
     *
     * @param flag    Lookup-Flags
     * @param mapping Glyph → Ersatzglyph
     */
    public record SingleSubstLookup(int flag, Map<Integer, Integer> mapping) implements Lookup {
        /**
         * Kopiert die Abbildung.
         *
         * @param flag    Lookup-Flags
         * @param mapping Glyph → Ersatzglyph
         */
        public SingleSubstLookup {
            mapping = Map.copyOf(mapping);
        }

        @Override
        public int type() {
            return 1;
        }
    }

    /**
     * Ligaturregel.
     *
     * @param ligatureGlyph Ergebnisglyph
     * @param components    vollständige Komponentenfolge inklusive erster Komponente
     */
    public record Ligature(int ligatureGlyph, List<Integer> components) {
        /**
         * Kopiert die Komponentenliste.
         *
         * @param ligatureGlyph Ergebnisglyph
         * @param components    Komponenten
         */
        public Ligature {
            components = List.copyOf(components);
        }
    }

    /**
     * GSUB-Lookup-Typ 4 (Ligature Substitution).
     *
     * @param flag    Lookup-Flags
     * @param byFirst Ligaturen je erster Komponente in Prioritätsreihenfolge
     */
    public record LigatureSubstLookup(int flag, Map<Integer, List<Ligature>> byFirst) implements Lookup {
        /**
         * Kopiert die Ligaturtabelle.
         *
         * @param flag    Lookup-Flags
         * @param byFirst Ligaturen je erster Komponente
         */
        public LigatureSubstLookup {
            Map<Integer, List<Ligature>> copy = new HashMap<>();
            byFirst.forEach((k, v) -> copy.put(k, List.copyOf(v)));
            byFirst = Collections.unmodifiableMap(copy);
        }

        @Override
        public int type() {
            return 4;
        }
    }

    /**
     * Klassenbasierte Paar-Anpassung (GPOS 2, Format 2).
     *
     * @param coverage   abgedeckte erste Glyphen
     * @param classDef1  Klassen der ersten Glyphe
     * @param classDef2  Klassen der zweiten Glyphe
     * @param xAdvance   XAdvance-Werte {@code [class1][class2]}
     */
    public record ClassPairSet(Set<Integer> coverage, Map<Integer, Integer> classDef1,
                               Map<Integer, Integer> classDef2, int[][] xAdvance) {
        /**
         * Kopiert die Klassentabellen.
         *
         * @param coverage  abgedeckte erste Glyphen
         * @param classDef1 Klassen der ersten Glyphe
         * @param classDef2 Klassen der zweiten Glyphe
         * @param xAdvance  XAdvance-Werte
         */
        public ClassPairSet {
            coverage = Set.copyOf(coverage);
            classDef1 = Map.copyOf(classDef1);
            classDef2 = Map.copyOf(classDef2);
        }
    }

    /**
     * GPOS-Lookup-Typ 2 (Pair Adjustment); ausgewertet wird {@code XAdvance} des ersten Glyphs.
     *
     * @param flag       Lookup-Flags
     * @param pairs      Paarwerte (Schlüssel {@code (left << 32) | right})
     * @param classPairs klassenbasierte Teiltabellen
     */
    public record PairPosLookup(int flag, Map<Long, Integer> pairs, List<ClassPairSet> classPairs) implements Lookup {
        /**
         * Kopiert die Tabellen.
         *
         * @param flag       Lookup-Flags
         * @param pairs      Paarwerte
         * @param classPairs klassenbasierte Teiltabellen
         */
        public PairPosLookup {
            pairs = Map.copyOf(pairs);
            classPairs = List.copyOf(classPairs);
        }

        @Override
        public int type() {
            return 2;
        }

        /**
         * Liefert die XAdvance-Anpassung für ein Paar oder {@code null}, wenn das Paar nicht abgedeckt ist.
         *
         * @param left  erste Glyphe
         * @param right zweite Glyphe
         * @return Anpassung in Font-Einheiten oder {@code null}
         */
        public Integer adjustment(int left, int right) {
            Integer direct = pairs.get(pairKey(left, right));
            if (direct != null) {
                return direct;
            }
            for (ClassPairSet set : classPairs) {
                if (set.coverage().contains(left)) {
                    int c1 = set.classDef1().getOrDefault(left, 0);
                    int c2 = set.classDef2().getOrDefault(right, 0);
                    if (c1 < set.xAdvance().length && c2 < set.xAdvance()[c1].length) {
                        return set.xAdvance()[c1][c2];
                    }
                }
            }
            return null;
        }
    }

    /**
     * Mark-Eintrag eines Mark-Attachment-Lookups.
     *
     * @param markClass Mark-Klasse
     * @param anchor    Mark-Anker
     */
    public record MarkRecord(int markClass, Anchor anchor) {
    }

    /**
     * GPOS-Lookup-Typ 4 (Mark-to-Base) bzw. 6 (Mark-to-Mark).
     *
     * @param type  4 oder 6
     * @param flag  Lookup-Flags
     * @param marks Mark-Glyphen mit Klasse und Anker
     * @param bases Basis- bzw. Ziel-Mark-Glyphen mit Ankern je Mark-Klasse
     */
    public record MarkAttachmentLookup(int type, int flag, Map<Integer, MarkRecord> marks,
                                       Map<Integer, List<Anchor>> bases) implements Lookup {
        /**
         * Kopiert die Tabellen.
         *
         * @param type  4 oder 6
         * @param flag  Lookup-Flags
         * @param marks Mark-Einträge
         * @param bases Basis-Einträge
         */
        public MarkAttachmentLookup {
            marks = Map.copyOf(marks);
            Map<Integer, List<Anchor>> copy = new HashMap<>();
            bases.forEach((k, v) -> copy.put(k, Collections.unmodifiableList(new ArrayList<>(v))));
            bases = Collections.unmodifiableMap(copy);
        }
    }

    /**
     * Erkannter, aber von der Referenz nicht angewendeter Lookup (z. B. kontextuelle Lookups).
     *
     * @param type Lookup-Typ
     * @param flag Lookup-Flags
     */
    public record UnsupportedLookup(int type, int flag) implements Lookup {
    }

    private record Feature(String tag, int[] lookups) {
    }

    private record LayoutTable(Map<String, int[]> scriptFeatures, List<Feature> features, List<Lookup> lookups) {
        static LayoutTable empty() {
            return new LayoutTable(Map.of(), List.of(), List.of());
        }
    }

    private final byte[] data;
    private final Map<String, int[]> tableDirectory;
    private final int unitsPerEm;
    private final int indexToLocFormat;
    private final int numGlyphs;
    private final int ascender;
    private final int descender;
    private final int[] advanceWidths;
    private final int[] leftSideBearings;
    private final SortedMap<Integer, Integer> cmap;
    private final Map<Integer, Integer> glyphClasses;
    private final LayoutTable gsub;
    private final LayoutTable gpos;
    private final Map<Long, Integer> legacyKerning;
    private int[] verticalAdvances;
    private int[] topSideBearings;
    private Map<Integer, Integer> vertOrigins = Map.of();
    private int defaultVertOriginY;
    private boolean hasVorg;

    private OpenTypeFontFile(byte[] data) {
        this.data = data;
        this.tableDirectory = parseDirectory();
        ByteBuffer head = table("head");
        this.unitsPerEm = head.getShort(18) & 0xFFFF;
        this.indexToLocFormat = head.getShort(50);
        this.numGlyphs = table("maxp").getShort(4) & 0xFFFF;
        ByteBuffer hhea = table("hhea");
        this.ascender = hhea.getShort(4);
        this.descender = hhea.getShort(6);
        int numberOfHMetrics = hhea.getShort(34) & 0xFFFF;
        this.advanceWidths = new int[numGlyphs];
        this.leftSideBearings = new int[numGlyphs];
        parseHmtx(numberOfHMetrics);
        parseVertical();
        this.cmap = Collections.unmodifiableSortedMap(parseCmap());
        this.glyphClasses = parseGdef();
        this.gsub = hasTable("GSUB") ? parseLayout(table("GSUB"), true) : LayoutTable.empty();
        this.gpos = hasTable("GPOS") ? parseLayout(table("GPOS"), false) : LayoutTable.empty();
        this.legacyKerning = parseKern();
    }

    /**
     * Parst eine TrueType-/OpenType-Schrift.
     *
     * @param fontBytes Schriftdatei
     * @return geparste Schrift
     * @throws IllegalArgumentException bei ungültigen oder nicht unterstützten Daten (z. B. CFF ohne {@code glyf})
     */
    public static OpenTypeFontFile parse(byte[] fontBytes) {
        Objects.requireNonNull(fontBytes, "fontBytes");
        try {
            return new OpenTypeFontFile(fontBytes.clone());
        } catch (IndexOutOfBoundsException | java.nio.BufferUnderflowException e) {
            throw new IllegalArgumentException("Beschädigte OpenType-Daten: " + e.getMessage(), e);
        }
    }

    private Map<String, int[]> parseDirectory() {
        ByteBuffer buf = ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN);
        int version = buf.getInt(0);
        // {@code OTTO}: CFF-Umrisse; Zeichentabelle und Satztabellen lesen sich wie bei TrueType ({@code #2780}).
        if (version != 0x00010000 && version != 0x74727565 && version != 0x4F54544F) {
            throw new IllegalArgumentException("Keine TrueType-Schrift (sfntVersion 0x"
                    + Integer.toHexString(version) + ")");
        }
        int numTables = buf.getShort(4) & 0xFFFF;
        Map<String, int[]> dir = new LinkedHashMap<>();
        for (int i = 0; i < numTables; i++) {
            int rec = 12 + i * 16;
            String tag = new String(data, rec, 4, StandardCharsets.ISO_8859_1);
            int offset = buf.getInt(rec + 8);
            int length = buf.getInt(rec + 12);
            if (offset < 0 || length < 0 || (long) offset + length > data.length) {
                throw new IllegalArgumentException("Tabelle " + tag + " liegt außerhalb der Datei");
            }
            dir.put(tag, new int[] {offset, length});
        }
        for (String required : List.of("head", "hhea", "maxp", "hmtx", "cmap")) {
            if (!dir.containsKey(required)) {
                throw new IllegalArgumentException("Pflichttabelle fehlt: " + required);
            }
        }
        return Collections.unmodifiableMap(dir);
    }

    private ByteBuffer table(String tag) {
        int[] rec = tableDirectory.get(tag);
        if (rec == null) {
            throw new IllegalArgumentException("Tabelle fehlt: " + tag);
        }
        return ByteBuffer.wrap(data, rec[0], rec[1]).slice().order(ByteOrder.BIG_ENDIAN);
    }

    private void parseHmtx(int numberOfHMetrics) {
        ByteBuffer hmtx = table("hmtx");
        int lastAdvance = 0;
        for (int g = 0; g < numGlyphs; g++) {
            if (g < numberOfHMetrics) {
                lastAdvance = hmtx.getShort(g * 4) & 0xFFFF;
                leftSideBearings[g] = hmtx.getShort(g * 4 + 2);
            } else {
                int pos = numberOfHMetrics * 4 + (g - numberOfHMetrics) * 2;
                leftSideBearings[g] = pos + 2 <= hmtx.limit() ? hmtx.getShort(pos) : 0;
            }
            advanceWidths[g] = lastAdvance;
        }
    }

    /** Liest {@code vhea}/{@code vmtx} (vertikale Vorschübe) und {@code VORG} (Ursprünge), falls vorhanden. */
    private void parseVertical() {
        if (!hasTable("vhea") || !hasTable("vmtx")) {
            return;
        }
        int numberOfVMetrics = table("vhea").getShort(34) & 0xFFFF;
        ByteBuffer vmtx = table("vmtx");
        verticalAdvances = new int[numGlyphs];
        topSideBearings = new int[numGlyphs];
        int lastAdvance = 0;
        for (int g = 0; g < numGlyphs; g++) {
            if (g < numberOfVMetrics) {
                lastAdvance = vmtx.getShort(g * 4) & 0xFFFF;
                topSideBearings[g] = vmtx.getShort(g * 4 + 2);
            } else {
                int pos = numberOfVMetrics * 4 + (g - numberOfVMetrics) * 2;
                topSideBearings[g] = pos + 2 <= vmtx.limit() ? vmtx.getShort(pos) : 0;
            }
            verticalAdvances[g] = lastAdvance;
        }
        if (hasTable("VORG")) {
            ByteBuffer vorg = table("VORG");
            defaultVertOriginY = vorg.getShort(4);
            int count = vorg.getShort(6) & 0xFFFF;
            Map<Integer, Integer> origins = new HashMap<>();
            for (int i = 0; i < count; i++) {
                origins.put(vorg.getShort(8 + i * 4) & 0xFFFF, (int) vorg.getShort(10 + i * 4));
            }
            vertOrigins = Collections.unmodifiableMap(origins);
            hasVorg = true;
        }
    }

    private SortedMap<Integer, Integer> parseCmap() {
        ByteBuffer cmapTable = table("cmap");
        int count = cmapTable.getShort(2) & 0xFFFF;
        int best = -1;
        int bestScore = -1;
        for (int i = 0; i < count; i++) {
            int platform = cmapTable.getShort(4 + i * 8) & 0xFFFF;
            int encoding = cmapTable.getShort(6 + i * 8) & 0xFFFF;
            int offset = cmapTable.getInt(8 + i * 8);
            int format = cmapTable.getShort(offset) & 0xFFFF;
            int score = -1;
            if (format == 12 && (platform == 3 && encoding == 10 || platform == 0)) {
                score = 3;
            } else if (format == 4 && (platform == 3 && encoding == 1 || platform == 0)) {
                score = 2;
            }
            if (score > bestScore) {
                bestScore = score;
                best = offset;
            }
        }
        SortedMap<Integer, Integer> result = new TreeMap<>();
        if (best < 0) {
            return result;
        }
        int format = cmapTable.getShort(best) & 0xFFFF;
        if (format == 12) {
            long groups = cmapTable.getInt(best + 12) & 0xFFFFFFFFL;
            for (int i = 0; i < groups; i++) {
                int rec = best + 16 + i * 12;
                int start = cmapTable.getInt(rec);
                int end = cmapTable.getInt(rec + 4);
                int glyph = cmapTable.getInt(rec + 8);
                for (int cp = start; cp <= end; cp++) {
                    int gid = glyph + (cp - start);
                    if (gid > 0 && gid < numGlyphs) {
                        result.put(cp, gid);
                    }
                }
            }
        } else {
            int segX2 = cmapTable.getShort(best + 6) & 0xFFFF;
            int segCount = segX2 / 2;
            int endBase = best + 14;
            int startBase = endBase + segX2 + 2;
            int deltaBase = startBase + segX2;
            int rangeBase = deltaBase + segX2;
            for (int s = 0; s < segCount; s++) {
                int end = cmapTable.getShort(endBase + s * 2) & 0xFFFF;
                int start = cmapTable.getShort(startBase + s * 2) & 0xFFFF;
                int delta = cmapTable.getShort(deltaBase + s * 2);
                int rangeOffset = cmapTable.getShort(rangeBase + s * 2) & 0xFFFF;
                for (int cp = start; cp <= end && cp != 0xFFFF; cp++) {
                    int gid;
                    if (rangeOffset == 0) {
                        gid = (cp + delta) & 0xFFFF;
                    } else {
                        int addr = rangeBase + s * 2 + rangeOffset + (cp - start) * 2;
                        gid = cmapTable.getShort(addr) & 0xFFFF;
                        if (gid != 0) {
                            gid = (gid + delta) & 0xFFFF;
                        }
                    }
                    if (gid > 0 && gid < numGlyphs) {
                        result.put(cp, gid);
                    }
                }
            }
        }
        return result;
    }

    private Map<Integer, Integer> parseGdef() {
        if (!hasTable("GDEF")) {
            return Map.of();
        }
        ByteBuffer gdef = table("GDEF");
        int classDefOffset = gdef.getShort(4) & 0xFFFF;
        if (classDefOffset == 0) {
            return Map.of();
        }
        return Collections.unmodifiableMap(parseClassDef(gdef, classDefOffset));
    }

    private static Map<Integer, Integer> parseClassDef(ByteBuffer buf, int offset) {
        Map<Integer, Integer> classes = new HashMap<>();
        int format = buf.getShort(offset) & 0xFFFF;
        if (format == 1) {
            int start = buf.getShort(offset + 2) & 0xFFFF;
            int count = buf.getShort(offset + 4) & 0xFFFF;
            for (int i = 0; i < count; i++) {
                int cls = buf.getShort(offset + 6 + i * 2) & 0xFFFF;
                if (cls != 0) {
                    classes.put(start + i, cls);
                }
            }
        } else if (format == 2) {
            int count = buf.getShort(offset + 2) & 0xFFFF;
            for (int i = 0; i < count; i++) {
                int rec = offset + 4 + i * 6;
                int start = buf.getShort(rec) & 0xFFFF;
                int end = buf.getShort(rec + 2) & 0xFFFF;
                int cls = buf.getShort(rec + 4) & 0xFFFF;
                for (int g = start; g <= end; g++) {
                    classes.put(g, cls);
                }
            }
        }
        return classes;
    }

    private static List<Integer> parseCoverage(ByteBuffer buf, int offset) {
        List<Integer> glyphs = new ArrayList<>();
        int format = buf.getShort(offset) & 0xFFFF;
        int count = buf.getShort(offset + 2) & 0xFFFF;
        if (format == 1) {
            for (int i = 0; i < count; i++) {
                glyphs.add(buf.getShort(offset + 4 + i * 2) & 0xFFFF);
            }
        } else if (format == 2) {
            for (int i = 0; i < count; i++) {
                int rec = offset + 4 + i * 6;
                int start = buf.getShort(rec) & 0xFFFF;
                int end = buf.getShort(rec + 2) & 0xFFFF;
                for (int g = start; g <= end; g++) {
                    glyphs.add(g);
                }
            }
        }
        return glyphs;
    }

    private LayoutTable parseLayout(ByteBuffer table, boolean isGsub) {
        int scriptListOffset = table.getShort(4) & 0xFFFF;
        int featureListOffset = table.getShort(6) & 0xFFFF;
        int lookupListOffset = table.getShort(8) & 0xFFFF;

        Map<String, int[]> scripts = new LinkedHashMap<>();
        int scriptCount = table.getShort(scriptListOffset) & 0xFFFF;
        for (int i = 0; i < scriptCount; i++) {
            int rec = scriptListOffset + 2 + i * 6;
            String tag = tag(table, rec);
            int scriptOffset = scriptListOffset + (table.getShort(rec + 4) & 0xFFFF);
            int defaultLangSys = table.getShort(scriptOffset) & 0xFFFF;
            scripts.put(tag, defaultLangSys == 0 ? new int[0] : langSysFeatures(table, scriptOffset + defaultLangSys));
            // Sprachsysteme unter "skript/SPRACHE", etwa "hani/ZHT " ({@code #2780}).
            int languages = table.getShort(scriptOffset + 2) & 0xFFFF;
            for (int l = 0; l < languages; l++) {
                int record = scriptOffset + 4 + l * 6;
                scripts.put(tag + "/" + tag(table, record),
                        langSysFeatures(table, scriptOffset + (table.getShort(record + 4) & 0xFFFF)));
            }
        }

        List<Feature> features = new ArrayList<>();
        int featureCount = table.getShort(featureListOffset) & 0xFFFF;
        for (int i = 0; i < featureCount; i++) {
            int rec = featureListOffset + 2 + i * 6;
            String tag = tag(table, rec);
            int featureOffset = featureListOffset + (table.getShort(rec + 4) & 0xFFFF);
            int lookupCount = table.getShort(featureOffset + 2) & 0xFFFF;
            int[] lookups = new int[lookupCount];
            for (int l = 0; l < lookupCount; l++) {
                lookups[l] = table.getShort(featureOffset + 4 + l * 2) & 0xFFFF;
            }
            features.add(new Feature(tag, lookups));
        }

        List<Lookup> lookups = new ArrayList<>();
        int lookupCount = table.getShort(lookupListOffset) & 0xFFFF;
        for (int i = 0; i < lookupCount; i++) {
            int lookupOffset = lookupListOffset + (table.getShort(lookupListOffset + 2 + i * 2) & 0xFFFF);
            lookups.add(parseLookup(table, lookupOffset, isGsub));
        }
        return new LayoutTable(Collections.unmodifiableMap(scripts), List.copyOf(features), List.copyOf(lookups));
    }

    private static int[] langSysFeatures(ByteBuffer table, int langSys) {
        int required = table.getShort(langSys + 2) & 0xFFFF;
        int featureCount = table.getShort(langSys + 4) & 0xFFFF;
        List<Integer> indices = new ArrayList<>();
        if (required != 0xFFFF) {
            indices.add(required);
        }
        for (int f = 0; f < featureCount; f++) {
            indices.add(table.getShort(langSys + 6 + f * 2) & 0xFFFF);
        }
        return indices.stream().mapToInt(Integer::intValue).toArray();
    }

    private Lookup parseLookup(ByteBuffer table, int lookupOffset, boolean isGsub) {
        int type = table.getShort(lookupOffset) & 0xFFFF;
        int flag = table.getShort(lookupOffset + 2) & 0xFFFF;
        int subCount = table.getShort(lookupOffset + 4) & 0xFFFF;
        int extensionType = isGsub ? 7 : 9;
        Map<Integer, Integer> single = new LinkedHashMap<>();
        Map<Integer, List<Ligature>> ligatures = new LinkedHashMap<>();
        Map<Long, Integer> pairs = new HashMap<>();
        List<ClassPairSet> classPairs = new ArrayList<>();
        Map<Integer, MarkRecord> marks = new HashMap<>();
        Map<Integer, List<Anchor>> bases = new HashMap<>();
        int effectiveType = type;
        for (int s = 0; s < subCount; s++) {
            int sub = lookupOffset + (table.getShort(lookupOffset + 6 + s * 2) & 0xFFFF);
            int subType = type;
            if (type == extensionType) {
                subType = table.getShort(sub + 2) & 0xFFFF;
                sub = sub + table.getInt(sub + 4);
            }
            effectiveType = subType;
            if (isGsub && subType == 1) {
                parseSingleSubst(table, sub, single);
            } else if (isGsub && subType == 4) {
                parseLigatureSubst(table, sub, ligatures);
            } else if (!isGsub && subType == 2) {
                parsePairPos(table, sub, pairs, classPairs);
            } else if (!isGsub && (subType == 4 || subType == 6)) {
                parseMarkAttachment(table, sub, marks, bases);
            }
        }
        if (isGsub && effectiveType == 1) {
            return new SingleSubstLookup(flag, single);
        }
        if (isGsub && effectiveType == 4) {
            return new LigatureSubstLookup(flag, ligatures);
        }
        if (!isGsub && effectiveType == 2) {
            return new PairPosLookup(flag, pairs, classPairs);
        }
        if (!isGsub && (effectiveType == 4 || effectiveType == 6)) {
            return new MarkAttachmentLookup(effectiveType, flag, marks, bases);
        }
        return new UnsupportedLookup(effectiveType, flag);
    }

    private static void parseSingleSubst(ByteBuffer t, int sub, Map<Integer, Integer> out) {
        int format = t.getShort(sub) & 0xFFFF;
        List<Integer> coverage = parseCoverage(t, sub + (t.getShort(sub + 2) & 0xFFFF));
        if (format == 1) {
            int delta = t.getShort(sub + 4);
            for (int g : coverage) {
                out.putIfAbsent(g, (g + delta) & 0xFFFF);
            }
        } else if (format == 2) {
            for (int i = 0; i < coverage.size(); i++) {
                out.putIfAbsent(coverage.get(i), t.getShort(sub + 6 + i * 2) & 0xFFFF);
            }
        }
    }

    private static void parseLigatureSubst(ByteBuffer t, int sub, Map<Integer, List<Ligature>> out) {
        List<Integer> coverage = parseCoverage(t, sub + (t.getShort(sub + 2) & 0xFFFF));
        int setCount = t.getShort(sub + 4) & 0xFFFF;
        for (int i = 0; i < setCount && i < coverage.size(); i++) {
            int set = sub + (t.getShort(sub + 6 + i * 2) & 0xFFFF);
            int ligCount = t.getShort(set) & 0xFFFF;
            List<Ligature> list = out.computeIfAbsent(coverage.get(i), k -> new ArrayList<>());
            for (int l = 0; l < ligCount; l++) {
                int lig = set + (t.getShort(set + 2 + l * 2) & 0xFFFF);
                int ligGlyph = t.getShort(lig) & 0xFFFF;
                int compCount = t.getShort(lig + 2) & 0xFFFF;
                List<Integer> comps = new ArrayList<>();
                comps.add(coverage.get(i));
                for (int c = 1; c < compCount; c++) {
                    comps.add(t.getShort(lig + 4 + (c - 1) * 2) & 0xFFFF);
                }
                list.add(new Ligature(ligGlyph, comps));
            }
        }
    }

    private static int valueRecordSize(int valueFormat) {
        return Integer.bitCount(valueFormat & 0xFF) * 2;
    }

    private static int readXAdvance(ByteBuffer t, int pos, int valueFormat) {
        if ((valueFormat & 0x0004) == 0) {
            return 0;
        }
        int skip = Integer.bitCount(valueFormat & 0x0003) * 2;
        return t.getShort(pos + skip);
    }

    private static void parsePairPos(ByteBuffer t, int sub, Map<Long, Integer> pairs, List<ClassPairSet> classPairs) {
        int format = t.getShort(sub) & 0xFFFF;
        List<Integer> coverage = parseCoverage(t, sub + (t.getShort(sub + 2) & 0xFFFF));
        int vf1 = t.getShort(sub + 4) & 0xFFFF;
        int vf2 = t.getShort(sub + 6) & 0xFFFF;
        int size1 = valueRecordSize(vf1);
        int size2 = valueRecordSize(vf2);
        if (format == 1) {
            int setCount = t.getShort(sub + 8) & 0xFFFF;
            for (int i = 0; i < setCount && i < coverage.size(); i++) {
                int set = sub + (t.getShort(sub + 10 + i * 2) & 0xFFFF);
                int count = t.getShort(set) & 0xFFFF;
                int recSize = 2 + size1 + size2;
                for (int r = 0; r < count; r++) {
                    int rec = set + 2 + r * recSize;
                    int second = t.getShort(rec) & 0xFFFF;
                    pairs.putIfAbsent(pairKey(coverage.get(i), second), readXAdvance(t, rec + 2, vf1));
                }
            }
        } else if (format == 2) {
            Map<Integer, Integer> cd1 = parseClassDef(t, sub + (t.getShort(sub + 8) & 0xFFFF));
            Map<Integer, Integer> cd2 = parseClassDef(t, sub + (t.getShort(sub + 10) & 0xFFFF));
            int class1Count = t.getShort(sub + 12) & 0xFFFF;
            int class2Count = t.getShort(sub + 14) & 0xFFFF;
            int[][] values = new int[class1Count][class2Count];
            int pos = sub + 16;
            for (int c1 = 0; c1 < class1Count; c1++) {
                for (int c2 = 0; c2 < class2Count; c2++) {
                    values[c1][c2] = readXAdvance(t, pos, vf1);
                    pos += size1 + size2;
                }
            }
            classPairs.add(new ClassPairSet(Set.copyOf(coverage), cd1, cd2, values));
        }
    }

    private static Anchor parseAnchor(ByteBuffer t, int offset) {
        return new Anchor(t.getShort(offset + 2), t.getShort(offset + 4));
    }

    private static void parseMarkAttachment(ByteBuffer t, int sub, Map<Integer, MarkRecord> marks,
                                            Map<Integer, List<Anchor>> bases) {
        List<Integer> markCoverage = parseCoverage(t, sub + (t.getShort(sub + 2) & 0xFFFF));
        List<Integer> baseCoverage = parseCoverage(t, sub + (t.getShort(sub + 4) & 0xFFFF));
        int classCount = t.getShort(sub + 6) & 0xFFFF;
        int markArray = sub + (t.getShort(sub + 8) & 0xFFFF);
        int baseArray = sub + (t.getShort(sub + 10) & 0xFFFF);
        int markCount = t.getShort(markArray) & 0xFFFF;
        for (int i = 0; i < markCount && i < markCoverage.size(); i++) {
            int rec = markArray + 2 + i * 4;
            int cls = t.getShort(rec) & 0xFFFF;
            Anchor anchor = parseAnchor(t, markArray + (t.getShort(rec + 2) & 0xFFFF));
            marks.putIfAbsent(markCoverage.get(i), new MarkRecord(cls, anchor));
        }
        int baseCount = t.getShort(baseArray) & 0xFFFF;
        for (int i = 0; i < baseCount && i < baseCoverage.size(); i++) {
            List<Anchor> anchors = new ArrayList<>();
            for (int c = 0; c < classCount; c++) {
                int off = t.getShort(baseArray + 2 + (i * classCount + c) * 2) & 0xFFFF;
                anchors.add(off == 0 ? null : parseAnchor(t, baseArray + off));
            }
            bases.putIfAbsent(baseCoverage.get(i), anchors);
        }
    }

    private Map<Long, Integer> parseKern() {
        if (!hasTable("kern")) {
            return Map.of();
        }
        ByteBuffer kern = table("kern");
        Map<Long, Integer> result = new HashMap<>();
        int version = kern.getShort(0) & 0xFFFF;
        if (version != 0) {
            return Map.of();
        }
        int nTables = kern.getShort(2) & 0xFFFF;
        int pos = 4;
        for (int i = 0; i < nTables; i++) {
            int length = kern.getShort(pos + 2) & 0xFFFF;
            int coverage = kern.getShort(pos + 4) & 0xFFFF;
            if ((coverage >> 8) == 0 && (coverage & 1) == 1) {
                int nPairs = kern.getShort(pos + 6) & 0xFFFF;
                for (int p = 0; p < nPairs; p++) {
                    int rec = pos + 14 + p * 6;
                    result.put(pairKey(kern.getShort(rec) & 0xFFFF, kern.getShort(rec + 2) & 0xFFFF),
                            (int) kern.getShort(rec + 4));
                }
            }
            pos += length;
        }
        return Collections.unmodifiableMap(result);
    }

    private static String tag(ByteBuffer buf, int pos) {
        byte[] b = new byte[4];
        for (int i = 0; i < 4; i++) {
            b[i] = buf.get(pos + i);
        }
        return new String(b, StandardCharsets.ISO_8859_1);
    }

    /**
     * Bildet den Schlüssel einer Glyph-Paar-Tabelle.
     *
     * @param left  erste Glyphe
     * @param right zweite Glyphe
     * @return Schlüssel {@code (left << 32) | right}
     */
    public static long pairKey(int left, int right) {
        return ((long) left << 32) | (right & 0xFFFFFFFFL);
    }

    /**
     * Gibt an, ob eine Tabelle vorhanden ist.
     *
     * @param tag Tabellen-Tag
     * @return {@code true}, wenn vorhanden
     */
    public boolean hasTable(String tag) {
        return tableDirectory.containsKey(tag);
    }

    /**
     * Liefert alle Tabellen-Tags in Dateireihenfolge.
     *
     * @return Tabellen-Tags
     */
    public List<String> tableTags() {
        return List.copyOf(tableDirectory.keySet());
    }

    /**
     * Liefert eine Kopie der Rohdaten einer Tabelle.
     *
     * @param tag Tabellen-Tag
     * @return Tabellenbytes
     * @throws IllegalArgumentException wenn die Tabelle fehlt
     */
    public byte[] tableBytes(String tag) {
        int[] rec = tableDirectory.get(tag);
        if (rec == null) {
            throw new IllegalArgumentException("Tabelle fehlt: " + tag);
        }
        return Arrays.copyOfRange(data, rec[0], rec[0] + rec[1]);
    }

    /**
     * Liefert die Einheiten pro Em.
     *
     * @return {@code unitsPerEm}
     */
    public int unitsPerEm() {
        return unitsPerEm;
    }

    /**
     * Liefert die Glyphenanzahl.
     *
     * @return Anzahl Glyphen
     */
    public int numGlyphs() {
        return numGlyphs;
    }

    /**
     * Gibt an, ob die Schrift vertikale Metriken ({@code vhea} und {@code vmtx}) enthält.
     *
     * @return {@code true}, wenn {@link #verticalAdvance(int)} aus {@code vmtx} gelesen wird
     */
    public boolean hasVerticalMetrics() {
        return verticalAdvances != null;
    }

    /**
     * Liefert den vertikalen Vorschub ({@code advanceHeight}) einer Glyphe; ohne {@code vmtx} gilt laut
     * OpenType-Spezifikation {@code ascender - descender}.
     *
     * @param glyphId Glyph-ID
     * @return Vorschub in Font-Einheiten
     */
    public int verticalAdvance(int glyphId) {
        if (verticalAdvances == null || glyphId < 0 || glyphId >= numGlyphs) {
            return ascender - descender;
        }
        return verticalAdvances[glyphId];
    }

    /**
     * Liefert die y-Koordinate des vertikalen Ursprungs einer Glyphe (Abstand der Oberkante der Glyphzelle von
     * der Grundlinie, y nach oben). Reihenfolge: {@code VORG}-Eintrag, {@code VORG}-Standardwert, sonst
     * {@code topSideBearing + yMax} bei vorhandenem {@code vmtx}, sonst der Ascender.
     *
     * @param glyphId Glyph-ID
     * @return vertikaler Ursprung in Font-Einheiten
     */
    public int verticalOriginY(int glyphId) {
        if (hasVorg) {
            return vertOrigins.getOrDefault(glyphId, defaultVertOriginY);
        }
        if (topSideBearings != null && glyphId >= 0 && glyphId < numGlyphs) {
            return topSideBearings[glyphId] + outline(glyphId).yMax();
        }
        return ascender;
    }

    /**
     * Liefert den typografischen Ascender ({@code hhea}).
     *
     * @return Ascender in Font-Einheiten
     */
    public int ascender() {
        return ascender;
    }

    /**
     * Liefert den typografischen Descender ({@code hhea}).
     *
     * @return Descender in Font-Einheiten (negativ)
     */
    public int descender() {
        return descender;
    }

    /**
     * Liefert die Glyphe für einen Codepoint oder 0 ({@code .notdef}).
     *
     * @param codepoint Unicode-Codepoint
     * @return Glyph-ID
     */
    public int glyphForCodepoint(int codepoint) {
        return cmap.getOrDefault(codepoint, 0);
    }

    /**
     * Liefert die vollständige Codepoint→Glyph-Abbildung.
     *
     * @return unveränderliche, sortierte Abbildung
     */
    public SortedMap<Integer, Integer> cmapEntries() {
        return cmap;
    }

    /**
     * Liefert die Vorschubbreite einer Glyphe.
     *
     * @param glyphId Glyph-ID
     * @return Vorschub in Font-Einheiten
     */
    public int advanceWidth(int glyphId) {
        return glyphId >= 0 && glyphId < numGlyphs ? advanceWidths[glyphId] : 0;
    }

    /**
     * Liefert die linke Seitenpeilung einer Glyphe.
     *
     * @param glyphId Glyph-ID
     * @return LSB in Font-Einheiten
     */
    public int leftSideBearing(int glyphId) {
        return glyphId >= 0 && glyphId < numGlyphs ? leftSideBearings[glyphId] : 0;
    }

    /**
     * Liefert die GDEF-Glyphklasse (0 = unklassifiziert).
     *
     * @param glyphId Glyph-ID
     * @return Glyphklasse
     */
    public int glyphClass(int glyphId) {
        return glyphClasses.getOrDefault(glyphId, 0);
    }

    /**
     * Gibt an, ob die Glyphe laut GDEF eine Mark ist.
     *
     * @param glyphId Glyph-ID
     * @return {@code true} für Marks
     */
    public boolean isMark(int glyphId) {
        return glyphClass(glyphId) == GLYPH_CLASS_MARK;
    }

    /**
     * Gibt an, ob die Schrift Glyphumrisse im {@code glyf}-Format enthält.
     *
     * @return {@code true} bei {@code glyf}/{@code loca}
     */
    public boolean hasGlyfOutlines() {
        return hasTable("glyf") && hasTable("loca");
    }

    private int[] glyphRange(int glyphId) {
        if (!hasGlyfOutlines() || glyphId < 0 || glyphId >= numGlyphs) {
            return new int[] {0, 0};
        }
        ByteBuffer loca = table("loca");
        int start;
        int end;
        if (indexToLocFormat == 0) {
            start = (loca.getShort(glyphId * 2) & 0xFFFF) * 2;
            end = (loca.getShort(glyphId * 2 + 2) & 0xFFFF) * 2;
        } else {
            start = loca.getInt(glyphId * 4);
            end = loca.getInt(glyphId * 4 + 4);
        }
        return new int[] {start, Math.max(start, end)};
    }

    /**
     * Liefert die rohen {@code glyf}-Daten einer Glyphe (leer bei Glyphen ohne Umriss).
     *
     * @param glyphId Glyph-ID
     * @return Glyphdaten
     */
    public byte[] rawGlyphData(int glyphId) {
        int[] range = glyphRange(glyphId);
        if (range[1] <= range[0]) {
            return new byte[0];
        }
        int base = tableDirectory.get("glyf")[0];
        return Arrays.copyOfRange(data, base + range[0], base + range[1]);
    }

    /**
     * Liefert die direkten Komponenten einer zusammengesetzten Glyphe (leer für einfache Glyphen).
     *
     * @param glyphId Glyph-ID
     * @return Komponenten-Glyph-IDs
     */
    public List<Integer> compositeComponents(int glyphId) {
        byte[] raw = rawGlyphData(glyphId);
        List<Integer> components = new ArrayList<>();
        if (raw.length < 10) {
            return components;
        }
        ByteBuffer g = ByteBuffer.wrap(raw).order(ByteOrder.BIG_ENDIAN);
        if (g.getShort(0) >= 0) {
            return components;
        }
        int pos = 10;
        int flags;
        do {
            flags = g.getShort(pos) & 0xFFFF;
            components.add(g.getShort(pos + 2) & 0xFFFF);
            pos += 4 + compositeArgsSize(flags);
        } while ((flags & 0x20) != 0);
        return components;
    }

    private static int compositeArgsSize(int flags) {
        int size = (flags & 0x1) != 0 ? 4 : 2;
        if ((flags & 0x8) != 0) {
            size += 2;
        } else if ((flags & 0x40) != 0) {
            size += 4;
        } else if ((flags & 0x80) != 0) {
            size += 8;
        }
        return size;
    }

    /**
     * Liefert den aufgelösten Umriss einer Glyphe (Komponenten werden mit ihrem Offset/Skalierung eingesetzt).
     *
     * @param glyphId Glyph-ID
     * @return Umriss, leer bei Glyphen ohne Konturen
     */
    public GlyphOutline outline(int glyphId) {
        List<Contour> contours = new ArrayList<>();
        collectContours(glyphId, new double[] {1, 0, 0, 1, 0, 0}, contours, 0);
        if (contours.isEmpty()) {
            return GlyphOutline.empty();
        }
        int xMin = Integer.MAX_VALUE;
        int yMin = Integer.MAX_VALUE;
        int xMax = Integer.MIN_VALUE;
        int yMax = Integer.MIN_VALUE;
        for (Contour c : contours) {
            for (int i = 0; i < c.size(); i++) {
                xMin = Math.min(xMin, c.x[i]);
                xMax = Math.max(xMax, c.x[i]);
                yMin = Math.min(yMin, c.y[i]);
                yMax = Math.max(yMax, c.y[i]);
            }
        }
        return new GlyphOutline(contours, xMin, yMin, xMax, yMax);
    }

    private void collectContours(int glyphId, double[] m, List<Contour> out, int depth) {
        if (depth > 8) {
            return;
        }
        byte[] raw = rawGlyphData(glyphId);
        if (raw.length < 10) {
            return;
        }
        ByteBuffer g = ByteBuffer.wrap(raw).order(ByteOrder.BIG_ENDIAN);
        int numberOfContours = g.getShort(0);
        if (numberOfContours >= 0) {
            for (Contour c : parseSimpleGlyph(g, numberOfContours)) {
                int[] xs = new int[c.size()];
                int[] ys = new int[c.size()];
                for (int i = 0; i < c.size(); i++) {
                    xs[i] = (int) Math.round(m[0] * c.x[i] + m[2] * c.y[i] + m[4]);
                    ys[i] = (int) Math.round(m[1] * c.x[i] + m[3] * c.y[i] + m[5]);
                }
                out.add(new Contour(xs, ys, c.onCurve));
            }
            return;
        }
        int pos = 10;
        int flags;
        do {
            flags = g.getShort(pos) & 0xFFFF;
            int component = g.getShort(pos + 2) & 0xFFFF;
            pos += 4;
            int dx;
            int dy;
            if ((flags & 0x1) != 0) {
                dx = g.getShort(pos);
                dy = g.getShort(pos + 2);
                pos += 4;
            } else {
                dx = g.get(pos);
                dy = g.get(pos + 1);
                pos += 2;
            }
            double a = 1;
            double b = 0;
            double c = 0;
            double d = 1;
            if ((flags & 0x8) != 0) {
                a = f2dot14(g.getShort(pos));
                d = a;
                pos += 2;
            } else if ((flags & 0x40) != 0) {
                a = f2dot14(g.getShort(pos));
                d = f2dot14(g.getShort(pos + 2));
                pos += 4;
            } else if ((flags & 0x80) != 0) {
                a = f2dot14(g.getShort(pos));
                b = f2dot14(g.getShort(pos + 2));
                c = f2dot14(g.getShort(pos + 4));
                d = f2dot14(g.getShort(pos + 6));
                pos += 8;
            }
            if ((flags & 0x2) == 0) {
                dx = 0;
                dy = 0;
            }
            double[] child = {
                m[0] * a + m[2] * b, m[1] * a + m[3] * b,
                m[0] * c + m[2] * d, m[1] * c + m[3] * d,
                m[0] * dx + m[2] * dy + m[4], m[1] * dx + m[3] * dy + m[5]
            };
            collectContours(component, child, out, depth + 1);
        } while ((flags & 0x20) != 0);
    }

    private static double f2dot14(short value) {
        return value / 16384.0;
    }

    private static List<Contour> parseSimpleGlyph(ByteBuffer g, int numberOfContours) {
        int[] endPts = new int[numberOfContours];
        for (int i = 0; i < numberOfContours; i++) {
            endPts[i] = g.getShort(10 + i * 2) & 0xFFFF;
        }
        int numPoints = numberOfContours == 0 ? 0 : endPts[numberOfContours - 1] + 1;
        int instructionLength = g.getShort(10 + numberOfContours * 2) & 0xFFFF;
        int pos = 12 + numberOfContours * 2 + instructionLength;
        int[] flags = new int[numPoints];
        for (int i = 0; i < numPoints; i++) {
            int flag = g.get(pos++) & 0xFF;
            flags[i] = flag;
            if ((flag & 0x08) != 0) {
                int repeat = g.get(pos++) & 0xFF;
                for (int r = 0; r < repeat && i + 1 < numPoints; r++) {
                    flags[++i] = flag;
                }
            }
        }
        int[] xs = new int[numPoints];
        int value = 0;
        for (int i = 0; i < numPoints; i++) {
            int flag = flags[i];
            if ((flag & 0x02) != 0) {
                int delta = g.get(pos++) & 0xFF;
                value += (flag & 0x10) != 0 ? delta : -delta;
            } else if ((flag & 0x10) == 0) {
                value += g.getShort(pos);
                pos += 2;
            }
            xs[i] = value;
        }
        int[] ys = new int[numPoints];
        value = 0;
        for (int i = 0; i < numPoints; i++) {
            int flag = flags[i];
            if ((flag & 0x04) != 0) {
                int delta = g.get(pos++) & 0xFF;
                value += (flag & 0x20) != 0 ? delta : -delta;
            } else if ((flag & 0x20) == 0) {
                value += g.getShort(pos);
                pos += 2;
            }
            ys[i] = value;
        }
        List<Contour> contours = new ArrayList<>();
        int start = 0;
        for (int end : endPts) {
            int n = end - start + 1;
            if (n > 0) {
                boolean[] on = new boolean[n];
                for (int i = 0; i < n; i++) {
                    on[i] = (flags[start + i] & 0x01) != 0;
                }
                contours.add(new Contour(Arrays.copyOfRange(xs, start, end + 1),
                        Arrays.copyOfRange(ys, start, end + 1), on));
            }
            start = end + 1;
        }
        return contours;
    }

    /**
     * Liefert die Lookup-Indizes eines Features für das erste vorhandene Skript der Kandidatenliste.
     * Fällt auf {@code DFLT} und danach {@code latn} zurück.
     *
     * @param gsubTable {@code true} für GSUB, {@code false} für GPOS
     * @param scriptTags Skript-Tags in Präferenzreihenfolge (z. B. {@code dev2}, {@code deva})
     * @param featureTag Feature-Tag (z. B. {@code liga})
     * @return Lookup-Indizes in aufsteigender Reihenfolge
     */
    public int[] lookupIndices(boolean gsubTable, List<String> scriptTags, String featureTag) {
        LayoutTable layout = gsubTable ? gsub : gpos;
        int[] featureIndices = null;
        List<String> candidates = new ArrayList<>(scriptTags);
        candidates.add("DFLT");
        candidates.add("latn");
        for (String script : candidates) {
            featureIndices = layout.scriptFeatures().get(script);
            if (featureIndices != null) {
                break;
            }
        }
        if (featureIndices == null) {
            return new int[0];
        }
        return Arrays.stream(featureIndices)
                .filter(i -> i < layout.features().size())
                .mapToObj(i -> layout.features().get(i))
                .filter(f -> f.tag().equals(featureTag))
                .flatMapToInt(f -> Arrays.stream(f.lookups()))
                .distinct()
                .sorted()
                .toArray();
    }

    /**
     * Liefert alle GSUB-Lookups in Lookup-Listen-Reihenfolge.
     *
     * @return GSUB-Lookups
     */
    public List<Lookup> gsubLookups() {
        return gsub.lookups();
    }

    /**
     * Liefert alle GPOS-Lookups in Lookup-Listen-Reihenfolge.
     *
     * @return GPOS-Lookups
     */
    public List<Lookup> gposLookups() {
        return gpos.lookups();
    }

    /**
     * Liefert die Skript-Tags der GSUB- bzw. GPOS-Skriptliste.
     *
     * @param gsubTable {@code true} für GSUB
     * @return Skript-Tags
     */
    public Set<String> scriptTags(boolean gsubTable) {
        return (gsubTable ? gsub : gpos).scriptFeatures().keySet();
    }

    /**
     * Liefert die Kerning-Anpassung der Legacy-{@code kern}-Tabelle.
     *
     * @param left  erste Glyphe
     * @param right zweite Glyphe
     * @return Anpassung in Font-Einheiten (0, wenn nicht vorhanden)
     */
    public int legacyKerning(int left, int right) {
        return legacyKerning.getOrDefault(pairKey(left, right), 0);
    }
}

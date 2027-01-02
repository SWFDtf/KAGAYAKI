package de.swfdtf.tools;

import de.swfdtf.graphics.OpenTypeFontBuilder;
import de.swfdtf.graphics.OpenTypeFontFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedMap;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Deterministisches Font-Subsetting für {@code .vpak}-Release-Builds ({@code #2626}) in reinem Java
 * (Ersatz für {@code hb_subset}).
 *
 * <p>Ermittelt alle in {@code .vjava}-Skripten, {@code tl/}-Übersetzungen und Projekt-JSON verwendeten Codepoints
 * zuzüglich eines dynamischen UI-Zeichensatzes ({@link #DEFAULT_UI_CHARSET}) und entfernt alle übrigen Glyphen aus
 * TrueType-Schriften ({@code glyf}-Umrisse): Glyph-IDs werden kompakt neu nummeriert (Komponenten zusammengesetzter
 * Glyphen werden mitgenommen und umgeschrieben), {@code cmap}, {@code hmtx}, {@code loca}, {@code glyf},
 * {@code maxp}, {@code hhea}, {@code head} und {@code post} (Version 3) werden neu geschrieben, {@code OS/2},
 * {@code name} und Hinting-Tabellen bleiben erhalten. Bei TrueType glyph-ID-abhängige Layout- und Zusatztabellen
 * ({@code GSUB}, {@code GPOS}, {@code GDEF}, {@code kern}, {@code vmtx} …) werden verworfen — das Subsetting ist
 * daher für Dialog-/UI-Schriften (z. B. CJK) gedacht, nicht für Schriften, die komplexes Shaping benötigen.
 * Bei CFF-basierten {@code .otf}-Dateien (auch CID-keyed) bleiben die Glyph-IDs und damit Metriken und Kerning
 * erhalten; nur unbenutzte Umrisse und Unterprogramme werden geleert ({@code #1997}). Aus {@code .ttc}-Sammlungen
 * wird die erste Schrift übernommen, denn nur diese lädt die Engine. CFF2 bleibt unverändert. Gleiche Eingaben
 * ergeben bitidentische Ausgaben.</p>
 */
public final class FontSubsetterService {

    /** Dynamischer UI-Zeichensatz (druckbares ASCII, deutsche Sonderzeichen, typografische Zeichen). */
    public static final String DEFAULT_UI_CHARSET;

    private static final Set<String> DROPPED_TABLES = Set.of("GSUB", "GPOS", "GDEF", "kern", "hdmx", "VDMX", "LTSH",
            "DSIG", "vhea", "vmtx", "BASE", "JSTF", "MATH", "morx", "kerx", "EBDT", "EBLC", "EBSC", "CBDT",
            "CBLC", "sbix", "COLR", "CPAL", "SVG ", "meta",
            "fvar", "gvar", "avar", "cvar", "HVAR", "VVAR", "MVAR", "STAT");
    private static final Set<String> REWRITTEN_TABLES = Set.of("glyf", "loca", "hmtx", "hhea", "maxp", "head", "cmap",
            "post");
    private static final Set<String> SKIPPED_DIRECTORIES = Set.of("saves", "build", "dist", ".git", ".gradle",
            ".idea", "out");

    private static final Pattern UNICODE_ESCAPE = Pattern.compile("\\\\u+([0-9a-fA-F]{4})");

    static {
        StringBuilder sb = new StringBuilder();
        for (char c = 0x20; c < 0x7F; c++) {
            sb.append(c);
        }
        sb.append("ÄÖÜäöüßẞ€„“”‚‘’«»…–—·•°§©®™ ");
        DEFAULT_UI_CHARSET = sb.toString();
    }

    /**
     * Ergebnis des Subsettings einer Schrift.
     *
     * @param source         Quelldatei (oder {@code null} bei In-Memory-Subsetting)
     * @param target         Zieldatei (oder {@code null})
     * @param originalBytes  Größe der Quelldatei
     * @param subsetBytes    Größe der Ausgabe
     * @param originalGlyphs Glyphen der Quelle
     * @param subsetGlyphs   Glyphen der Ausgabe
     * @param covered        abgedeckte angeforderte Codepoints
     * @param missing        angeforderte, in der Quelle nicht vorhandene Codepoints (ohne Steuerzeichen)
     * @param subsetApplied  {@code false}, wenn die Schrift unverändert übernommen wurde (z. B. CFF2)
     */
    public record SubsetResult(Path source, Path target, long originalBytes, long subsetBytes, int originalGlyphs,
                               int subsetGlyphs, SortedSet<Integer> covered, SortedSet<Integer> missing,
                               boolean subsetApplied) {
        /**
         * Kopiert die Mengen unveränderlich.
         *
         * @param source         Quelle
         * @param target         Ziel
         * @param originalBytes  Quellgröße
         * @param subsetBytes    Zielgröße
         * @param originalGlyphs Quellglyphen
         * @param subsetGlyphs   Zielglyphen
         * @param covered        abgedeckte Codepoints
         * @param missing        fehlende Codepoints
         * @param subsetApplied  Subsetting angewendet
         */
        public SubsetResult {
            covered = Collections.unmodifiableSortedSet(new TreeSet<>(covered));
            missing = Collections.unmodifiableSortedSet(new TreeSet<>(missing));
        }

        /**
         * Liefert die relative Größenreduktion.
         *
         * @return {@code 1 - subset/original} (0 bei leerer Quelle)
         */
        public double reduction() {
            return originalBytes == 0 ? 0 : 1.0 - subsetBytes / (double) originalBytes;
        }
    }

    /**
     * Subset-Ergebnis im Speicher.
     *
     * @param fontBytes Ausgabeschrift
     * @param result    Kennzahlen
     */
    public record SubsetFont(byte[] fontBytes, SubsetResult result) {
        /**
         * Kopiert die Schriftbytes.
         *
         * @param fontBytes Ausgabeschrift
         * @param result    Kennzahlen
         */
        public SubsetFont {
            fontBytes = fontBytes.clone();
        }

        /**
         * Liefert eine Kopie der Schriftbytes.
         *
         * @return Schriftbytes
         */
        @Override
        public byte[] fontBytes() {
            return fontBytes.clone();
        }
    }

    /**
     * Erzeugt den Dienst.
     */
    public FontSubsetterService() {
    }

    /**
     * Sammelt alle Codepoints aus {@code .vjava}-, {@code .json}- und {@code .java}-Dateien eines Projekts (inklusive
     * {@code tl/}),
     * ohne {@code saves/}, {@code build/} und {@code dist/}.
     *
     * @param projectRoot Projektwurzel
     * @return sortierte Codepoints (ohne Steuerzeichen)
     * @throws IOException bei Lesefehlern
     */
    public SortedSet<Integer> collectProjectCodepoints(Path projectRoot) throws IOException {
        Objects.requireNonNull(projectRoot, "projectRoot");
        SortedSet<Integer> codepoints = new TreeSet<>();
        try (Stream<Path> files = Files.walk(projectRoot)) {
            for (Path file : files.filter(Files::isRegularFile).sorted().toList()) {
                Path rel = projectRoot.relativize(file);
                boolean skipped = false;
                for (Path part : rel) {
                    if (SKIPPED_DIRECTORIES.contains(part.toString())) {
                        skipped = true;
                        break;
                    }
                }
                String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
                boolean escapes = name.endsWith(".json") || name.endsWith(".java");
                if (skipped || !(escapes || name.endsWith(".vjava"))) {
                    continue;
                }
                String text = Files.readString(file, StandardCharsets.UTF_8);
                if (escapes) {
                    // JSON und Java dürfen Zeichen als Unicode-Escape schreiben; beide Schreibweisen zählen.
                    text += UNICODE_ESCAPE.matcher(text).replaceAll(match ->
                            Matcher.quoteReplacement(String.valueOf((char) Integer.parseInt(match.group(1), 16))));
                }
                text.codePoints()
                        .filter(cp -> !Character.isISOControl(cp))
                        .forEach(codepoints::add);
            }
        }
        return codepoints;
    }

    /**
     * Subsettet alle TrueType-Schriften ({@code .ttf}/{@code .otf}) unter {@code projectRoot/assets} auf die
     * Projekt-Codepoints plus {@link #DEFAULT_UI_CHARSET} und {@code extraCharacters}; die Ausgaben landen unter
     * gleichem relativen Pfad in {@code outputRoot}.
     *
     * @param projectRoot     Projektwurzel
     * @param outputRoot      Zielverzeichnis (z. B. Staging-Verzeichnis des {@code .vpak}-Builds)
     * @param extraCharacters zusätzliche dynamische Zeichen (z. B. Namenseingabe), darf leer sein
     * @return Ergebnisse je Schrift in sortierter Pfadreihenfolge
     * @throws IOException bei Lese-/Schreibfehlern
     */
    public List<SubsetResult> subsetProjectFonts(Path projectRoot, Path outputRoot, String extraCharacters)
            throws IOException {
        Objects.requireNonNull(outputRoot, "outputRoot");
        SortedSet<Integer> codepoints = collectProjectCodepoints(projectRoot);
        DEFAULT_UI_CHARSET.codePoints().forEach(codepoints::add);
        Objects.requireNonNull(extraCharacters, "extraCharacters").codePoints().forEach(codepoints::add);
        Path assets = projectRoot.resolve("assets");
        List<SubsetResult> results = new ArrayList<>();
        if (!Files.isDirectory(assets)) {
            return results;
        }
        List<Path> fonts;
        try (Stream<Path> files = Files.walk(assets)) {
            fonts = files.filter(Files::isRegularFile).filter(p -> {
                String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
                return n.endsWith(".ttf") || n.endsWith(".otf");
            }).sorted().toList();
        }
        for (Path font : fonts) {
            Path target = outputRoot.resolve(projectRoot.relativize(font).toString());
            Files.createDirectories(target.toAbsolutePath().getParent());
            byte[] source = Files.readAllBytes(font);
            SubsetFont subset = subset(source, codepoints);
            Files.write(target, subset.fontBytes());
            SubsetResult r = subset.result();
            results.add(new SubsetResult(font, target, r.originalBytes(), r.subsetBytes(), r.originalGlyphs(),
                    r.subsetGlyphs(), r.covered(), r.missing(), r.subsetApplied()));
        }
        return results;
    }

    /**
     * Ergänzungsschrift nur mit den Zeichen, die dem Basis-Subset fehlen ({@code #2743}). Im Spiel hängt man sie mit
     * {@code FontManager.addFallbackFont} an.
     *
     * @param fontBytes volle Quellschrift
     * @param base      Codepoints, die das ausgelieferte Subset schon hat
     * @param wanted    Codepoints, die Patch oder Mod brauchen
     * @return Delta-Schrift und Kennzahlen
     */
    public SubsetFont subsetDelta(byte[] fontBytes, Set<Integer> base, Set<Integer> wanted) {
        Set<Integer> added = new TreeSet<>(Objects.requireNonNull(wanted, "wanted"));
        added.removeAll(Objects.requireNonNull(base, "base"));
        return subset(fontBytes, added);
    }

    /**
     * Subsettet eine Schrift auf die angegebenen Codepoints.
     *
     * @param fontBytes  Quellschrift
     * @param codepoints benötigte Codepoints
     * @return Ausgabeschrift und Kennzahlen
     * @throws IllegalArgumentException bei ungültigen Schriftdaten
     */
    public SubsetFont subset(byte[] fontBytes, Set<Integer> codepoints) {
        Objects.requireNonNull(fontBytes, "fontBytes");
        Objects.requireNonNull(codepoints, "codepoints");
        byte[] sfnt = firstFace(fontBytes);
        boolean openType = sfnt.length > 4 && new String(sfnt, 0, 4, StandardCharsets.ISO_8859_1).equals("OTTO");
        if (openType) {
            // Der Parser kennt nur die TrueType-Kennung, der Tabellenaufbau ist derselbe.
            sfnt = sfnt.clone();
            sfnt[0] = 0;
            sfnt[1] = 1;
            sfnt[2] = 0;
            sfnt[3] = 0;
        }
        OpenTypeFontFile font = OpenTypeFontFile.parse(sfnt);
        SortedSet<Integer> covered = new TreeSet<>();
        SortedSet<Integer> missing = new TreeSet<>();
        for (int cp : codepoints) {
            if (Character.isISOControl(cp)) {
                continue;
            }
            if (font.glyphForCodepoint(cp) != 0) {
                covered.add(cp);
            } else {
                missing.add(cp);
            }
        }
        if (font.hasTable("CFF ")) {
            return subsetCff(font, fontBytes.length, covered, missing);
        }
        if (!font.hasGlyfOutlines()) {
            return new SubsetFont(fontBytes, new SubsetResult(null, null, fontBytes.length, fontBytes.length,
                    font.numGlyphs(), font.numGlyphs(), covered, missing, false));
        }

        SortedSet<Integer> keep = new TreeSet<>();
        keep.add(0);
        Deque<Integer> queue = new ArrayDeque<>();
        for (int cp : covered) {
            queue.add(font.glyphForCodepoint(cp));
        }
        while (!queue.isEmpty()) {
            int gid = queue.poll();
            if (keep.add(gid) || gid == 0) {
                for (int component : font.compositeComponents(gid)) {
                    if (!keep.contains(component)) {
                        queue.add(component);
                    }
                }
            }
        }
        Map<Integer, Integer> remap = new TreeMap<>();
        for (int gid : keep) {
            remap.put(gid, remap.size());
        }

        Map<String, byte[]> tables = new TreeMap<>();
        for (String tag : font.tableTags()) {
            if (!DROPPED_TABLES.contains(tag) && !REWRITTEN_TABLES.contains(tag)) {
                tables.put(tag, font.tableBytes(tag));
            }
        }
        ByteArrayOutputStream glyf = new ByteArrayOutputStream();
        ByteBuffer loca = ByteBuffer.allocate((keep.size() + 1) * 4).order(ByteOrder.BIG_ENDIAN);
        ByteBuffer hmtx = ByteBuffer.allocate(keep.size() * 4).order(ByteOrder.BIG_ENDIAN);
        for (int gid : keep) {
            loca.putInt(glyf.size());
            byte[] data = rewriteComposite(font.rawGlyphData(gid), remap);
            glyf.writeBytes(data);
            while (glyf.size() % 4 != 0) {
                glyf.write(0);
            }
            hmtx.putShort((short) font.advanceWidth(gid));
            hmtx.putShort((short) font.leftSideBearing(gid));
        }
        loca.putInt(glyf.size());
        tables.put("glyf", glyf.toByteArray());
        tables.put("loca", loca.array());
        tables.put("hmtx", hmtx.array());

        byte[] head = font.tableBytes("head");
        head[50] = 0;
        head[51] = 1;
        tables.put("head", head);
        byte[] hhea = font.tableBytes("hhea");
        hhea[34] = (byte) (keep.size() >>> 8);
        hhea[35] = (byte) keep.size();
        tables.put("hhea", hhea);
        byte[] maxp = font.tableBytes("maxp");
        maxp[4] = (byte) (keep.size() >>> 8);
        maxp[5] = (byte) keep.size();
        tables.put("maxp", maxp);
        tables.put("post", postVersion3(font));

        SortedMap<Integer, Integer> cmap = new TreeMap<>();
        for (int cp : covered) {
            cmap.put(cp, remap.get(font.glyphForCodepoint(cp)));
        }
        tables.put("cmap", OpenTypeFontBuilder.cmapTable(cmap));
        if (tables.containsKey("OS/2") && !cmap.isEmpty()) {
            byte[] os2 = tables.get("OS/2");
            if (os2.length >= 68) {
                int first = Math.min(cmap.firstKey(), 0xFFFF);
                int last = Math.min(cmap.lastKey(), 0xFFFF);
                os2[64] = (byte) (first >>> 8);
                os2[65] = (byte) first;
                os2[66] = (byte) (last >>> 8);
                os2[67] = (byte) last;
            }
        }
        byte[] out = OpenTypeFontBuilder.assemble(tables);
        return new SubsetFont(out, new SubsetResult(null, null, fontBytes.length, out.length, font.numGlyphs(),
                keep.size(), covered, missing, true));
    }

    // Liefert die erste Schrift einer Sammlung (ttcf) als eigenständige Datei, sonst die Eingabe.
    private static byte[] firstFace(byte[] data) {
        if (data.length < 16 || !new String(data, 0, 4, StandardCharsets.ISO_8859_1).equals("ttcf")) {
            return data;
        }
        ByteBuffer buf = ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN);
        try {
            int face = buf.getInt(12);
            Map<String, byte[]> tables = new TreeMap<>();
            for (int i = 0; i < (buf.getShort(face + 4) & 0xFFFF); i++) {
                int record = face + 12 + i * 16;
                int offset = buf.getInt(record + 8);
                tables.put(new String(data, record, 4, StandardCharsets.ISO_8859_1),
                        Arrays.copyOfRange(data, offset, offset + buf.getInt(record + 12)));
            }
            return OpenTypeFontBuilder.assemble(tables);
        } catch (IndexOutOfBoundsException | IllegalArgumentException e) {
            throw new IllegalArgumentException("Beschädigte Schriftsammlung", e);
        }
    }

    private static SubsetFont subsetCff(OpenTypeFontFile font, int originalBytes, SortedSet<Integer> covered,
                                        SortedSet<Integer> missing) {
        Set<Integer> keep = new TreeSet<>();
        keep.add(0);
        SortedMap<Integer, Integer> cmap = new TreeMap<>();
        for (int cp : covered) {
            cmap.put(cp, font.glyphForCodepoint(cp));
            keep.add(font.glyphForCodepoint(cp));
        }
        Map<String, byte[]> tables = new TreeMap<>();
        for (String tag : font.tableTags()) {
            if (!DROPPED_TABLES.contains(tag) || tag.equals("GPOS") || tag.equals("GDEF") || tag.equals("kern")) {
                tables.put(tag, font.tableBytes(tag));
            }
        }
        tables.put("CFF ", CffSubsetter.subset(font.tableBytes("CFF "), keep));
        tables.put("cmap", OpenTypeFontBuilder.cmapTable(cmap));
        byte[] out = OpenTypeFontBuilder.assemble(tables);
        return new SubsetFont(out, new SubsetResult(null, null, originalBytes, out.length, font.numGlyphs(),
                font.numGlyphs(), covered, missing, true));
    }

    private static byte[] postVersion3(OpenTypeFontFile font) {
        byte[] post = font.hasTable("post") ? font.tableBytes("post") : OpenTypeFontBuilder.postTable();
        byte[] v3 = new byte[32];
        System.arraycopy(post, 0, v3, 0, Math.min(32, post.length));
        v3[0] = 0;
        v3[1] = 3;
        v3[2] = 0;
        v3[3] = 0;
        return v3;
    }

    private static byte[] rewriteComposite(byte[] raw, Map<Integer, Integer> remap) {
        if (raw.length < 10) {
            return raw;
        }
        ByteBuffer g = ByteBuffer.wrap(raw.clone()).order(ByteOrder.BIG_ENDIAN);
        if (g.getShort(0) >= 0) {
            return raw;
        }
        int pos = 10;
        int flags;
        do {
            flags = g.getShort(pos) & 0xFFFF;
            int component = g.getShort(pos + 2) & 0xFFFF;
            g.putShort(pos + 2, (short) (int) remap.getOrDefault(component, 0));
            int size = (flags & 0x1) != 0 ? 4 : 2;
            if ((flags & 0x8) != 0) {
                size += 2;
            } else if ((flags & 0x40) != 0) {
                size += 4;
            } else if ((flags & 0x80) != 0) {
                size += 8;
            }
            pos += 4 + size;
        } while ((flags & 0x20) != 0);
        return g.array();
    }
}

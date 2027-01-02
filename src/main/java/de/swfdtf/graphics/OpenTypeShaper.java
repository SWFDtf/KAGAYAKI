package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Reine-Java-Referenzimplementierung von {@link TextShaper} auf Basis von {@link OpenTypeFontFile}
 * ({@code #2622}). Bildet die HarfBuzz-Pipeline für die Grundfälle nach:
 *
 * <ul>
 *   <li>Cluster-Bildung „monotone graphemes“: kombinierende Zeichen und ZWJ/ZWNJ übernehmen den Cluster
 *       des vorherigen Zeichens; Ligaturen verschmelzen Cluster auf das Minimum.</li>
 *   <li>Latein/Standard: GSUB {@code ccmp}, {@code locl}, {@code rlig}, {@code liga}, {@code clig},
 *       {@code calt}; GPOS {@code kern} (sonst Legacy-{@code kern}-Tabelle), {@code mark}, {@code mkmk}.</li>
 *   <li>Arabisch: Joining-Analyse (Joining-Typen D/R/C/T/U) → {@code isol}/{@code init}/{@code medi}/{@code fina}
 *       je Glyphe, danach {@code rlig}, {@code calt}, {@code liga}; Ausgabe in visueller (RTL-)Reihenfolge.</li>
 *   <li>Devanagari ({@code dev2}): Silbensegmentierung, Reph-Erkennung ({@code rphf}), Halbformen
 *       ({@code half}), {@code akhn}/{@code pres}/{@code abvs}/{@code blws}/{@code psts}, Vorziehen der
 *       Prä-Basis-Matra U+093F, Reph-Endstellung hinter den Konsonanten, Cluster-Verschmelzung je Silbe.</li>
 *   <li>Mark-Positionierung (GPOS 4/6) mit GDEF-Mark-Klassen; Marks erhalten Vorschub 0.</li>
 * </ul>
 *
 * <p>Nicht abgedeckt (bewusst vereinfacht): kontextuelle Lookups (GSUB 5/6/8, GPOS 7/8), Multiple-/Alternate-
 * Substitution, Cursive-Attachment, Thai/Khmer/Myanmar-Shaper, vertikales Layout und Varianten-Fonts.</p>
 */
public final class OpenTypeShaper implements TextShaper {

    private static final int ZWNJ = 0x200C;
    private static final int ZWJ = 0x200D;
    private static final int DEVA_RA = 0x0930;
    private static final int DEVA_HALANT = 0x094D;
    private static final int DEVA_NUKTA = 0x093C;
    private static final int DEVA_PRE_BASE_MATRA = 0x093F;

    private static final List<String> LATIN_GSUB = List.of("ccmp", "locl", "rlig", "liga", "clig", "calt");
    private static final List<List<String>> ARABIC_STAGES = List.of(List.of("ccmp", "locl"), List.of("isol"),
            List.of("fina"), List.of("medi"), List.of("init"), List.of("rlig"), List.of("rclt", "calt"),
            List.of("liga", "clig", "mset"));
    private static final List<String> ARABIC_GPOS = List.of("curs", "kern", "mark", "mkmk");
    private static final List<String> INDIC_GSUB = List.of("nukt", "akhn", "rphf", "half", "pres", "abvs",
            "blws", "psts", "haln", "calt", "liga");
    private static final List<String> TIBETAN_FEATURES = List.of("ccmp", "locl", "abvs", "blws", "calt", "liga");
    private static final List<String> STACK_GPOS = List.of("kern", "dist", "abvm", "blwm", "mark", "mkmk");
    private static final List<List<String>> KHMER_STAGES = List.of(List.of("locl", "ccmp"),
            List.of("pref", "blwf", "abvf", "pstf", "cfar"),
            List.of("pres", "abvs", "blws", "psts", "clig", "liga", "calt"));
    private static final int KHMER_COENG = 0x17D2;
    private static final int KHMER_RO = 0x179A;
    private static final List<String> DEFAULT_GPOS = List.of("kern", "mark", "mkmk");
    private static final List<String> INDIC_GPOS = List.of("kern", "dist", "abvm", "blwm", "mark", "mkmk");

    /** Interne Glyphinformation während des Shapings. */
    private static final class Info {
        private int glyph;
        private int cluster;
        private final int codepoint;
        private String form;
        private boolean rephCandidate;
        private boolean halfCandidate;
        private boolean reph;
        private int syllable = -1;
        private int advance;
        private int xOffset;
        private int yOffset;
        private int attachedTo = -1;
        private int anchorDx;
        private int anchorDy;

        Info(int codepoint, int cluster) {
            this.codepoint = codepoint;
            this.cluster = cluster;
        }

        Info copyAs(int newGlyph) {
            Info copy = new Info(codepoint, cluster);
            copy.glyph = newGlyph;
            copy.form = form;
            copy.syllable = syllable;
            return copy;
        }
    }

    private final OpenTypeFontFile font;
    private final String language;

    /**
     * Erzeugt einen Referenz-Shaper für eine Schrift.
     *
     * @param font geparste Schrift
     */
    public OpenTypeShaper(OpenTypeFontFile font) {
        this(font, null);
    }

    /**
     * Shaper für ein OpenType-Sprachsystem, damit {@code locl} die regionalen Formen wählt ({@code #2780}).
     *
     * @param font     geparste Schrift
     * @param language OpenType-Sprachtag mit vier Zeichen wie {@code "ZHS "}, {@code "ZHT "} oder {@code "JAN "};
     *                 {@code null} = Standard
     */
    public OpenTypeShaper(OpenTypeFontFile font, String language) {
        this.font = Objects.requireNonNull(font, "font");
        this.language = language;
    }

    /**
     * OpenType-Sprachtag zum aktiven Regional-Tag ({@code #2780}).
     *
     * @param localeTag Regional-Tag wie {@code zh_TW}, {@code zh-CN} oder {@code ja}
     * @return {@code "ZHT "}, {@code "ZHH "}, {@code "ZHS "}, {@code "JAN "}, {@code "KOR "} oder {@code null}
     */
    public static String languageFor(String localeTag) {
        Locale locale = Locale.forLanguageTag(localeTag.replace('_', '-'));
        return switch (locale.getLanguage()) {
            case "zh" -> "HK".equals(locale.getCountry()) ? "ZHH "
                    : "TW".equals(locale.getCountry()) || "Hant".equals(locale.getScript()) ? "ZHT " : "ZHS ";
            case "ja" -> "JAN ";
            case "ko" -> "KOR ";
            default -> null;
        };
    }

    @Override
    public String backendName() {
        return "opentype-java-reference";
    }

    /**
     * Ermittelt das OpenType-Skript-Tag anhand des ersten Zeichens mit eindeutigem Skript.
     *
     * @param text Eingabetext
     * @return {@code arab}, {@code dev2}, {@code hebr}, {@code thai}, {@code lao }, {@code tibt}, {@code khmr},
     *         {@code mong}, {@code hani} oder {@code latn}
     */
    public static String detectScript(String text) {
        Objects.requireNonNull(text, "text");
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            Character.UnicodeScript script = Character.UnicodeScript.of(cp);
            switch (script) {
                case ARABIC:
                    return "arab";
                case DEVANAGARI:
                    return "dev2";
                case HEBREW:
                    return "hebr";
                case LATIN:
                    return "latn";
                case THAI:
                    return "thai";
                case LAO:
                    return "lao ";
                case TIBETAN:
                    return "tibt";
                case KHMER:
                    return "khmr";
                case MONGOLIAN:
                    return "mong";
                case HAN:
                    return "hani";
                default:
                    break;
            }
            i += Character.charCount(cp);
        }
        return "latn";
    }

    @Override
    public ShapedRun shape(String text, String script, Direction direction) {
        return shape(text, script, direction, FontFeatureSet.EMPTY);
    }

    @Override
    public ShapedRun shape(String text, String script, Direction direction, FontFeatureSet features) {
        Objects.requireNonNull(text, "text");
        Objects.requireNonNull(features, "features");
        String scriptTag = script == null ? detectScript(text) : script;
        Direction dir = direction != null ? direction
                : ("arab".equals(scriptTag) || "hebr".equals(scriptTag) ? Direction.RTL : Direction.LTR);
        List<Info> buffer = new ArrayList<>();
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            Info info = new Info(cp, i);
            if (!buffer.isEmpty() && continuesCluster(cp)) {
                info.cluster = buffer.get(buffer.size() - 1).cluster;
            }
            buffer.add(info);
            i += Character.charCount(cp);
        }
        boolean indic = "dev2".equals(scriptTag) || "deva".equals(scriptTag);
        switch (scriptTag) {
            case "arab":
                return shapeArabic(text, dir, features);
            case "mong":
                assignMongolianForms(buffer);
                return shapeFull(buffer, scriptTag, dir, features, ARABIC_STAGES, ARABIC_GPOS);
            case "thai":
            case "lao ":
                return shapeFull(buffer, scriptTag, dir, features, List.of(LATIN_GSUB), STACK_GPOS);
            case "tibt":
                return shapeFull(buffer, scriptTag, dir, features, List.of(TIBETAN_FEATURES), STACK_GPOS);
            case "hani":
                return shapeFull(buffer, scriptTag, dir, features, List.of(LATIN_GSUB), DEFAULT_GPOS);
            case "khmr":
                reorderKhmer(buffer);
                return shapeFull(buffer, scriptTag, dir, features, KHMER_STAGES, STACK_GPOS);
            default:
                break;
        }
        List<String> scriptTags = indic ? List.of("dev2", "deva") : List.of(scriptTag);
        if (indic) {
            prepareIndic(buffer);
        }
        for (Info info : buffer) {
            info.glyph = font.glyphForCodepoint(info.codepoint);
        }

        if (indic) {
            applyGsubFeatures(buffer, scriptTags, featureList(INDIC_GSUB, features, INDIC_GSUB.size()));
            finalIndicReordering(buffer);
        } else {
            applyGsubFeatures(buffer, scriptTags, featureList(LATIN_GSUB, features, 2));
        }

        for (Info info : buffer) {
            info.advance = font.isMark(info.glyph) ? 0 : font.advanceWidth(info.glyph);
        }
        List<String> gposFeatures = featureList(indic ? INDIC_GPOS : DEFAULT_GPOS, features,
                (indic ? INDIC_GPOS : DEFAULT_GPOS).size());
        boolean gposKern = font.lookupIndices(false, scriptTags, "kern").length > 0;
        for (String feature : gposFeatures) {
            for (int index : font.lookupIndices(false, scriptTags, feature)) {
                OpenTypeFontFile.Lookup lookup = font.gposLookups().get(index);
                if (lookup instanceof OpenTypeFontFile.PairPosLookup pair) {
                    applyPairPos(buffer, pair);
                } else if (lookup instanceof OpenTypeFontFile.MarkAttachmentLookup markLookup) {
                    applyMarkAttachment(buffer, markLookup);
                }
            }
        }
        if (!gposKern && !features.isDisabled("kern")) {
            applyLegacyKerning(buffer);
        }

        List<Info> visual = new ArrayList<>(buffer);
        if (dir == Direction.RTL) {
            Collections.reverse(visual);
        }
        resolveMarkOffsets(buffer, visual);
        List<ShapedGlyph> glyphs = new ArrayList<>(visual.size());
        for (Info info : visual) {
            glyphs.add(new ShapedGlyph(info.glyph, info.cluster, info.advance, 0, info.xOffset, info.yOffset));
        }
        return new ShapedRun(glyphs, indic ? "dev2" : scriptTag, dir);
    }

    /**
     * Bildet die wirksame Feature-Liste: Standard-Features ohne ausdrücklich deaktivierte, dazu die
     * zusätzlich aktivierten Tags an der Einfügeposition (nach Filterung).
     */
    private static List<String> featureList(List<String> defaults, FontFeatureSet set, int insertAt) {
        if (set.isEmpty()) {
            return defaults;
        }
        List<String> out = new ArrayList<>();
        for (String tag : defaults) {
            if (!set.isDisabled(tag)) {
                out.add(tag);
            }
        }
        int at = Math.min(insertAt, out.size());
        for (String tag : set.enabledTags()) {
            if (!defaults.contains(tag)) {
                out.add(at++, tag);
            }
        }
        return out;
    }

    private static boolean continuesCluster(int cp) {
        int type = Character.getType(cp);
        return type == Character.NON_SPACING_MARK || type == Character.COMBINING_SPACING_MARK
                || type == Character.ENCLOSING_MARK || cp == ZWJ || cp == ZWNJ;
    }

    // ------------------------------------------------------------------ Arabisch

    private enum Joining { U, R, D, C, T }

    private static Joining arabicJoining(int cp) {
        if (cp == ZWJ || cp == 0x0640) {
            return Joining.C;
        }
        int type = Character.getType(cp);
        if (type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK || type == Character.FORMAT
                && cp != ZWNJ) {
            return Joining.T;
        }
        if (cp < 0x0620 || cp > 0x06FF) {
            return Joining.U;
        }
        if (cp >= 0x0622 && cp <= 0x0625 || cp == 0x0627 || cp == 0x0629 || cp >= 0x062F && cp <= 0x0632
                || cp == 0x0648 || cp >= 0x0671 && cp <= 0x0673 || cp >= 0x0675 && cp <= 0x0677
                || cp >= 0x0688 && cp <= 0x0699 || cp == 0x06C0 || cp >= 0x06C3 && cp <= 0x06CB || cp == 0x06CD
                || cp == 0x06CF || cp == 0x06D2 || cp == 0x06D3 || cp == 0x06D5 || cp == 0x06EE || cp == 0x06EF) {
            return Joining.R;
        }
        if (cp == 0x0620 || cp == 0x0626 || cp == 0x0628 || cp >= 0x062A && cp <= 0x062E
                || cp >= 0x0633 && cp <= 0x063F || cp >= 0x0641 && cp <= 0x0647 || cp == 0x0649 || cp == 0x064A
                || cp == 0x066E || cp == 0x066F || cp >= 0x0678 && cp <= 0x0687 || cp >= 0x069A && cp <= 0x06BF
                || cp == 0x06C1 || cp == 0x06C2 || cp == 0x06CC || cp == 0x06CE || cp == 0x06D0 || cp == 0x06D1
                || cp >= 0x06FA && cp <= 0x06FC || cp == 0x06FF) {
            return Joining.D;
        }
        return Joining.U;
    }

    private static void assignArabicForms(List<Info> buffer) {
        int n = buffer.size();
        Joining[] types = new Joining[n];
        for (int i = 0; i < n; i++) {
            types[i] = arabicJoining(buffer.get(i).codepoint);
        }
        for (int i = 0; i < n; i++) {
            Joining t = types[i];
            if (t == Joining.T || t == Joining.U) {
                continue;
            }
            int prev = i - 1;
            while (prev >= 0 && types[prev] == Joining.T) {
                prev--;
            }
            int next = i + 1;
            while (next < n && types[next] == Joining.T) {
                next++;
            }
            boolean joinsPrev = prev >= 0 && (types[prev] == Joining.D || types[prev] == Joining.C);
            boolean joinsNext = next < n && (types[next] == Joining.D || types[next] == Joining.R
                    || types[next] == Joining.C) && (t == Joining.D || t == Joining.C);
            String form;
            if (joinsPrev && joinsNext) {
                form = "medi";
            } else if (joinsPrev) {
                form = "fina";
            } else if (joinsNext) {
                form = "init";
            } else {
                form = "isol";
            }
            buffer.get(i).form = form;
        }
    }

    /** Arabisch läuft über die vollständige {@link OpenTypeLayoutEngine} ({@code #2631}). */
    private ShapedRun shapeArabic(String text, Direction dir, FontFeatureSet features) {
        List<Info> characters = new ArrayList<>();
        for (int i = 0; i < text.length(); ) {
            int cp = text.codePointAt(i);
            Info info = new Info(cp, i);
            if (!characters.isEmpty() && continuesCluster(cp)) {
                info.cluster = characters.get(characters.size() - 1).cluster;
            }
            characters.add(info);
            i += Character.charCount(cp);
        }
        assignArabicForms(characters);
        orderHarakat(characters);
        return shapeFull(characters, "arab", dir, features, ARABIC_STAGES, ARABIC_GPOS);
    }

    /** Volles {@code GSUB}/{@code GPOS} über die {@link OpenTypeLayoutEngine}, Stufe für Stufe. */
    private ShapedRun shapeFull(List<Info> characters, String scriptTag, Direction dir, FontFeatureSet features,
            List<List<String>> stages, List<String> gpos) {
        List<OpenTypeLayoutEngine.Glyph> glyphs = new ArrayList<>(characters.size());
        for (Info info : characters) {
            glyphs.add(new OpenTypeLayoutEngine.Glyph(font.glyphForCodepoint(info.codepoint), info.cluster,
                    info.form));
        }
        OpenTypeLayoutEngine engine = new OpenTypeLayoutEngine(font);
        List<String> scripts = language == null ? List.of(scriptTag)
                : List.of(scriptTag + "/" + language, scriptTag);
        for (List<String> stage : stages) {
            engine.apply(true, scripts, featureList(stage, features, stage.size()).stream()
                    .filter(stage::contains).toList(), glyphs);
        }
        for (OpenTypeLayoutEngine.Glyph glyph : glyphs) {
            glyph.xAdvance = font.advanceWidth(glyph.id);
        }
        engine.apply(false, scripts, featureList(gpos, features, gpos.size()), glyphs);
        if (font.lookupIndices(false, scripts, "kern").length == 0 && !features.isDisabled("kern")) {
            for (int i = 0; i + 1 < glyphs.size(); i++) {
                glyphs.get(i).xAdvance += font.legacyKerning(glyphs.get(i).id, glyphs.get(i + 1).id);
            }
        }
        for (OpenTypeLayoutEngine.Glyph glyph : glyphs) {
            if (font.isMark(glyph.id)) {
                glyph.xAdvance = 0;
            }
        }
        List<OpenTypeLayoutEngine.Glyph> visual = new ArrayList<>(glyphs);
        if (dir == Direction.RTL) {
            Collections.reverse(visual);
        }
        int[] pen = new int[glyphs.size()];
        int x = 0;
        for (OpenTypeLayoutEngine.Glyph glyph : visual) {
            pen[glyphs.indexOf(glyph)] = x;
            x += glyph.xAdvance;
        }
        // Kursive Höhenketten zeigen in beide Richtungen, Verankerungen immer nach vorn.
        int[] height = new int[glyphs.size()];
        for (int i = 0; i < glyphs.size(); i++) {
            int y = 0;
            for (int g = i, steps = 0; g >= 0 && steps <= glyphs.size(); g = glyphs.get(g).cursiveParent, steps++) {
                y += glyphs.get(g).yOffset;
            }
            height[i] = y;
        }
        int[] xOffsets = new int[glyphs.size()];
        for (int i = 0; i < glyphs.size(); i++) {
            OpenTypeLayoutEngine.Glyph glyph = glyphs.get(i);
            int base = glyph.attachedTo;
            if (base < 0) {
                xOffsets[i] = glyph.xOffset;
            } else {
                xOffsets[i] = pen[base] + xOffsets[base] + glyph.anchorDx - pen[i];
                height[i] = height[base] + glyph.anchorDy;
            }
        }
        List<ShapedGlyph> shaped = new ArrayList<>(visual.size());
        for (OpenTypeLayoutEngine.Glyph glyph : visual) {
            int i = glyphs.indexOf(glyph);
            shaped.add(new ShapedGlyph(glyph.id, glyph.cluster, glyph.xAdvance, 0, xOffsets[i], height[i]));
        }
        return new ShapedRun(shaped, scriptTag, dir);
    }

    /** Wie HarfBuzz steht Schadda vor den Vokalzeichen, sonst gilt die Unicode-Kombinationsklasse. */
    private static void orderHarakat(List<Info> buffer) {
        for (int i = 1; i < buffer.size(); i++) {
            for (int j = i; j > 0 && harakaRank(buffer.get(j).codepoint) >= 0
                    && harakaRank(buffer.get(j - 1).codepoint) > harakaRank(buffer.get(j).codepoint); j--) {
                Collections.swap(buffer, j, j - 1);
            }
        }
    }

    private static int harakaRank(int cp) {
        if (cp == 0x0651) {
            return 0;
        }
        return cp >= 0x064B && cp <= 0x0652 ? cp - 0x064A : -1;
    }

    // ------------------------------------------------------------------ Mongolisch und Khmer

    /** Mongolische Buchstaben verbinden beidseitig; der Vokaltrenner {@code U+180E} trennt das Wort. */
    private static void assignMongolianForms(List<Info> buffer) {
        for (int i = 0; i < buffer.size(); i++) {
            if (!isMongolianLetter(buffer.get(i).codepoint)) {
                continue;
            }
            boolean prev = joinsMongolian(buffer, i, -1);
            boolean next = joinsMongolian(buffer, i, 1);
            buffer.get(i).form = prev ? next ? "medi" : "fina" : next ? "init" : "isol";
        }
    }

    private static boolean joinsMongolian(List<Info> buffer, int from, int step) {
        for (int i = from + step; i >= 0 && i < buffer.size(); i += step) {
            int cp = buffer.get(i).codepoint;
            // Variantenwähler und Marks unterbrechen die Verbindung nicht.
            if (Character.getType(cp) != Character.NON_SPACING_MARK && cp != ZWJ && cp != 0x180F) {
                return isMongolianLetter(cp) || cp == ZWJ;
            }
        }
        return false;
    }

    private static boolean isMongolianLetter(int cp) {
        return cp >= 0x1820 && cp <= 0x1878 || cp >= 0x1887 && cp <= 0x18A8 || cp == 0x18AA;
    }

    /**
     * Khmer schreibt einige Zeichen vor den Grundkonsonanten, die im Text dahinter stehen: die Vokale
     * {@code U+17C1}–{@code U+17C3} und das tiefgestellte Ro. Zusammengesetzte Vokale bekommen ihren linken Teil
     * {@code U+17C1} vorangestellt.
     */
    private static void reorderKhmer(List<Info> buffer) {
        int base = 0;
        for (int i = 0; i < buffer.size(); i++) {
            int cp = buffer.get(i).codepoint;
            boolean subscript = i > 0 && buffer.get(i - 1).codepoint == KHMER_COENG;
            if (cp >= 0x1780 && cp <= 0x17B3 && !subscript) {
                base = i;
            } else if (cp == KHMER_COENG && i + 1 < buffer.size() && buffer.get(i + 1).codepoint == KHMER_RO) {
                Info coeng = buffer.remove(i);
                Info ro = buffer.remove(i);
                coeng.cluster = buffer.get(base).cluster;
                ro.cluster = coeng.cluster;
                coeng.form = "pref";
                ro.form = "pref";
                buffer.add(base, ro);
                buffer.add(base, coeng);
                base += 2;
                i++;
            } else if (cp >= 0x17C1 && cp <= 0x17C3) {
                buffer.add(base, buffer.remove(i));
                base++;
            } else if (cp == 0x17BE || cp == 0x17BF || cp == 0x17C0 || cp == 0x17C4 || cp == 0x17C5) {
                buffer.add(base, new Info(0x17C1, buffer.get(base).cluster));
                base++;
                i++;
            }
        }
    }

    // ------------------------------------------------------------------ Devanagari

    private static boolean isDevaConsonant(int cp) {
        return cp >= 0x0915 && cp <= 0x0939 || cp >= 0x0958 && cp <= 0x095F || cp >= 0x0978 && cp <= 0x097F;
    }

    private static boolean isDevaIndependentVowel(int cp) {
        return cp >= 0x0904 && cp <= 0x0914 || cp == 0x0960 || cp == 0x0961 || cp >= 0x0972 && cp <= 0x0977;
    }

    private static boolean isDevaMatra(int cp) {
        return cp == 0x093A || cp == 0x093B || cp >= 0x093E && cp <= 0x094C || cp == 0x094E || cp == 0x094F
                || cp >= 0x0955 && cp <= 0x0957 || cp == 0x0962 || cp == 0x0963;
    }

    private static boolean isDevaSyllableMark(int cp) {
        return cp >= 0x0900 && cp <= 0x0903 || cp >= 0x0951 && cp <= 0x0954;
    }

    private static void prepareIndic(List<Info> buffer) {
        int n = buffer.size();
        int i = 0;
        int syllable = 0;
        while (i < n) {
            int start = i;
            int cp = buffer.get(i).codepoint;
            boolean consonantSyllable = isDevaConsonant(cp);
            if (consonantSyllable) {
                while (true) {
                    i++;
                    if (i < n && buffer.get(i).codepoint == DEVA_NUKTA) {
                        i++;
                    }
                    int afterHalant = i + 1;
                    if (i < n && buffer.get(i).codepoint == DEVA_HALANT) {
                        if (afterHalant < n && (buffer.get(afterHalant).codepoint == ZWJ
                                || buffer.get(afterHalant).codepoint == ZWNJ)) {
                            afterHalant++;
                        }
                        if (afterHalant < n && isDevaConsonant(buffer.get(afterHalant).codepoint)) {
                            i = afterHalant;
                            continue;
                        }
                        i++;
                    }
                    break;
                }
            } else if (isDevaIndependentVowel(cp)) {
                i++;
                if (i < n && buffer.get(i).codepoint == DEVA_NUKTA) {
                    i++;
                }
            } else {
                i++;
            }
            while (i < n && isDevaMatra(buffer.get(i).codepoint)) {
                i++;
            }
            while (i < n && (isDevaSyllableMark(buffer.get(i).codepoint) || buffer.get(i).codepoint == ZWJ
                    || buffer.get(i).codepoint == ZWNJ)) {
                i++;
            }
            int end = i;
            for (int k = start; k < end; k++) {
                buffer.get(k).syllable = syllable;
                buffer.get(k).cluster = buffer.get(start).cluster;
            }
            if (consonantSyllable) {
                initialIndicReordering(buffer, start, end);
            }
            syllable++;
        }
    }

    private static void initialIndicReordering(List<Info> buffer, int start, int end) {
        int consonantStart = start;
        if (end - start >= 3 && buffer.get(start).codepoint == DEVA_RA
                && buffer.get(start + 1).codepoint == DEVA_HALANT
                && isDevaConsonant(buffer.get(start + 2).codepoint)) {
            buffer.get(start).rephCandidate = true;
            buffer.get(start + 1).rephCandidate = true;
            consonantStart = start + 2;
        }
        for (int k = consonantStart; k + 2 < end; k++) {
            if (isDevaConsonant(buffer.get(k).codepoint) && buffer.get(k + 1).codepoint == DEVA_HALANT
                    && isDevaConsonant(buffer.get(k + 2).codepoint)) {
                buffer.get(k).halfCandidate = true;
                buffer.get(k + 1).halfCandidate = true;
            }
        }
        for (int k = consonantStart; k < end; k++) {
            if (buffer.get(k).codepoint == DEVA_PRE_BASE_MATRA) {
                Info matra = buffer.remove(k);
                buffer.add(consonantStart, matra);
            }
        }
    }

    private static void finalIndicReordering(List<Info> buffer) {
        int i = 0;
        while (i < buffer.size()) {
            int syllable = buffer.get(i).syllable;
            int end = i;
            while (end < buffer.size() && buffer.get(end).syllable == syllable) {
                end++;
            }
            int rephIndex = -1;
            for (int k = i; k < end; k++) {
                if (buffer.get(k).reph) {
                    rephIndex = k;
                    break;
                }
            }
            if (rephIndex >= 0) {
                Info reph = buffer.remove(rephIndex);
                end--;
                int insert = i;
                for (int k = i; k < end; k++) {
                    int cp = buffer.get(k).codepoint;
                    if (!isDevaMatra(cp) && !isDevaSyllableMark(cp) || cp == DEVA_PRE_BASE_MATRA && k == i) {
                        insert = k + 1;
                    }
                }
                buffer.add(insert, reph);
                end++;
            }
            i = end;
        }
    }

    // ------------------------------------------------------------------ GSUB

    private void applyGsubFeatures(List<Info> buffer, List<String> scriptTags, List<String> features) {
        for (String feature : features) {
            for (int index : font.lookupIndices(true, scriptTags, feature)) {
                OpenTypeFontFile.Lookup lookup = font.gsubLookups().get(index);
                if (lookup instanceof OpenTypeFontFile.SingleSubstLookup single) {
                    for (Info info : buffer) {
                        if (applies(info, feature) && !skippedByFlag(info, single.flag())) {
                            Integer replacement = single.mapping().get(info.glyph);
                            if (replacement != null) {
                                info.glyph = replacement;
                            }
                        }
                    }
                } else if (lookup instanceof OpenTypeFontFile.LigatureSubstLookup ligature) {
                    applyLigatures(buffer, ligature, feature);
                }
            }
        }
    }

    private static boolean applies(Info info, String feature) {
        return switch (feature) {
            case "isol", "fina", "medi", "init" -> feature.equals(info.form);
            case "rphf" -> info.rephCandidate;
            case "half" -> info.halfCandidate;
            default -> true;
        };
    }

    private boolean skippedByFlag(Info info, int flag) {
        return (flag & OpenTypeFontFile.LOOKUP_FLAG_IGNORE_MARKS) != 0 && font.isMark(info.glyph);
    }

    private void applyLigatures(List<Info> buffer, OpenTypeFontFile.LigatureSubstLookup lookup, String feature) {
        int i = 0;
        while (i < buffer.size()) {
            Info first = buffer.get(i);
            List<OpenTypeFontFile.Ligature> candidates = applies(first, feature) && !skippedByFlag(first, lookup.flag())
                    ? lookup.byFirst().get(first.glyph) : null;
            if (candidates != null) {
                for (OpenTypeFontFile.Ligature lig : candidates) {
                    List<Integer> positions = matchLigature(buffer, i, lig, lookup.flag(), feature);
                    if (positions != null) {
                        Info result = first.copyAs(lig.ligatureGlyph());
                        int cluster = first.cluster;
                        for (int p : positions) {
                            cluster = Math.min(cluster, buffer.get(p).cluster);
                        }
                        result.cluster = cluster;
                        result.reph = "rphf".equals(feature);
                        for (int k = positions.size() - 1; k >= 1; k--) {
                            buffer.remove((int) positions.get(k));
                        }
                        buffer.set(i, result);
                        break;
                    }
                }
            }
            i++;
        }
    }

    private List<Integer> matchLigature(List<Info> buffer, int start, OpenTypeFontFile.Ligature lig, int flag,
                                        String feature) {
        List<Integer> positions = new ArrayList<>();
        positions.add(start);
        int pos = start;
        for (int c = 1; c < lig.components().size(); c++) {
            pos++;
            while (pos < buffer.size() && skippedByFlag(buffer.get(pos), flag)) {
                pos++;
            }
            if (pos >= buffer.size()) {
                return null;
            }
            Info info = buffer.get(pos);
            if (info.glyph != lig.components().get(c) || !applies(info, feature)
                    || info.syllable != buffer.get(start).syllable) {
                return null;
            }
            positions.add(pos);
        }
        return positions;
    }

    // ------------------------------------------------------------------ GPOS

    private void applyPairPos(List<Info> buffer, OpenTypeFontFile.PairPosLookup lookup) {
        for (int i = 0; i < buffer.size(); i++) {
            Info left = buffer.get(i);
            if (skippedByFlag(left, lookup.flag())) {
                continue;
            }
            int j = i + 1;
            while (j < buffer.size() && skippedByFlag(buffer.get(j), lookup.flag())) {
                j++;
            }
            if (j >= buffer.size()) {
                break;
            }
            Integer adjust = lookup.adjustment(left.glyph, buffer.get(j).glyph);
            if (adjust != null) {
                left.advance += adjust;
            }
        }
    }

    private void applyLegacyKerning(List<Info> buffer) {
        for (int i = 0; i + 1 < buffer.size(); i++) {
            buffer.get(i).advance += font.legacyKerning(buffer.get(i).glyph, buffer.get(i + 1).glyph);
        }
    }

    private void applyMarkAttachment(List<Info> buffer, OpenTypeFontFile.MarkAttachmentLookup lookup) {
        for (int i = 1; i < buffer.size(); i++) {
            Info mark = buffer.get(i);
            OpenTypeFontFile.MarkRecord record = lookup.marks().get(mark.glyph);
            if (record == null || mark.attachedTo >= 0) {
                continue;
            }
            int j = i - 1;
            if (lookup.type() == 4) {
                while (j >= 0 && font.isMark(buffer.get(j).glyph)) {
                    j--;
                }
            }
            if (j < 0) {
                continue;
            }
            List<OpenTypeFontFile.Anchor> anchors = lookup.bases().get(buffer.get(j).glyph);
            if (anchors == null || record.markClass() >= anchors.size() || anchors.get(record.markClass()) == null) {
                continue;
            }
            OpenTypeFontFile.Anchor baseAnchor = anchors.get(record.markClass());
            mark.attachedTo = j;
            mark.anchorDx = baseAnchor.x() - record.anchor().x();
            mark.anchorDy = baseAnchor.y() - record.anchor().y();
        }
    }

    private static void resolveMarkOffsets(List<Info> logical, List<Info> visual) {
        int[] pen = new int[visual.size()];
        int x = 0;
        for (int v = 0; v < visual.size(); v++) {
            pen[v] = x;
            x += visual.get(v).advance;
        }
        for (Info info : logical) {
            if (info.attachedTo < 0) {
                continue;
            }
            Info base = logical.get(info.attachedTo);
            int markPen = pen[visual.indexOf(info)];
            int basePen = pen[visual.indexOf(base)];
            info.xOffset = basePen + base.xOffset + info.anchorDx - markPen;
            info.yOffset = base.yOffset + info.anchorDy;
        }
    }
}

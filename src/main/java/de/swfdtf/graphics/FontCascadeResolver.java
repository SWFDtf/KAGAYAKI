package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Font-Fallback-Kaskade pro Script-Block ({@code #2636}): löst fehlende Glyphen <em>innerhalb eines Satzes</em>
 * auf Cluster-Ebene über eine gewichtete Kette {@code Primary → CJK → Arabic → Emoji → LastResort} auf.
 *
 * <p>Ablauf von {@link #layout(String, float)}:</p>
 * <ol>
 *   <li>Zerlegung in Grapheme-Cluster (Basis + Kombinationszeichen, ZWJ-Sequenzen, Variationsselektoren,
 *       Emoji-Modifikatoren, Regional-Indicator-Paare, Keycaps); ein Cluster wird nie auf zwei Schriften
 *       verteilt.</li>
 *   <li>Je Cluster wird die Schrift mit der höchsten Punktzahl gewählt, die <em>alle</em> relevanten Codepoints
 *       abdeckt: {@code Punktzahl = Gewicht × Affinität(Rolle, Script-Block)}. So bevorzugt ein Han-Zeichen die
 *       CJK-Schrift selbst dann, wenn die Primärschrift es zufällig auch enthält. Findet keine Schrift alle
 *       Zeichen, entscheidet die {@link Role#LAST_RESORT}-Schrift (Glyphe 0).</li>
 *   <li>Benachbarte Cluster derselben Schrift und Bidi-Ebene bilden einen Lauf, der mit {@link OpenTypeShaper}
 *       geformt wird (Arabisch RTL); die Läufe werden per {@link UnicodeBidiAlgorithm} visuell geordnet.</li>
 *   <li>Alle Glyphen sitzen auf <em>einer</em> gemeinsamen Grundlinie ({@code y = 0}); Ascent/Descent der Zeile sind
 *       das Maximum der benutzten Schriften, die Größe wird je Schrift über {@code unitsPerEm} und
 *       {@link FontSlot#sizeScale()} normiert.</li>
 * </ol>
 */
public final class FontCascadeResolver {

    /** Rolle einer Schrift in der Kaskade. */
    public enum Role {
        /** Hauptschrift (Latein/Standard). */
        PRIMARY,
        /** Han, Kana, Hangul und CJK-Satzzeichen. */
        CJK,
        /** Arabische Schrift. */
        ARABIC,
        /** Farb- oder Monochrom-Emoji. */
        EMOJI,
        /** Letzte Instanz, liefert {@code .notdef} (Glyphe 0), wenn niemand das Zeichen kennt. */
        LAST_RESORT
    }

    /**
     * Eintrag der Kaskade.
     *
     * @param role      Rolle der Schrift
     * @param name      Anzeigename (Diagnose)
     * @param font      geparste Schrift
     * @param weight    Gewicht &gt; 0 (höher = bevorzugt, bei gleicher Affinität)
     * @param sizeScale Optische Größenkorrektur (1,0 = keine); Emoji-Schriften werden damit angeglichen
     */
    public record FontSlot(Role role, String name, OpenTypeFontFile font, double weight, double sizeScale) {
        /**
         * Validiert den Eintrag.
         *
         * @param role      Rolle
         * @param name      Name
         * @param font      Schrift
         * @param weight    Gewicht
         * @param sizeScale Größenkorrektur
         */
        public FontSlot {
            Objects.requireNonNull(role, "role");
            Objects.requireNonNull(name, "name");
            Objects.requireNonNull(font, "font");
            if (weight <= 0 || sizeScale <= 0) {
                throw new IllegalArgumentException("weight und sizeScale müssen positiv sein");
            }
        }

        /**
         * Erzeugt einen Eintrag mit Gewicht 1 und ohne Größenkorrektur.
         *
         * @param role Rolle
         * @param name Name
         * @param font Schrift
         * @return Eintrag
         */
        public static FontSlot of(Role role, String name, OpenTypeFontFile font) {
            return new FontSlot(role, name, font, 1.0, 1.0);
        }
    }

    /**
     * Zusammenhängender Textabschnitt, der von genau einer Schrift gesetzt wird.
     *
     * @param slotIndex Index in der Kette
     * @param start     erster UTF-16-Index
     * @param end       UTF-16-Index hinter dem letzten Zeichen
     */
    public record Segment(int slotIndex, int start, int end) {
    }

    /**
     * Positionierte Glyphe.
     *
     * @param slotIndex Index der Schrift in der Kette
     * @param role      Rolle dieser Schrift
     * @param glyphId   Glyph-ID in dieser Schrift (0 = {@code .notdef})
     * @param cluster   UTF-16-Index des Ursprungs im Eingabetext
     * @param x         linke Pen-Position in Pixeln
     * @param y         vertikaler Versatz zur Grundlinie in Pixeln (nach oben positiv, 0 = auf der Grundlinie)
     * @param advance   Vorschub in Pixeln
     */
    public record PositionedGlyph(int slotIndex, Role role, int glyphId, int cluster, float x, float y,
                                  float advance) {
    }

    /**
     * Ergebnis eines Satzlayouts.
     *
     * @param glyphs   Glyphen in visueller Reihenfolge (links nach rechts)
     * @param segments Segmente in logischer Reihenfolge
     * @param width    Gesamtbreite in Pixeln
     * @param ascent   Aufstieg über der gemeinsamen Grundlinie in Pixeln (Maximum aller benutzten Schriften)
     * @param descent  Abstieg unter der Grundlinie in Pixeln (positiv)
     */
    public record Layout(List<PositionedGlyph> glyphs, List<Segment> segments, float width, float ascent,
                         float descent) {
        /**
         * Kopiert die Listen.
         *
         * @param glyphs   Glyphen
         * @param segments Segmente
         * @param width    Breite
         * @param ascent   Aufstieg
         * @param descent  Abstieg
         */
        public Layout {
            glyphs = List.copyOf(glyphs);
            segments = List.copyOf(segments);
        }

        /**
         * Gibt an, ob mindestens eine Glyphe {@code .notdef} ist.
         *
         * @return {@code true}, wenn Zeichen unaufgelöst blieben
         */
        public boolean hasMissingGlyphs() {
            return glyphs.stream().anyMatch(g -> g.glyphId() == 0);
        }
    }

    private enum ScriptClass { EMOJI, CJK, ARABIC, OTHER }

    private final List<FontSlot> chain;
    private final int lastResort;

    /**
     * Erzeugt einen Resolver aus einer Kaskade.
     *
     * @param chain Schriften in Kettenreihenfolge (gleiche Punktzahl: früher gewinnt); darf höchstens eine
     *              {@link Role#LAST_RESORT} enthalten
     * @throws IllegalArgumentException wenn die Kette leer ist
     */
    public FontCascadeResolver(List<FontSlot> chain) {
        if (chain.isEmpty()) {
            throw new IllegalArgumentException("Kaskade ist leer");
        }
        this.chain = List.copyOf(chain);
        int resort = -1;
        for (int i = 0; i < this.chain.size(); i++) {
            if (this.chain.get(i).role() == Role.LAST_RESORT) {
                resort = i;
            }
        }
        this.lastResort = resort >= 0 ? resort : 0;
    }

    /**
     * Liefert die Kette.
     *
     * @return unveränderliche Liste
     */
    public List<FontSlot> chain() {
        return chain;
    }

    // ------------------------------------------------------------------ Cluster

    /**
     * Zerlegt einen Text in Grapheme-Cluster.
     *
     * @param text Eingabetext
     * @return Startindizes (UTF-16) der Cluster in aufsteigender Folge
     */
    public static int[] clusterStarts(String text) {
        List<Integer> starts = new ArrayList<>();
        int i = 0;
        while (i < text.length()) {
            starts.add(i);
            int cp = text.codePointAt(i);
            i += Character.charCount(cp);
            if (isRegionalIndicator(cp) && i < text.length() && isRegionalIndicator(text.codePointAt(i))) {
                i += Character.charCount(text.codePointAt(i));
            }
            while (i < text.length()) {
                int next = text.codePointAt(i);
                if (extendsCluster(next)) {
                    i += Character.charCount(next);
                } else if (next == 0x200D && i + 1 < text.length()) {
                    i += 1;
                    int joined = text.codePointAt(i);
                    i += Character.charCount(joined);
                } else {
                    break;
                }
            }
        }
        return starts.stream().mapToInt(Integer::intValue).toArray();
    }

    private static boolean isRegionalIndicator(int cp) {
        return cp >= 0x1F1E6 && cp <= 0x1F1FF;
    }

    private static boolean extendsCluster(int cp) {
        int type = Character.getType(cp);
        return type == Character.NON_SPACING_MARK || type == Character.ENCLOSING_MARK
                || type == Character.COMBINING_SPACING_MARK || cp >= 0xFE00 && cp <= 0xFE0F
                || cp >= 0x1F3FB && cp <= 0x1F3FF || cp >= 0xE0020 && cp <= 0xE007F || cp == 0x200C;
    }

    private static boolean isIgnorable(int cp) {
        return cp == 0x200D || cp == 0x200C || cp == 0x200B || cp >= 0xFE00 && cp <= 0xFE0F
                || cp >= 0xE0100 && cp <= 0xE01EF || cp >= 0xE0020 && cp <= 0xE007F;
    }

    private static ScriptClass classify(int[] codepoints) {
        for (int cp : codepoints) {
            if (isIgnorable(cp)) {
                continue;
            }
            if (Character.isEmojiPresentation(cp) || Character.isExtendedPictographic(cp) && cp > 0xFF
                    || isRegionalIndicator(cp)) {
                return ScriptClass.EMOJI;
            }
            Character.UnicodeScript script = Character.UnicodeScript.of(cp);
            switch (script) {
                case HAN, HIRAGANA, KATAKANA, HANGUL, BOPOMOFO:
                    return ScriptClass.CJK;
                case ARABIC:
                    return ScriptClass.ARABIC;
                default:
                    break;
            }
            if (cp >= 0x3000 && cp <= 0x303F || cp >= 0xFF00 && cp <= 0xFFEF) {
                return ScriptClass.CJK;
            }
            if (Character.getType(cp) == Character.NON_SPACING_MARK) {
                continue;
            }
            return ScriptClass.OTHER;
        }
        return ScriptClass.OTHER;
    }

    private static double affinity(Role role, ScriptClass scriptClass) {
        return switch (role) {
            case LAST_RESORT -> 0.01;
            case PRIMARY -> scriptClass == ScriptClass.OTHER ? 1.0 : 0.5;
            case CJK -> scriptClass == ScriptClass.CJK ? 1.0 : 0.1;
            case ARABIC -> scriptClass == ScriptClass.ARABIC ? 1.0 : 0.1;
            case EMOJI -> scriptClass == ScriptClass.EMOJI ? 1.0 : 0.1;
        };
    }

    /**
     * Wählt die Schrift für einen Cluster.
     *
     * @param codepoints Codepoints des Clusters
     * @return Index in der Kette (die {@link Role#LAST_RESORT}-Schrift, wenn niemand alles abdeckt)
     */
    public int resolveCluster(int[] codepoints) {
        ScriptClass scriptClass = classify(codepoints);
        int best = -1;
        double bestScore = 0;
        for (int i = 0; i < chain.size(); i++) {
            FontSlot slot = chain.get(i);
            if (slot.role() == Role.LAST_RESORT || !covers(slot.font(), codepoints)) {
                continue;
            }
            double score = slot.weight() * affinity(slot.role(), scriptClass);
            if (score > bestScore) {
                bestScore = score;
                best = i;
            }
        }
        return best >= 0 ? best : lastResort;
    }

    private static boolean covers(OpenTypeFontFile font, int[] codepoints) {
        for (int cp : codepoints) {
            if (!isIgnorable(cp) && font.glyphForCodepoint(cp) == 0) {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ Layout

    /**
     * Zerlegt den Text in Segmente je Schrift (logische Reihenfolge, ohne Bidi-Aufteilung).
     *
     * @param text Eingabetext
     * @return Segmente, die den Text lückenlos abdecken
     */
    public List<Segment> segment(String text) {
        Objects.requireNonNull(text, "text");
        List<Segment> out = new ArrayList<>();
        int[] starts = clusterStarts(text);
        int runStart = 0;
        int runSlot = -1;
        for (int c = 0; c < starts.length; c++) {
            int from = starts[c];
            int to = c + 1 < starts.length ? starts[c + 1] : text.length();
            int slot = resolveCluster(text.substring(from, to).codePoints().toArray());
            if (runSlot >= 0 && slot != runSlot) {
                out.add(new Segment(runSlot, runStart, from));
                runStart = from;
            }
            runSlot = slot;
        }
        if (runSlot >= 0) {
            out.add(new Segment(runSlot, runStart, text.length()));
        }
        return out;
    }

    /**
     * Setzt einen Text in einer Zeile mit gemeinsamer Grundlinie.
     *
     * @param text      Eingabetext
     * @param pixelSize Schriftgröße in Pixeln (Em-Höhe der Primärschrift)
     * @return positionierte Glyphen in visueller Reihenfolge samt Zeilenmetrik
     */
    public Layout layout(String text, float pixelSize) {
        Objects.requireNonNull(text, "text");
        if (pixelSize <= 0f) {
            throw new IllegalArgumentException("pixelSize <= 0");
        }
        List<Segment> segments = segment(text);
        int[] levels = text.isEmpty() ? new int[0] : UnicodeBidiAlgorithm.resolve(text,
                UnicodeBidiAlgorithm.DIRECTION_LTR).levels();
        List<int[]> runs = new ArrayList<>();
        for (Segment segment : segments) {
            int start = segment.start();
            for (int i = segment.start() + 1; i <= segment.end(); i++) {
                if (i == segment.end() || levels[i] != levels[start] && !Character.isLowSurrogate(text.charAt(i))) {
                    runs.add(new int[] {segment.slotIndex(), start, i, levels[start]});
                    start = i;
                }
            }
        }
        int[] runLevels = runs.stream().mapToInt(r -> r[3]).toArray();
        int[] order = runs.isEmpty() ? new int[0] : UnicodeBidiAlgorithm.reorderLine(runLevels);
        List<PositionedGlyph> glyphs = new ArrayList<>();
        float pen = 0f;
        float ascent = 0f;
        float descent = 0f;
        for (int runIndex : order) {
            int[] run = runs.get(runIndex);
            FontSlot slot = chain.get(run[0]);
            OpenTypeFontFile font = slot.font();
            float scale = (float) (pixelSize * slot.sizeScale() / font.unitsPerEm());
            ascent = Math.max(ascent, font.ascender() * scale);
            descent = Math.max(descent, Math.abs(font.descender()) * scale);
            TextShaper.Direction direction = (run[3] & 1) == 1 ? TextShaper.Direction.RTL : TextShaper.Direction.LTR;
            TextShaper.ShapedRun shaped = new OpenTypeShaper(font).shape(text.substring(run[1], run[2]), null,
                    direction);
            for (TextShaper.ShapedGlyph g : shaped.glyphs()) {
                float advance = g.xAdvance() * scale;
                glyphs.add(new PositionedGlyph(run[0], slot.role(), g.glyphId(), run[1] + g.cluster(),
                        pen + g.xOffset() * scale, g.yOffset() * scale, advance));
                pen += advance;
            }
        }
        return new Layout(glyphs, segments, pen, ascent, descent);
    }
}

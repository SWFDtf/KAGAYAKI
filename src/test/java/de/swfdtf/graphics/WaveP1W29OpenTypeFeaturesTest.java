package de.swfdtf.graphics;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Welle P1-29, Ziel {@code #2649}: OpenType-Feature-Tag-Steuerung ({@link FontFeatureSet}). Das Shaping-Ergebnis
 * ({@link TextShaper.ShapedRun}) unterscheidet {@code tnum} (konstante Ziffern-Advances) messbar von {@code pnum}
 * (proportionale Advances); {@code smcp}, {@code onum}, {@code frac}, {@code liga}/{@code dlig} lassen sich per
 * Menge oder Inline-Tag {@code {ot=...}} schalten.
 */
class WaveP1W29OpenTypeFeaturesTest {

    private static final Map<String, Integer> G = new HashMap<>();
    private static final Map<String, Integer> ADV = new HashMap<>();
    private static OpenTypeShaper proportional;
    private static OpenTypeShaper tabularDefault;

    @BeforeAll
    static void buildFonts() {
        proportional = new OpenTypeShaper(OpenTypeFontFile.parse(build(false)));
        tabularDefault = new OpenTypeShaper(OpenTypeFontFile.parse(build(true)));
    }

    private static byte[] build(boolean tabularDigitsByDefault) {
        G.clear();
        ADV.clear();
        OpenTypeFontBuilder b = new OpenTypeFontBuilder("KagayakiFeatureTest", 1000, 800, -200);
        int[] propWidth = {560, 300, 520, 540};
        for (int d = 0; d < 4; d++) {
            glyph(b, "d" + d, tabularDigitsByDefault ? 540 : propWidth[d], '0' + d);
            glyph(b, "d" + d + ".tf", 540, -1);
            glyph(b, "d" + d + ".pf", propWidth[d], -1);
            glyph(b, "d" + d + ".os", 500, -1);
            glyph(b, "d" + d + ".numr", 330, -1);
        }
        glyph(b, "a", 500, 'a');
        glyph(b, "b", 520, 'b');
        glyph(b, "a.sc", 430, -1);
        glyph(b, "b.sc", 450, -1);
        glyph(b, "f", 300, 'f');
        glyph(b, "i", 250, 'i');
        glyph(b, "s", 400, 's');
        glyph(b, "t", 330, 't');
        glyph(b, "f_i", 520, -1);
        glyph(b, "s_t", 640, -1);
        glyph(b, "slash", 350, '/');
        glyph(b, "fracslash", 200, -1);
        glyph(b, "A", 650, 'A');
        glyph(b, "V", 640, 'V');
        for (int d = 0; d < 4; d++) {
            b.addSingleSubstitution("latn", "tnum", G.get("d" + d), G.get("d" + d + ".tf"));
            b.addSingleSubstitution("latn", "pnum", G.get("d" + d), G.get("d" + d + ".pf"));
            b.addSingleSubstitution("latn", "onum", G.get("d" + d), G.get("d" + d + ".os"));
            b.addSingleSubstitution("latn", "frac", G.get("d" + d), G.get("d" + d + ".numr"));
        }
        b.addSingleSubstitution("latn", "frac", G.get("slash"), G.get("fracslash"));
        b.addSingleSubstitution("latn", "smcp", G.get("a"), G.get("a.sc"));
        b.addSingleSubstitution("latn", "smcp", G.get("b"), G.get("b.sc"));
        b.addLigature("latn", "liga", G.get("f_i"), G.get("f"), G.get("i"));
        b.addLigature("latn", "dlig", G.get("s_t"), G.get("s"), G.get("t"));
        b.addPairAdjustment("latn", "kern", G.get("A"), G.get("V"), -80);
        return b.build();
    }

    private static void glyph(OpenTypeFontBuilder b, String name, int advance, int codepoint) {
        int id = b.addGlyph(name, advance, List.of(OpenTypeFontBuilder.rectangle(50, 0, advance - 50, 600)));
        if (codepoint >= 0) {
            b.mapCodepoint(codepoint, id);
        }
        G.put(name, id);
        ADV.put(name, advance);
    }

    private static List<Integer> advances(TextShaper.ShapedRun run) {
        return run.glyphs().stream().map(TextShaper.ShapedGlyph::xAdvance).collect(Collectors.toList());
    }

    @Test
    void tnumHasConstantDigitAdvancesWhilePnumIsProportional() {
        String digits = "0123";
        TextShaper.ShapedRun defaults = proportional.shape(digits, "latn", TextShaper.Direction.LTR);
        TextShaper.ShapedRun tnum = proportional.shape(digits, "latn", TextShaper.Direction.LTR,
                FontFeatureSet.parse("tnum"));
        Set<Integer> defaultSet = Set.copyOf(advances(defaults));
        Set<Integer> tnumSet = Set.copyOf(advances(tnum));
        assertTrue(defaultSet.size() > 1, "Standardziffern sind proportional: " + advances(defaults));
        assertEquals(Set.of(540), tnumSet, "tnum: konstante Advances");

        TextShaper.ShapedRun tabularFont = tabularDefault.shape(digits, "latn", TextShaper.Direction.LTR);
        TextShaper.ShapedRun pnum = tabularDefault.shape(digits, "latn", TextShaper.Direction.LTR,
                FontFeatureSet.parse("pnum"));
        assertEquals(Set.of(540), Set.copyOf(advances(tabularFont)));
        assertEquals(List.of(560, 300, 520, 540), advances(pnum), "pnum: proportionale Advances");
        assertNotEquals(advances(tabularFont), advances(pnum));
        assertEquals(4 * 540, tnum.totalAdvance());
        assertEquals(560 + 300 + 520 + 540, pnum.totalAdvance());
    }

    @Test
    void smallCapsOldstyleFiguresAndFractionsSubstituteGlyphs() {
        TextShaper.ShapedRun base = proportional.shape("ab", "latn", TextShaper.Direction.LTR);
        TextShaper.ShapedRun smcp = proportional.shape("ab", "latn", TextShaper.Direction.LTR,
                FontFeatureSet.of("smcp"));
        assertArrayEquals(new int[] {G.get("a"), G.get("b")}, base.glyphIds());
        assertArrayEquals(new int[] {G.get("a.sc"), G.get("b.sc")}, smcp.glyphIds());

        TextShaper.ShapedRun onum = proportional.shape("12", "latn", TextShaper.Direction.LTR,
                FontFeatureSet.of("onum"));
        assertArrayEquals(new int[] {G.get("d1.os"), G.get("d2.os")}, onum.glyphIds());

        TextShaper.ShapedRun frac = proportional.shape("1/2", "latn", TextShaper.Direction.LTR,
                FontFeatureSet.of("frac"));
        assertArrayEquals(new int[] {G.get("d1.numr"), G.get("fracslash"), G.get("d2.numr")}, frac.glyphIds());
    }

    @Test
    void ligaturesCanBeSwitchedPerFeatureSet() {
        TextShaper.ShapedRun liga = proportional.shape("fi", "latn", TextShaper.Direction.LTR);
        assertArrayEquals(new int[] {G.get("f_i")}, liga.glyphIds(), "liga ist Standard");
        TextShaper.ShapedRun noLiga = proportional.shape("fi", "latn", TextShaper.Direction.LTR,
                FontFeatureSet.parse("-liga"));
        assertArrayEquals(new int[] {G.get("f"), G.get("i")}, noLiga.glyphIds());

        TextShaper.ShapedRun noDlig = proportional.shape("st", "latn", TextShaper.Direction.LTR);
        assertArrayEquals(new int[] {G.get("s"), G.get("t")}, noDlig.glyphIds(), "dlig ist Standard aus");
        TextShaper.ShapedRun dlig = proportional.shape("st", "latn", TextShaper.Direction.LTR,
                FontFeatureSet.of("dlig"));
        assertArrayEquals(new int[] {G.get("s_t")}, dlig.glyphIds());
    }

    @Test
    void kerningCanBeDisabled() {
        TextShaper.ShapedRun kerned = proportional.shape("AV", "latn", TextShaper.Direction.LTR);
        TextShaper.ShapedRun plain = proportional.shape("AV", "latn", TextShaper.Direction.LTR,
                FontFeatureSet.parse("-kern"));
        assertEquals(650 - 80, kerned.glyphs().get(0).xAdvance());
        assertEquals(650, plain.glyphs().get(0).xAdvance());
    }

    @Test
    void featureSetParsingAndHarfBuzzFacadeDelegation() {
        FontFeatureSet set = FontFeatureSet.parse(" smcp, +onum ,-liga,tnum=0,bad,toolong,zero=1");
        assertTrue(set.isEnabled("smcp"));
        assertTrue(set.isEnabled("onum"));
        assertTrue(set.isEnabled("zero"));
        assertTrue(set.isDisabled("liga"));
        assertTrue(set.isDisabled("tnum"));
        assertFalse(set.isEnabled("bad"));
        assertEquals(List.of("onum", "smcp", "zero"), set.enabledTags());
        assertEquals(set, FontFeatureSet.parse(set.toSpec()));
        assertTrue(FontFeatureSet.parse(null).isEmpty());

        HarfBuzzTextShaper facade = new HarfBuzzTextShaper(proportional);
        assertArrayEquals(new int[] {G.get("a.sc")},
                facade.shape("a", "latn", TextShaper.Direction.LTR, FontFeatureSet.of("smcp")).glyphIds());
    }

    @Test
    void inlineTagOtSetsFeaturesPerSpanAndReachesTheShaper() {
        TextTagParser.ParsedRichText parsed = TextTagParser.parse("a{ot=smcp,onum}ab 12{/ot}b");
        List<TextTagParser.TextSpan> spans = parsed.spans();
        assertEquals(3, spans.size());
        assertEquals("a", spans.get(0).text());
        assertTrue(spans.get(0).style().featureSet().isEmpty());
        assertEquals("ab 12", spans.get(1).text());
        FontFeatureSet inline = spans.get(1).style().featureSet();
        assertTrue(inline.isEnabled("smcp") && inline.isEnabled("onum"));
        assertTrue(spans.get(2).style().featureSet().isEmpty());

        TextShaper.ShapedRun run = proportional.shape("ab", "latn", TextShaper.Direction.LTR, inline);
        assertArrayEquals(new int[] {G.get("a.sc"), G.get("b.sc")}, run.glyphIds());
        TextShaper.ShapedRun digits = proportional.shape("12", "latn", TextShaper.Direction.LTR, inline);
        assertArrayEquals(new int[] {G.get("d1.os"), G.get("d2.os")}, digits.glyphIds());
    }
}

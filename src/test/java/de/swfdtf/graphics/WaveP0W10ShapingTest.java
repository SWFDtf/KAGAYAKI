package de.swfdtf.graphics;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * P0-Welle 10, Ziel {@code #2622}: OpenType-Shaping-Pipeline. Prüft Cluster-IDs ({@code hb_glyph_info_t.cluster})
 * und GPOS-Offsets/-Vorschübe ({@code hb_glyph_position_t}) für Latein, Arabisch und Devanagari an einer prozedural
 * erzeugten Testschrift mit echten GSUB-/GPOS-/GDEF-Tabellen. Die Erwartungswerte sind nach HarfBuzz-Semantik
 * (Cluster-Level 0, visuelle Ausgabe-Reihenfolge) hergeleitet.
 */
class WaveP0W10ShapingTest {

    private static final int UPEM = 1000;
    private static final Map<String, Integer> G = new HashMap<>();
    private static final Map<String, Integer> ADV = new HashMap<>();
    private static OpenTypeFontFile font;
    private static TextShaper shaper;

    @BeforeAll
    static void buildFont() {
        OpenTypeFontBuilder b = new OpenTypeFontBuilder("KagayakiShapingTest", UPEM, 800, -200);
        // Latein
        glyph(b, "o", 520, 'o');
        glyph(b, "f", 300, 'f');
        glyph(b, "i", 250, 'i');
        glyph(b, "l", 250, 'l');
        glyph(b, "c", 480, 'c');
        glyph(b, "e", 500, 'e');
        glyph(b, "A", 600, 'A');
        glyph(b, "V", 600, 'V');
        glyph(b, "T", 560, 'T');
        glyph(b, "acute", 0, 0x0301);
        glyph(b, "f_f_i", 760, -1);
        glyph(b, "f_i", 520, -1);
        glyph(b, "f_l", 520, -1);
        b.markGlyph(G.get("acute"));
        b.addLigature("latn", "liga", G.get("f_f_i"), G.get("f"), G.get("f"), G.get("i"));
        b.addLigature("latn", "liga", G.get("f_i"), G.get("f"), G.get("i"));
        b.addLigature("latn", "liga", G.get("f_l"), G.get("f"), G.get("l"));
        b.addPairAdjustment("latn", "kern", G.get("A"), G.get("V"), -60);
        b.addPairAdjustment("latn", "kern", G.get("V"), G.get("A"), -50);
        b.addPairAdjustment("latn", "kern", G.get("T"), G.get("o"), -80);
        b.addMarkToBase("latn", "mark", G.get("e"), new OpenTypeFontFile.Anchor(250, 500), G.get("acute"),
                new OpenTypeFontFile.Anchor(100, 0));

        // Arabisch
        glyph(b, "seen", 700, 0x0633);
        glyph(b, "lam", 400, 0x0644);
        glyph(b, "alef", 250, 0x0627);
        glyph(b, "meem", 450, 0x0645);
        glyph(b, "fatha", 0, 0x064E);
        glyph(b, "seen.init", 620, -1);
        glyph(b, "seen.medi", 600, -1);
        glyph(b, "seen.fina", 680, -1);
        glyph(b, "lam.init", 300, -1);
        glyph(b, "lam.medi", 280, -1);
        glyph(b, "lam.fina", 380, -1);
        glyph(b, "alef.fina", 270, -1);
        glyph(b, "meem.init", 420, -1);
        glyph(b, "meem.medi", 400, -1);
        glyph(b, "meem.fina", 460, -1);
        glyph(b, "lam_alef.isol", 500, -1);
        glyph(b, "lam_alef.fina", 520, -1);
        b.markGlyph(G.get("fatha"));
        for (String letter : List.of("seen", "lam", "meem")) {
            b.addSingleSubstitution("arab", "init", G.get(letter), G.get(letter + ".init"));
            b.addSingleSubstitution("arab", "medi", G.get(letter), G.get(letter + ".medi"));
            b.addSingleSubstitution("arab", "fina", G.get(letter), G.get(letter + ".fina"));
        }
        b.addSingleSubstitution("arab", "fina", G.get("alef"), G.get("alef.fina"));
        b.addLigature("arab", "rlig", G.get("lam_alef.isol"), G.get("lam.init"), G.get("alef.fina"));
        b.addLigature("arab", "rlig", G.get("lam_alef.fina"), G.get("lam.medi"), G.get("alef.fina"));
        b.addMarkToBase("arab", "mark", G.get("seen.init"), new OpenTypeFontFile.Anchor(300, 700), G.get("fatha"),
                new OpenTypeFontFile.Anchor(150, 0));
        b.addMarkToBase("arab", "mark", G.get("lam.init"), new OpenTypeFontFile.Anchor(150, 900), G.get("fatha"),
                new OpenTypeFontFile.Anchor(150, 0));

        // Devanagari
        glyph(b, "ka", 500, 0x0915);
        glyph(b, "ssa", 520, 0x0937);
        glyph(b, "ra", 400, 0x0930);
        glyph(b, "halant", 0, 0x094D);
        glyph(b, "i_matra", 240, 0x093F);
        glyph(b, "anusvara", 0, 0x0902);
        glyph(b, "na", 480, 0x0928);
        glyph(b, "ma", 470, 0x092E);
        glyph(b, "sa", 490, 0x0938);
        glyph(b, "ta", 450, 0x0924);
        glyph(b, "e_matra", 0, 0x0947);
        glyph(b, "k_ssa", 640, -1);
        glyph(b, "reph", 0, -1);
        glyph(b, "sa.half", 330, -1);
        for (String mark : List.of("halant", "anusvara", "e_matra", "reph")) {
            b.markGlyph(G.get(mark));
        }
        b.addLigature("dev2", "akhn", G.get("k_ssa"), G.get("ka"), G.get("halant"), G.get("ssa"));
        b.addLigature("dev2", "rphf", G.get("reph"), G.get("ra"), G.get("halant"));
        b.addLigature("dev2", "half", G.get("sa.half"), G.get("sa"), G.get("halant"));
        b.addMarkToBase("dev2", "abvm", G.get("ka"), new OpenTypeFontFile.Anchor(250, 600), G.get("anusvara"),
                new OpenTypeFontFile.Anchor(100, 0));
        b.addMarkToBase("dev2", "abvm", G.get("ta"), new OpenTypeFontFile.Anchor(200, 650), G.get("e_matra"),
                new OpenTypeFontFile.Anchor(80, 0));

        font = OpenTypeFontFile.parse(b.build());
        shaper = new HarfBuzzTextShaper(font);
    }

    private static void glyph(OpenTypeFontBuilder b, String name, int advance, int codepoint) {
        List<OpenTypeFontFile.Contour> contours = advance == 0
                ? List.of(OpenTypeFontBuilder.rectangle(-150, 600, -50, 700))
                : List.of(OpenTypeFontBuilder.rectangle(20, 0, advance - 20, 500 + G.size() * 3));
        int gid = b.addGlyph(name, advance, contours);
        G.put(name, gid);
        ADV.put(name, advance);
        if (codepoint >= 0) {
            b.mapCodepoint(codepoint, gid);
        }
    }

    private static int[] gids(String... names) {
        int[] ids = new int[names.length];
        for (int i = 0; i < names.length; i++) {
            ids[i] = G.get(names[i]);
        }
        return ids;
    }

    @Test
    void builtFontRoundTripsTablesMetricsAndLayoutData() {
        assertEquals(UPEM, font.unitsPerEm());
        assertEquals(G.size() + 1, font.numGlyphs());
        assertEquals(G.get("ka"), font.glyphForCodepoint(0x0915));
        assertEquals(600, font.advanceWidth(G.get("A")));
        assertTrue(font.isMark(G.get("fatha")));
        assertFalse(font.isMark(G.get("seen")));
        assertTrue(font.hasTable("GSUB") && font.hasTable("GPOS") && font.hasTable("GDEF"));
        assertEquals(List.of("arab", "dev2", "latn"), List.copyOf(font.scriptTags(true)));
        assertEquals(1, font.outline(G.get("A")).contours().size());
        assertFalse(HarfBuzzTextShaper.isNativeBindingAvailable(), "LWJGL-HarfBuzz ist keine Projektabhängigkeit");
        assertEquals("opentype-java-reference", shaper.backendName());
    }

    @Test
    void latinLigaturesMergeClustersAndKeepFollowingClusterIds() {
        TextShaper.ShapedRun run = shaper.shape("office", null, null);
        assertEquals("latn", run.script());
        assertEquals(TextShaper.Direction.LTR, run.direction());
        assertArrayEquals(gids("o", "f_f_i", "c", "e"), run.glyphIds());
        assertArrayEquals(new int[] {0, 1, 4, 5}, run.clusters());
        assertArrayEquals(gids("f_i", "f_l"), shaper.shape("fifl", null, null).glyphIds());
        assertArrayEquals(new int[] {0, 2}, shaper.shape("fifl", null, null).clusters());
    }

    @Test
    void latinGposPairKerningAdjustsFirstGlyphAdvance() {
        TextShaper.ShapedRun run = shaper.shape("AVAT", null, null);
        assertArrayEquals(new int[] {0, 1, 2, 3}, run.clusters());
        assertEquals(600 - 60, run.glyphs().get(0).xAdvance());
        assertEquals(600 - 50, run.glyphs().get(1).xAdvance());
        assertEquals(600, run.glyphs().get(2).xAdvance());
        assertEquals(560, run.glyphs().get(3).xAdvance());
        assertEquals(560 - 80, shaper.shape("To", null, null).glyphs().get(0).xAdvance());
    }

    @Test
    void latinCombiningMarkJoinsBaseClusterAndGetsGposMarkOffset() {
        TextShaper.ShapedRun run = shaper.shape("cé", null, null);
        assertArrayEquals(gids("c", "e", "acute"), run.glyphIds());
        assertArrayEquals(new int[] {0, 1, 1}, run.clusters());
        TextShaper.ShapedGlyph acute = run.glyphs().get(2);
        assertEquals(0, acute.xAdvance());
        // Ankerdifferenz (250-100) minus Vorschub der Basis (500), da die Mark hinter der Basis steht.
        assertEquals(250 - 100 - 500, acute.xOffset());
        assertEquals(500, acute.yOffset());
    }

    @Test
    void arabicJoiningFormsLamAlefLigatureAndVisualRtlClusters() {
        TextShaper.ShapedRun run = shaper.shape("سلام", null, null);
        assertEquals("arab", run.script());
        assertEquals(TextShaper.Direction.RTL, run.direction());
        // logisch: seen.init(0) lam.medi+alef.fina→lam_alef.fina(1) meem.isol(3); visuell gespiegelt
        assertArrayEquals(gids("meem", "lam_alef.fina", "seen.init"), run.glyphIds());
        assertArrayEquals(new int[] {3, 1, 0}, run.clusters());
        assertEquals(450 + 520 + 620, run.totalAdvance());

        TextShaper.ShapedRun isolated = shaper.shape("لا", null, null);
        assertArrayEquals(gids("lam_alef.isol"), isolated.glyphIds());
        assertArrayEquals(new int[] {0}, isolated.clusters());

        TextShaper.ShapedRun forms = shaper.shape("سسس", null, null);
        assertArrayEquals(gids("seen.fina", "seen.medi", "seen.init"), forms.glyphIds());
        assertArrayEquals(new int[] {2, 1, 0}, forms.clusters());
    }

    @Test
    void arabicFathaAttachesToInitialFormWithGposOffsetInVisualOrder() {
        TextShaper.ShapedRun run = shaper.shape("سَلام", null, null);
        assertArrayEquals(gids("meem", "lam_alef.fina", "fatha", "seen.init"), run.glyphIds());
        assertArrayEquals(new int[] {4, 2, 0, 0}, run.clusters());
        TextShaper.ShapedGlyph fatha = run.glyphs().get(2);
        assertEquals(0, fatha.xAdvance());
        // RTL: Mark steht visuell vor der Basis am selben Stift → nur die Ankerdifferenz.
        assertEquals(300 - 150, fatha.xOffset());
        assertEquals(700, fatha.yOffset());
    }

    @Test
    void devanagariPreBaseMatraIsReorderedWithinOneCluster() {
        TextShaper.ShapedRun run = shaper.shape("कि", null, null);
        assertEquals("dev2", run.script());
        assertArrayEquals(gids("i_matra", "ka"), run.glyphIds());
        assertArrayEquals(new int[] {0, 0}, run.clusters());
        assertEquals(240 + 500, run.totalAdvance());
    }

    @Test
    void devanagariConjunctRephAndHalfFormsMergeSyllableClusters() {
        TextShaper.ShapedRun kssa = shaper.shape("क्ष", null, null);
        assertArrayEquals(gids("k_ssa"), kssa.glyphIds());
        assertArrayEquals(new int[] {0}, kssa.clusters());

        TextShaper.ShapedRun reph = shaper.shape("र्क", null, null);
        assertArrayEquals(gids("ka", "reph"), reph.glyphIds());
        assertArrayEquals(new int[] {0, 0}, reph.clusters());

        TextShaper.ShapedRun rephMatra = shaper.shape("र्कि", null, null);
        assertArrayEquals(gids("i_matra", "ka", "reph"), rephMatra.glyphIds());

        TextShaper.ShapedRun namaste = shaper.shape("नमस्ते", null, null);
        assertArrayEquals(gids("na", "ma", "sa.half", "ta", "e_matra"), namaste.glyphIds());
        assertArrayEquals(new int[] {0, 1, 2, 2, 2}, namaste.clusters());
        TextShaper.ShapedGlyph eMatra = namaste.glyphs().get(4);
        assertEquals(200 - 80 - 450, eMatra.xOffset());
        assertEquals(650, eMatra.yOffset());
    }

    @Test
    void devanagariAnusvaraUsesAbvmMarkToBaseOffsets() {
        TextShaper.ShapedRun run = shaper.shape("कं", null, null);
        assertArrayEquals(gids("ka", "anusvara"), run.glyphIds());
        assertArrayEquals(new int[] {0, 0}, run.clusters());
        assertEquals(250 - 100 - 500, run.glyphs().get(1).xOffset());
        assertEquals(600, run.glyphs().get(1).yOffset());
    }
}

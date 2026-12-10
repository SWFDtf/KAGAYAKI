package de.swfdtf.graphics;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Welle P1-29, Ziel {@code #2636}: Font-Fallback-Kaskade. Der gemischte Dialog {@code "Hero 勇者 مرحبا 🔥"} wird
 * über vier prozedural erzeugte Schriften (Primary, CJK, Arabic, Emoji) plus LastResort aufgelöst; geprüft werden
 * Schriftwahl je Cluster, vollständige Abdeckung ohne {@code .notdef}, eine gemeinsame Grundlinie und die
 * Pen-Kontinuität der Glyphen in einer einzigen Textzeile.
 */
class WaveP1W29FontCascadeTest {

    private static final String DIALOG = "Hero 勇者 مرحبا 🔥";
    private static OpenTypeFontFile primary;
    private static OpenTypeFontFile cjk;
    private static OpenTypeFontFile arabic;
    private static OpenTypeFontFile emoji;
    private static OpenTypeFontFile lastResort;

    private static OpenTypeFontFile font(String name, int upem, int asc, int desc, int advance, int... codepoints) {
        OpenTypeFontBuilder b = new OpenTypeFontBuilder(name, upem, asc, desc);
        for (int cp : codepoints) {
            int g = b.addGlyph("u" + Integer.toHexString(cp), cp == ' ' ? advance / 2 : advance,
                    List.of(OpenTypeFontBuilder.rectangle(40, 0, advance - 40, asc / 2)));
            b.mapCodepoint(cp, g);
        }
        return OpenTypeFontFile.parse(b.build());
    }

    @BeforeAll
    static void buildFonts() {
        primary = font("Primary", 1000, 800, -200, 550, ' ', 'H', 'e', 'r', 'o');
        cjk = font("Cjk", 2048, 1800, -248, 2048, 0x52C7, 0x8005, 'H');
        arabic = font("Arabic", 1000, 900, -300, 500, 0x0645, 0x0631, 0x062D, 0x0628, 0x0627);
        emoji = font("Emoji", 1024, 950, -74, 1100, 0x1F525, 0x1F468, 0x1F469);
        lastResort = font("LastResort", 1000, 750, -250, 600);
    }

    private static FontCascadeResolver standardChain() {
        return new FontCascadeResolver(List.of(
                FontCascadeResolver.FontSlot.of(FontCascadeResolver.Role.PRIMARY, "primary", primary),
                FontCascadeResolver.FontSlot.of(FontCascadeResolver.Role.CJK, "cjk", cjk),
                FontCascadeResolver.FontSlot.of(FontCascadeResolver.Role.ARABIC, "arabic", arabic),
                FontCascadeResolver.FontSlot.of(FontCascadeResolver.Role.EMOJI, "emoji", emoji),
                FontCascadeResolver.FontSlot.of(FontCascadeResolver.Role.LAST_RESORT, "lastResort", lastResort)));
    }

    @Test
    void mixedDialogUsesAllFourScriptsInOneLineWithoutMissingGlyphs() {
        FontCascadeResolver resolver = standardChain();
        FontCascadeResolver.Layout layout = resolver.layout(DIALOG, 32f);
        assertFalse(layout.hasMissingGlyphs(), "keine .notdef-Glyphen");

        List<FontCascadeResolver.Role> roles = new ArrayList<>();
        for (FontCascadeResolver.Segment s : layout.segments()) {
            roles.add(resolver.chain().get(s.slotIndex()).role());
        }
        assertEquals(List.of(FontCascadeResolver.Role.PRIMARY, FontCascadeResolver.Role.CJK,
                FontCascadeResolver.Role.PRIMARY, FontCascadeResolver.Role.ARABIC,
                FontCascadeResolver.Role.PRIMARY, FontCascadeResolver.Role.EMOJI), roles);
        // Segmente decken den Text lückenlos ab.
        int cursor = 0;
        for (FontCascadeResolver.Segment s : layout.segments()) {
            assertEquals(cursor, s.start());
            cursor = s.end();
        }
        assertEquals(DIALOG.length(), cursor);

        assertEquals(5 + 2 + 1 + 5 + 1 + 1, layout.glyphs().size());
        // Konsistente Baseline: alle Glyphen auf y = 0, gemeinsame Zeilenmetrik = Maximum der benutzten Schriften.
        for (FontCascadeResolver.PositionedGlyph g : layout.glyphs()) {
            assertEquals(0f, g.y(), 0f, "Grundlinie");
        }
        float expectedAscent = Math.max(Math.max(800f / 1000, 1800f / 2048), Math.max(900f / 1000, 950f / 1024)) * 32f;
        float expectedDescent = Math.max(Math.max(200f / 1000, 248f / 2048), Math.max(300f / 1000, 74f / 1024)) * 32f;
        assertEquals(expectedAscent, layout.ascent(), 1e-3f);
        assertEquals(expectedDescent, layout.descent(), 1e-3f);

        // Nahtlos: jede Glyphe beginnt exakt dort, wo die vorige endet.
        float pen = 0f;
        for (FontCascadeResolver.PositionedGlyph g : layout.glyphs()) {
            assertEquals(pen, g.x(), 1e-3f);
            pen += g.advance();
        }
        assertEquals(pen, layout.width(), 1e-3f);

        // Jede Glyphe stammt aus der Schrift ihrer Rolle (Glyph-ID passt zum Codepoint des Ursprungs).
        for (FontCascadeResolver.PositionedGlyph g : layout.glyphs()) {
            int cp = DIALOG.codePointAt(g.cluster());
            OpenTypeFontFile f = resolver.chain().get(g.slotIndex()).font();
            assertEquals(f.glyphForCodepoint(cp), g.glyphId(), "Cluster " + g.cluster());
            assertNotEquals(0, g.glyphId());
        }
        // Arabisch: visuelle Reihenfolge rechts-nach-links (Cluster fallen), Rest aufsteigend.
        List<Integer> arabicClusters = layout.glyphs().stream()
                .filter(g -> g.role() == FontCascadeResolver.Role.ARABIC)
                .map(FontCascadeResolver.PositionedGlyph::cluster).toList();
        assertEquals(List.of(12, 11, 10, 9, 8), arabicClusters);
        // Emoji und CJK haben die Größen ihrer eigenen unitsPerEm (2048 und 1024 -> 32 px/em).
        FontCascadeResolver.PositionedGlyph han = layout.glyphs().get(5);
        assertEquals(FontCascadeResolver.Role.CJK, han.role());
        assertEquals(32f, han.advance(), 1e-3f);
        FontCascadeResolver.PositionedGlyph fire = layout.glyphs().get(layout.glyphs().size() - 1);
        assertEquals(1100f / 1024 * 32f, fire.advance(), 1e-3f);
    }

    @Test
    void unknownCharactersFallThroughToLastResortAsNotdef() {
        FontCascadeResolver resolver = standardChain();
        FontCascadeResolver.Layout layout = resolver.layout("Hก", 20f);
        assertTrue(layout.hasMissingGlyphs());
        FontCascadeResolver.PositionedGlyph thai = layout.glyphs().get(1);
        assertEquals(FontCascadeResolver.Role.LAST_RESORT, thai.role());
        assertEquals(0, thai.glyphId());
        assertEquals(FontCascadeResolver.Role.PRIMARY, layout.glyphs().get(0).role());
    }

    @Test
    void clustersKeepZwjSequencesFlagsAndMarksTogether() {
        assertArrayEquals(new int[] {0, 1, 6}, FontCascadeResolver.clusterStarts("a👨‍👩b"));
        assertArrayEquals(new int[] {0, 4}, FontCascadeResolver.clusterStarts("🇩🇪x"));
        assertArrayEquals(new int[] {0, 2}, FontCascadeResolver.clusterStarts("éx"));
        FontCascadeResolver resolver = standardChain();
        FontCascadeResolver.Layout couple = resolver.layout("👨‍👩", 16f);
        assertEquals(1, couple.segments().size());
        assertEquals(FontCascadeResolver.Role.EMOJI, resolver.chain().get(couple.segments().get(0).slotIndex())
                .role());
        assertFalse(couple.hasMissingGlyphs());
    }

    @Test
    void scriptAffinityAndWeightDecideBetweenSeveralCoveringFonts() {
        OpenTypeFontFile wide = font("PrimaryWide", 1000, 800, -200, 550, ' ', 'H', 0x52C7);
        int han = 0x52C7;
        FontCascadeResolver neutral = new FontCascadeResolver(List.of(
                FontCascadeResolver.FontSlot.of(FontCascadeResolver.Role.PRIMARY, "primary", wide),
                FontCascadeResolver.FontSlot.of(FontCascadeResolver.Role.CJK, "cjk", cjk)));
        assertEquals(1, neutral.resolveCluster(new int[] {han}), "Script-Block: CJK vor Primary");
        assertEquals(0, neutral.resolveCluster(new int[] {'H'}), "Latein bleibt in der Primärschrift");
        FontCascadeResolver heavy = new FontCascadeResolver(List.of(
                new FontCascadeResolver.FontSlot(FontCascadeResolver.Role.PRIMARY, "primary", wide, 4.0, 1.0),
                FontCascadeResolver.FontSlot.of(FontCascadeResolver.Role.CJK, "cjk", cjk)));
        assertEquals(0, heavy.resolveCluster(new int[] {han}), "Gewicht 4 überstimmt die Affinität");
    }
}

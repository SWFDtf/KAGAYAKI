package de.swfdtf.graphics;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1847} (CPU-Seite, headless): {@link MsdfFontAtlas} packt MSDF-Glyphen, liefert Layouts, die sich
 * mit der Vergrößerung exakt proportional verhalten, und die Atlas-Daten sind unabhängig vom Vergrößerungsfaktor
 * (die GPU-Messung des Kantensaums steht in {@code MsdfFontRendererGpuTest}).
 */
class MsdfFontAtlasTest {

    private static final int ATLAS_EM_PX = 32;
    private static OpenTypeFontFile font;
    private static MsdfFontAtlas atlas;

    @BeforeAll
    static void build() {
        OpenTypeFontBuilder b = new OpenTypeFontBuilder("KagayakiMsdfAtlasTest", 1000, 800, -200);
        int l = b.addGlyph("L", 560, List.of(contour(60, 0, 520, 0, 520, 130, 200, 130, 200, 740, 60, 740)));
        int i = b.addGlyph("I", 300, List.of(contour(60, 0, 240, 0, 240, 700, 60, 700)));
        int space = b.addGlyph("space", 300, List.of());
        b.mapCodepoint('L', l).mapCodepoint('I', i).mapCodepoint(' ', space);
        font = OpenTypeFontFile.parse(b.build());
        atlas = MsdfFontAtlas.build(font, "LI LI".codePoints().toArray(), ATLAS_EM_PX, 8.0);
    }

    private static OpenTypeFontFile.Contour contour(int... xy) {
        int n = xy.length / 2;
        int[] xs = new int[n];
        int[] ys = new int[n];
        boolean[] on = new boolean[n];
        for (int k = 0; k < n; k++) {
            xs[n - 1 - k] = xy[2 * k];
            ys[n - 1 - k] = xy[2 * k + 1];
            on[k] = true;
        }
        return new OpenTypeFontFile.Contour(xs, ys, on);
    }

    @Test
    void layoutScalesExactlyProportionallyWhileUvStaysConstant() {
        MsdfFontAtlas.TextLayout base = atlas.layout("LI", 0f, 0f, 32f);
        MsdfFontAtlas.TextLayout big = atlas.layout("LI", 0f, 0f, 192f);
        assertEquals(2, base.count());
        assertEquals(2, big.count());
        int stride = MsdfTextGlRenderer.INSTANCE_FLOATS;
        for (int g = 0; g < 2; g++) {
            for (int k = 0; k < 4; k++) {
                assertEquals(base.instances()[g * stride + k] * 6.0f, big.instances()[g * stride + k], 1e-3f,
                        "Rechteck Glyphe " + g + " Komponente " + k);
            }
            for (int k = 4; k < 8; k++) {
                assertEquals(base.instances()[g * stride + k], big.instances()[g * stride + k], 0.0f, "UV unverändert");
            }
        }
        assertEquals(base.advancePx() * 6.0f, big.advancePx(), 1e-3f);
        assertEquals((560 + 300) / 1000.0f * 32f, base.advancePx(), 1e-4f);
    }

    @Test
    void quadsCoverTheGlyphInkAndSpacesOnlyAdvance() {
        MsdfFontAtlas.TextLayout layout = atlas.layout("L I", 10f, 20f, 100f);
        assertEquals(2, layout.count(), "Leerzeichen erzeugt keine Instanz");
        float[] inst = layout.instances();
        // Erste Glyphe 'L': Tinte x 60..520, y 0..740 Einheiten → bei 100 px/Em x 16..62, y 20..94
        assertTrue(inst[0] <= 10f + 6f && inst[0] + inst[2] >= 10f + 52f, "Quad deckt Tinte (x)");
        assertTrue(inst[1] <= 20f && inst[1] + inst[3] >= 20f + 74f, "Quad deckt Tinte (y)");
        // Zweite Glyphe 'I' beginnt nach L (560) + Leerzeichen (300) = 860 Einheiten
        float expectedPenI = 10f + 86f;
        assertTrue(inst[8] <= expectedPenI + 6f && inst[8] + inst[10] >= expectedPenI + 24f, "Quad I");
        assertEquals((560 + 300 + 300) / 1000.0f * 100f, layout.advancePx(), 1e-3f);
    }

    @Test
    void atlasDistanceFieldClassifiesInsideAndOutsideTexels() {
        MsdfFontAtlas.TextLayout layout = atlas.layout("L", 0f, 0f, ATLAS_EM_PX);
        float[] inst = layout.instances();
        MsdfGlyphGenerator.MsdfBitmap bitmap = atlas.bitmap();
        double u0 = inst[4];
        double v0 = inst[5];
        double quadX = inst[0] / ATLAS_EM_PX;
        double quadY = inst[1] / ATLAS_EM_PX;
        // Mitte des L-Stamms (130, 400) liegt innen, (400, 400) im leeren Bereich der Glyphenbox außen
        double insideTx = u0 * bitmap.width() + (130 / 1000.0 - quadX) * ATLAS_EM_PX;
        double insideTy = v0 * bitmap.height() + (400 / 1000.0 - quadY) * ATLAS_EM_PX;
        double outsideTx = u0 * bitmap.width() + (400 / 1000.0 - quadX) * ATLAS_EM_PX;
        assertTrue(bitmap.medianDistance(insideTx, insideTy) > 0.5);
        assertTrue(bitmap.medianDistance(outsideTx, insideTy) < 0.5);
    }

    @Test
    void effectReachAndGlyphLookupFollowAtlasParameters() {
        assertEquals(0.5 * 8.0 / ATLAS_EM_PX, atlas.maxEffectEm(), 1e-12);
        assertEquals(ATLAS_EM_PX, atlas.atlasEmPx());
        assertEquals(8.0, atlas.pxRange(), 0.0);
        assertTrue(atlas.contains('L'));
        assertTrue(atlas.contains(' '));
        assertFalse(atlas.contains('Z'));
        assertEquals(0, atlas.layout("ZZ", 0f, 0f, 32f).count(), "unbekannte Zeichen werden übersprungen");
        assertThrows(IllegalArgumentException.class, () -> MsdfFontAtlas.build(font, new int[] {'L'}, 4, 8.0));
        assertThrows(IllegalArgumentException.class, () -> MsdfFontAtlas.build(font, new int[] {'L'}, 32, 0.0));
    }
}

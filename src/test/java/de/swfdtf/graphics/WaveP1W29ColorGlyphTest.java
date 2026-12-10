package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Welle P1-29, Ziel {@code #2651} (Dekodierung): {@code COLR}/{@code CPAL} v0 und v1, {@code CBDT} und {@code sbix}
 * werden zu vormultiplizierten RGBA-Bitmaps; der Rasterisierer liefert exakte Flächenabdeckung. Das Draw-Call-
 * und Halo-Kriterium belegt {@code ColorTextBatchGpuTest} im Source-Set {@code gpuTest}.
 */
class WaveP1W29ColorGlyphTest {

    private static int px(ColorGlyphDecoder.ColorBitmap bmp, int x, int y, int channel) {
        return bmp.rgba()[(y * bmp.width() + x) * 4 + channel] & 0xFF;
    }

    /** Pixelkoordinate (Spalte/Zeile) eines Punktes in Zielpixeln relativ zum Pen-Ursprung / zur Grundlinie. */
    private static int col(ColorGlyphDecoder.ColorBitmap bmp, double penX) {
        return (int) Math.floor(penX - bmp.left());
    }

    private static int row(ColorGlyphDecoder.ColorBitmap bmp, double aboveBaseline) {
        return (int) Math.floor(bmp.top() - aboveBaseline);
    }

    private static void assertPremultiplied(ColorGlyphDecoder.ColorBitmap bmp) {
        for (int i = 0; i < bmp.rgba().length; i += 4) {
            int a = bmp.rgba()[i + 3] & 0xFF;
            for (int c = 0; c < 3; c++) {
                assertTrue((bmp.rgba()[i + c] & 0xFF) <= a, "Pixel " + i / 4 + " nicht vormultipliziert");
            }
        }
    }

    @Test
    void rasterizerCoverageMatchesAnalyticAreas() {
        OpenTypeFontFile.GlyphOutline rect = new OpenTypeFontFile.GlyphOutline(
                List.of(OpenTypeFontBuilder.rectangle(100, 100, 600, 500)), 100, 100, 600, 500);
        // Skala 0,01: Rechteck von x=1..6, y=1..5 -> 5x4 Pixel; Grundlinie bei Zeile 8, Versatz 0.
        float[] cov = OutlineRasterizer.coverage(rect, 0.01, 10, 10, 0, 8);
        float sum = 0f;
        for (float c : cov) {
            sum += c;
        }
        assertEquals(20f, sum, 1e-3f);
        assertEquals(1f, cov[4 * 10 + 3], 1e-6f);
        assertEquals(0f, cov[0], 1e-6f);
        // Halbpixel-Kante: x von 1,5 bis 6 -> erste Spalte nur zur Hälfte gedeckt.
        OpenTypeFontFile.GlyphOutline half = new OpenTypeFontFile.GlyphOutline(
                List.of(OpenTypeFontBuilder.rectangle(150, 100, 600, 500)), 150, 100, 600, 500);
        float[] halfCov = OutlineRasterizer.coverage(half, 0.01, 10, 10, 0, 8);
        assertEquals(0.5f, halfCov[4 * 10 + 1], 1e-3f);
        assertEquals(1f, halfCov[4 * 10 + 2], 1e-3f);
        // Kreis: Fläche ≈ π r².
        OpenTypeFontFile.GlyphOutline disc = new OpenTypeFontFile.GlyphOutline(
                List.of(OpenTypeFontBuilder.ellipse(500, 500, 400, 400)), 100, 100, 900, 900);
        float[] d = OutlineRasterizer.coverage(disc, 0.04, 40, 40, 0, 40);
        double area = 0;
        for (float c : d) {
            area += c;
        }
        assertEquals(Math.PI * 16 * 16, area, Math.PI * 16 * 16 * 0.01);
    }

    @Test
    void colrV0LayersCompositeWithCpalPalette() {
        OpenTypeFontFile font = ColorFontFixture.colrV0Font();
        ColorGlyphDecoder decoder = ColorGlyphDecoder.of(font);
        int fire = font.glyphForCodepoint(ColorFontFixture.FIRE);
        assertEquals(ColorGlyphDecoder.Kind.COLR_V0, decoder.kind(fire));
        ColorGlyphDecoder.ColorBitmap bmp = decoder.render(fire, 40f);
        assertNotNull(bmp);
        assertPremultiplied(bmp);
        // Mitte (Kern): gelb, deckend. Ring bei r = 14 px (zwischen Kern 8,8 px und Scheibe 18 px): rot.
        int cx = col(bmp, 20);
        int cy = row(bmp, 16);
        assertEquals(255, px(bmp, cx, cy, 0));
        assertEquals(255, px(bmp, cx, cy, 1));
        assertEquals(0, px(bmp, cx, cy, 2));
        assertEquals(255, px(bmp, cx, cy, 3));
        int rx = col(bmp, 20 + 14);
        assertEquals(255, px(bmp, rx, cy, 0));
        assertEquals(0, px(bmp, rx, cy, 1));
        assertEquals(255, px(bmp, rx, cy, 3));
        // Außerhalb: transparent; am Rand teiltransparent und weiterhin vormultipliziert.
        assertEquals(0, px(bmp, 0, 0, 3));
        boolean partial = false;
        for (int i = 3; i < bmp.rgba().length; i += 4) {
            int a = bmp.rgba()[i] & 0xFF;
            partial |= a > 8 && a < 247;
        }
        assertTrue(partial, "antialiasierter Rand erwartet");
    }

    @Test
    void colrV1PaintGraphRendersSolidLayersAndLinearGradient() {
        OpenTypeFontFile font = ColorFontFixture.colrV1Font();
        ColorGlyphDecoder decoder = ColorGlyphDecoder.of(font);
        int rainbow = font.glyphForCodepoint(ColorFontFixture.RAINBOW);
        assertEquals(ColorGlyphDecoder.Kind.COLR_V1, decoder.kind(rainbow));
        ColorGlyphDecoder.ColorBitmap bmp = decoder.render(rainbow, 100f);
        assertNotNull(bmp);
        assertPremultiplied(bmp);
        // Balken (Solid grün) liegt bei y 0..30 px, x 0..50 px.
        int gy = row(bmp, 15);
        int gx = col(bmp, 25);
        assertEquals(0, px(bmp, gx, gy, 0));
        assertEquals(200, px(bmp, gx, gy, 1));
        assertEquals(0, px(bmp, gx, gy, 2));
        // Verlaufsbalken bei y 35..65 px: links rot, Mitte gemischt, rechts blau.
        int by = row(bmp, 50);
        assertTrue(px(bmp, col(bmp, 3), by, 0) > 240 && px(bmp, col(bmp, 3), by, 2) < 20);
        assertTrue(px(bmp, col(bmp, 97), by, 2) > 240 && px(bmp, col(bmp, 97), by, 0) < 20);
        int mid = px(bmp, col(bmp, 50), by, 0);
        assertTrue(mid > 110 && mid < 145, "Mitte ≈ 50 % Rot: " + mid);
        assertEquals(0, decoder.unsupportedPaintCount());
    }

    @Test
    void cbdtPngIsDecodedPremultipliedAndScaledToTheTargetSize() {
        OpenTypeFontFile font = ColorFontFixture.cbdtFont();
        ColorGlyphDecoder decoder = ColorGlyphDecoder.of(font);
        int face = font.glyphForCodepoint(ColorFontFixture.CBDT_FACE);
        assertEquals(ColorGlyphDecoder.Kind.CBDT, decoder.kind(face));
        ColorGlyphDecoder.ColorBitmap bmp = decoder.render(face, 40f);
        assertNotNull(bmp);
        assertEquals(20, bmp.width());
        assertEquals(20, bmp.height());
        assertEquals(40f, bmp.drawWidth(), 1e-4f);
        assertEquals(2f, bmp.left(), 1e-4f);
        assertEquals(36f, bmp.top(), 1e-4f);
        assertPremultiplied(bmp);
        assertEquals(255, px(bmp, 10, 10, 3));
        assertEquals(255, px(bmp, 10, 10, 0));
        assertEquals(0, px(bmp, 0, 0, 3));
        assertEquals(0, px(bmp, 0, 0, 0), "transparente Pixel tragen keine Farbe (kein dunkler Halo)");
    }

    @Test
    void sbixPngIsDecodedAndPositionedByItsOrigin() {
        OpenTypeFontFile font = ColorFontFixture.sbixFont();
        ColorGlyphDecoder decoder = ColorGlyphDecoder.of(font);
        int face = font.glyphForCodepoint(ColorFontFixture.SBIX_FACE);
        assertEquals(ColorGlyphDecoder.Kind.SBIX, decoder.kind(face));
        ColorGlyphDecoder.ColorBitmap bmp = decoder.render(face, 20f);
        assertNotNull(bmp);
        assertEquals(20, bmp.width());
        assertEquals(1f, bmp.left(), 1e-4f);
        assertEquals(20f, bmp.top(), 1e-4f);
        assertPremultiplied(bmp);
        assertEquals(255, px(bmp, 10, 10, 3));
    }

    @Test
    void plainOutlineGlyphsAreNotColorGlyphs() {
        OpenTypeFontFile text = ColorFontFixture.textFont();
        ColorGlyphDecoder decoder = ColorGlyphDecoder.of(text);
        int h = text.glyphForCodepoint('H');
        assertNull(decoder.kind(h));
        assertNull(decoder.render(h, 20f));
    }
}

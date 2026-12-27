package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/** {@code #1919}: Mit {@code tnum} wackeln hochzählende Timer-Ziffern nicht, im Shaper und im Spieltext. */
class Ch05A8TimerDigitsTest {

    /** Proportionale Ziffern mit Kerning „11“; {@code tnum} ersetzt sie durch gleich breite Glyphen. */
    private static byte[] font() {
        OpenTypeFontBuilder b = new OpenTypeFontBuilder("Timer", 1000, 800, -200);
        int[] digits = new int[10];
        for (int d = 0; d < 10; d++) {
            digits[d] = glyph(b, "d" + d, 300 + d * 30);
            b.mapCodepoint('0' + d, digits[d]);
            b.addSingleSubstitution("latn", "tnum", digits[d], glyph(b, "d" + d + ".tf", 570));
        }
        b.mapCodepoint(':', glyph(b, "colon", 250));
        b.addPairAdjustment("latn", "kern", digits[1], digits[1], -90);
        return b.build();
    }

    private static int glyph(OpenTypeFontBuilder b, String name, int advance) {
        return b.addGlyph(name, advance, List.of(OpenTypeFontBuilder.rectangle(40, 0, advance - 40, 600)));
    }

    private static List<String> timer() {
        List<String> frames = new ArrayList<>();
        for (int centis = 0; centis < 10_000; centis += 7) {
            frames.add(String.format(Locale.ROOT, "%02d:%02d", centis / 100, centis % 100));
        }
        return frames;
    }

    private static List<Integer> penPositions(TextShaper shaper, String text, FontFeatureSet features) {
        List<Integer> pens = new ArrayList<>();
        int pen = 0;
        for (TextShaper.ShapedGlyph g : shaper.shape(text, "latn", TextShaper.Direction.LTR, features).glyphs()) {
            pens.add(pen);
            pen += g.xAdvance();
        }
        pens.add(pen);
        return pens;
    }

    @Test
    void shapedTimerDoesNotMoveWithTnum() {
        TextShaper shaper = new HarfBuzzTextShaper(OpenTypeFontFile.parse(font()));
        FontFeatureSet tnum = FontFeatureSet.of("tnum");
        List<Integer> first = penPositions(shaper, timer().get(0), tnum);
        for (String frame : timer()) {
            assertEquals(first, penPositions(shaper, frame, tnum), frame);
        }
        assertNotEquals(penPositions(shaper, "00:00", FontFeatureSet.EMPTY),
                penPositions(shaper, "11:11", FontFeatureSet.EMPTY), "ohne tnum wackelt es");
    }

    @Test
    void renderedTimerDoesNotMoveWithTnumTag() {
        try (FontManager fonts = new FontManager()) {
            fonts.registerFont("timer", font());
            fonts.setDefaultFontPath("timer");
            List<Float> first = lineMetrics(fonts, "{ot=tnum}00:00{/ot}|");
            for (String frame : timer()) {
                assertEquals(first, lineMetrics(fonts, "{ot=tnum}" + frame + "{/ot}|"), frame);
            }
            assertNotEquals(lineMetrics(fonts, "00:00|"), lineMetrics(fonts, "11:11|"), "ohne tnum wackelt es");
        }
    }

    /** Position des Zeichens hinter dem Timer und Gesamtbreite. */
    private static List<Float> lineMetrics(FontManager fonts, String markup) {
        StyledTextLayout layout = StyledTextLayout.layout(TextTagParser.parse(markup), fonts, Float.MAX_VALUE, 40f,
                1.2f, "#ffffff", false);
        List<StyledTextLayout.GlyphQuad> quads = layout.getGlyphQuads();
        return List.of(quads.get(quads.size() - 1).x(), layout.getTotalWidth());
    }
}

package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2725}: beim Richtungswechsel springt nichts. */
class Chapter9BidiRevealTest {

    @Test
    void revealedGlyphsNeverMoveWhileTheRestIsTyped() {
        String text = "\u05E9\u05DC\u05D5\u05DD world \u05E2\u05D5\u05DC\u05DD and \u05D8\u05D5\u05D1";
        TextTagParser.ParsedRichText parsed = TextTagParser.parse(text);
        FontManager fonts = new FontManager();
        StyledTextLayout layout = StyledTextLayout.layout(parsed, fonts, 220.0f, 24.0f, 1.2f, "#ffffff", false);
        StyledTextLayout.TypewriterController typewriter = new StyledTextLayout.TypewriterController(parsed, 20.0f);
        Map<Integer, float[]> seen = new HashMap<>();

        for (int frame = 0; frame < 200 && !typewriter.isFinished(); frame++) {
            typewriter.advance(0.05);
            int visible = typewriter.getVisibleCharCount();
            // Wie beim Zeichnen: ein frisches Layout je Bild, sichtbar ist, was logisch schon getippt ist.
            List<StyledTextLayout.GlyphQuad> quads = StyledTextLayout
                    .layout(parsed, fonts, 220.0f, 24.0f, 1.2f, "#ffffff", false).getGlyphQuads();
            for (StyledTextLayout.GlyphQuad quad : quads) {
                if (quad.charIndex() < visible) {
                    float[] before = seen.putIfAbsent(quad.charIndex(), new float[] {quad.x(), quad.y()});
                    if (before != null) {
                        assertEquals(before[0], quad.x(), 0.001f, "Zeichen " + quad.charIndex());
                        assertEquals(before[1], quad.y(), 0.001f, "Zeichen " + quad.charIndex());
                    }
                }
            }
        }
        assertEquals(layout.getGlyphQuads().size(), seen.size());
    }
}

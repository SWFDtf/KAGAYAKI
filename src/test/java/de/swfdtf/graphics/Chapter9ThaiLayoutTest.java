package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2661}: Thai-Absatz im Spieltext, Umbruch an Wortgrenzen, Tonzeichen über dem Vokal. */
class Chapter9ThaiLayoutTest {

    private static FontManager fonts() throws IOException {
        FontManager fonts = new FontManager();
        fonts.registerFont("thai", Files.readAllBytes(Path.of("src/test/resources/fonts/intl/NotoSansThai.ttf")));
        return fonts.setDefaultFontPath("thai");
    }

    private static List<StyledTextLayout.GlyphQuad> quads(String text, float width) throws IOException {
        return StyledTextLayout.layout(TextTagParser.parse(text), fonts(), width, 48.0f, 1.2f, "#ffffff", false)
                .getGlyphQuads();
    }

    @Test
    void paragraphWrapsOnlyBetweenWords() throws IOException {
        // สวัสดี|ครับ|ผม|ชื่อ|ไทย
        Set<Integer> wordStarts = Set.of(0, 6, 10, 12, 16);
        for (float width : new float[] {110.0f, 150.0f, 200.0f}) {
            List<StyledTextLayout.GlyphQuad> quads = quads("สวัสดีครับผมชื่อไทย", width);
            int line = 0;
            int lines = 1;
            for (StyledTextLayout.GlyphQuad quad : quads) {
                if (quad.lineIndex() != line) {
                    assertTrue(wordStarts.contains(quad.charIndex()), width + ": Umbruch vor " + quad.charIndex());
                    line = quad.lineIndex();
                    lines++;
                }
            }
            assertTrue(lines > 1, "Breite " + width);
        }
    }

    @Test
    void toneMarksNeverOverlapUpperVowels() throws IOException {
        for (char vowel : "\u0E31\u0E34\u0E35\u0E36\u0E37\u0E47\u0E4D".toCharArray()) {
            for (char tone : "\u0E48\u0E49\u0E4A\u0E4B".toCharArray()) {
                List<StyledTextLayout.GlyphQuad> quads = quads("\u0E1B" + vowel + tone, 500.0f);
                StyledTextLayout.GlyphQuad upper = quads.get(1);
                StyledTextLayout.GlyphQuad mark = quads.get(2);
                assertTrue(mark.y() + mark.height() <= upper.y() + 0.001f,
                        Integer.toHexString(vowel) + " " + Integer.toHexString(tone));
            }
        }
    }

    @Test
    void toneMarkWithoutVowelStaysLow() throws IOException {
        StyledTextLayout.GlyphQuad alone = quads("\u0E01\u0E48", 500.0f).get(1);
        StyledTextLayout.GlyphQuad stacked = quads("\u0E01\u0E34\u0E48", 500.0f).get(2);
        assertFalse(alone.y() <= stacked.y(), "ohne Vokal steht das Tonzeichen tiefer");
    }
}

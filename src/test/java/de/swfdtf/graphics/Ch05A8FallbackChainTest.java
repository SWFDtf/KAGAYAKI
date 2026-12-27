package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1935}: gemischter Text aus sechs Schriftsystemen und Emojis ohne fehlende Glyphen (Prüfschriften). */
class Ch05A8FallbackChainTest {

    private static final String LATIN = "Hero";
    private static final String CYRILLIC = "Мир";
    private static final String GREEK = "αβγ";
    private static final String HAN = "勇者";
    private static final String ARABIC = "مرحبا";
    private static final String DEVANAGARI = "नमस्ते";
    private static final String TEXT = String.join(" ", LATIN, CYRILLIC, GREEK, HAN, ARABIC, DEVANAGARI)
            + " " + Character.toString(ColorFontFixture.FIRE) + Character.toString(ColorFontFixture.CBDT_FACE);

    private static OpenTypeFontFile font(String name, String characters) {
        OpenTypeFontBuilder b = new OpenTypeFontBuilder(name, 1000, 800, -200);
        characters.codePoints().distinct().forEach(cp -> b.mapCodepoint(cp, b.addGlyph("u" + cp, 500,
                cp == ' ' ? List.of() : List.of(OpenTypeFontBuilder.rectangle(40, 0, 460, 600)))));
        return OpenTypeFontFile.parse(b.build());
    }

    @Test
    void sixScriptsAndEmojiHaveNoMissingGlyphs() {
        UnicodeFallbackFontChain chain = new UnicodeFallbackFontChain(List.of(font("Latin", LATIN + " "),
                font("Cyrillic", CYRILLIC), font("Greek", GREEK), font("Han", HAN + "一"),
                font("Arabic", ARABIC + "ا"), font("Devanagari", DEVANAGARI),
                ColorFontFixture.colrV0Font(), ColorFontFixture.cbdtFont()));

        FontCascadeResolver.Layout layout = chain.layout(TEXT, 32f);
        assertArrayEquals(new int[0], chain.missing(TEXT));
        assertFalse(layout.hasMissingGlyphs());
        assertTrue(layout.segments().stream().map(FontCascadeResolver.Segment::slotIndex).distinct().count() == 8,
                "jede Schrift der Kette kommt zum Zug");
        for (FontCascadeResolver.PositionedGlyph g : layout.glyphs()) {
            if (g.role() == FontCascadeResolver.Role.EMOJI) {
                assertNotNull(ColorGlyphDecoder.of(chain.resolver().chain().get(g.slotIndex()).font())
                        .render(g.glyphId(), 32f), "Farbglyphe");
            }
        }
    }

    @Test
    void uncoveredCharactersAreReported() {
        UnicodeFallbackFontChain chain = new UnicodeFallbackFontChain(List.of(font("Latin", LATIN)));
        assertArrayEquals(new int[] {0x4E00}, chain.missing("Hero一一"));
    }
}

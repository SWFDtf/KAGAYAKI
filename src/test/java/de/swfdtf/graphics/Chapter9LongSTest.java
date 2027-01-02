package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2779}: langes ſ mit {@code hist}. */
class Chapter9LongSTest {

    private static String drawn(String text) throws IOException {
        try (FontManager fonts = new FontManager()) {
            fonts.registerFont("f",
                    Files.readAllBytes(Path.of("src/test/resources/fonts/intl/UnifrakturMaguntia.ttf")));
            fonts.setDefaultFontPath("f");
            List<StyledTextLayout.GlyphQuad> quads = StyledTextLayout
                    .layout(TextTagParser.parse(text), fonts, 2000.0f, 32.0f, 1.2f, "#ffffff", false)
                    .getGlyphQuads();
            return quads.stream().map(q -> Character.toString(q.codepoint())).reduce("", String::concat);
        }
    }

    @Test
    void histSetsTheLongSExceptAtTheEndOfAWord() throws IOException {
        assertEquals("Schlüſſel", drawn("{ot=hist}Schlüssel{/ot}"));
        assertEquals("ſeltſam,daſs", drawn("{ot=hist}seltsam, dass{/ot}"));
        assertEquals("Haus\u00ADtür".replace("\u00AD", ""), drawn("{ot=hist}Haus\u200Ctür{/ot}").replace("\u200C", ""));
        assertEquals("Schlüssel", drawn("Schlüssel"));
    }
}

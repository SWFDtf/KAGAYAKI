package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2713}: mongolische Spalten laufen von links nach rechts, die Buchstaben verbinden sich. */
class Chapter9MongolianTest {

    private static VerticalTextRenderer.Layout layout(String text, String fontFile) throws IOException {
        try (FontManager fonts = new FontManager()) {
            fonts.registerFont("f", Files.readAllBytes(Path.of("src/test/resources/fonts/intl/" + fontFile)));
            fonts.setDefaultFontPath("f");
            return VerticalTextRenderer.layout(TextTagParser.parse(text), fonts, 40.0f, 800.0f, 0.0f, 200.0f,
                    "#ffffff", false);
        }
    }

    @Test
    void mongolianColumnsRunLeftToRight() throws IOException {
        String text = "\u182E\u1823\u1829\u182D\u1823\u182F \u182A\u1822\u1834\u1822\u182D "
                + "\u182E\u1823\u1829\u182D\u1823\u182F";
        VerticalTextRenderer.Layout mongolian = layout(text, "NotoSansMongolian.ttf");
        assertTrue(mongolian.columns() > 1);
        List<VerticalTextRenderer.Glyph> glyphs = mongolian.glyphs();
        VerticalTextRenderer.Glyph first = glyphs.get(0);
        VerticalTextRenderer.Glyph last = glyphs.get(glyphs.size() - 1);
        assertTrue(first.cell().x() < last.cell().x(), "erste Spalte steht links");
        assertEquals(90.0f, first.degrees());
        // Die verbundene Anfangsform, nicht die einzelne aus der Zeichentabelle.
        assertEquals(FontAtlas.GLYPH_BASE + 1653, first.codePoint());
        assertTrue(first.glyph().width() > 0);
        for (VerticalTextRenderer.Glyph glyph : glyphs) {
            assertTrue(glyph.cell().y() + glyph.cell().height() <= 200.0f + 0.01f);
        }
    }

    @Test
    void japaneseColumnsStillRunRightToLeft() throws IOException {
        List<VerticalTextRenderer.Glyph> glyphs = layout("\u3042".repeat(12), "NotoSansJP.ttf").glyphs();
        assertTrue(glyphs.get(0).cell().x() > glyphs.get(11).cell().x());
    }
}

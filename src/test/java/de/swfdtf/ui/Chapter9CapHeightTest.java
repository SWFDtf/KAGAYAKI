package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2709}: Button-Beschriftung an der Versalhöhe zentriert. */
class Chapter9CapHeightTest {

    /** Versalhöhe laut {@code OS/2}-Tabelle in Pixeln bei der Schriftgröße (Ober- bis Unterlänge). */
    private static float capHeight(byte[] font, float size) {
        ByteBuffer data = ByteBuffer.wrap(font);
        int os2 = 0;
        int hhea = 0;
        for (int i = 0; i < data.getShort(4); i++) {
            String tag = new String(font, 12 + i * 16, 4);
            if (tag.equals("OS/2")) {
                os2 = data.getInt(12 + i * 16 + 8);
            } else if (tag.equals("hhea")) {
                hhea = data.getInt(12 + i * 16 + 8);
            }
        }
        return data.getShort(os2 + 88) * size / (data.getShort(hhea + 4) - data.getShort(hhea + 6));
    }

    @Test
    void capitalsSitInTheMiddleOfTheButton() throws IOException {
        for (String name : new String[] {"NotoSansJP.ttf", "Inter.ttf"}) {
            byte[] font = Files.readAllBytes(Path.of("src/test/resources/fonts/intl/" + name));
            try (FontManager fonts = new FontManager()) {
                fonts.registerFont("f", font);
                fonts.setDefaultFontPath("f");
                float size = 32.0f;
                StyledTextLayout layout = StyledTextLayout.layout(TextTagParser.parse("HE"), fonts, 400.0f, size,
                        1.1f, "#ffffff", false);
                Rect2f inner = new Rect2f(0.0f, 10.0f, 200.0f, 60.0f);
                TextButton button = new TextButton("HE", null).setCapHeightCentering(true);
                float top = button.labelTop(layout, inner);
                float baseline = top + layout.getLines().get(0).baselineY();
                assertEquals(40.0f, baseline - capHeight(font, size) * 0.5f, 0.5f, name);
                StyledTextLayout.GlyphQuad h = layout.getGlyphQuads().get(0);
                assertEquals(40.0f, top + h.y() + h.height() * 0.5f, 0.75f, name + " gemalt");
            }
        }
    }
}

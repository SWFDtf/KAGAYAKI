package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2656}: überbreite Furigana ragt über Kana, statt eine Lücke zu reißen. */
class Chapter9RubyOverhangTest {

    private static StyledTextLayout layout(FontManager fonts, String text) {
        return StyledTextLayout.layout(TextTagParser.parse(text), fonts, 2000.0f, 40.0f, 1.0f, "#ffffff", false);
    }

    @Test
    void fourKanaOverOneKanjiBetweenHiraganaLeaveNoGapAndDoNotCollide() {
        try (FontManager fonts = new FontManager()) {
            StyledTextLayout between = layout(fonts, "の{ruby=こころざし}志{/ruby}を");
            List<StyledTextLayout.GlyphQuad> base = between.getGlyphQuads();
            StyledTextLayout.RubyLayout ruby = between.getRubyLayouts().get(0);

            float gap = base.get(1).x() - (base.get(0).x() + base.get(0).advance());
            StyledTextLayout apart = layout(fonts, "一{ruby=こころざし}志{/ruby}二");
            float plainGap = apart.getGlyphQuads().get(1).x()
                    - (apart.getGlyphQuads().get(0).x() + apart.getGlyphQuads().get(0).advance());

            assertTrue(gap < plainGap, gap + " < " + plainGap);
            assertTrue(ruby.x() >= base.get(0).x(), "Lesung bleibt über dem Nachbarn");
            assertTrue(ruby.x() + ruby.width() <= base.get(2).x() + base.get(2).advance() + 0.01f);
            assertEquals(1, between.getRubyLayouts().size());
        }
    }
}

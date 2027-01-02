package de.swfdtf.graphics;

import de.swfdtf.graphics.VerticalTextRenderer.Glyph;
import de.swfdtf.graphics.VerticalTextRenderer.Role;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2655}, {@code #2663}, {@code #2712}: Lesehilfen im senkrechten Satz. */
class Chapter9VerticalTextTest {

    private static List<Glyph> layout(String text, float height) {
        try (FontManager fonts = new FontManager()) {
            return VerticalTextRenderer.layout(TextTagParser.parse(text), fonts, 40.0f, 800.0f, 0.0f, height,
                    "#ffffff", false).glyphs();
        }
    }

    private static List<Glyph> of(List<Glyph> glyphs, Role role) {
        return glyphs.stream().filter(g -> g.role() == role).toList();
    }

    @Test
    void columnsRunFromRightToLeft() {
        List<Glyph> glyphs = layout("あいうえおか", 120.0f);

        assertEquals(1, glyphs.get(3).column());
        assertTrue(glyphs.get(3).cell().x() < glyphs.get(0).cell().x());
        assertTrue(glyphs.get(1).cell().y() > glyphs.get(0).cell().y());
    }

    @Test
    void dualRubySitsOnBothSidesWithoutOverlap() {
        List<Glyph> glyphs = layout("{ruby=きょう|today}今日{/ruby}", 400.0f);
        List<Glyph> base = of(glyphs, Role.BASE);

        assertEquals(3, of(glyphs, Role.OVER).size());
        assertEquals(5, of(glyphs, Role.UNDER).size());
        of(glyphs, Role.OVER).forEach(g -> assertTrue(g.cell().x() >= base.get(0).cell().right()));
        of(glyphs, Role.UNDER).forEach(g -> assertTrue(g.cell().right() <= base.get(0).cell().x()));
        List<Glyph> under = of(glyphs, Role.UNDER);
        for (int i = 1; i < under.size(); i++) {
            assertTrue(under.get(i).cell().y() >= under.get(i - 1).cell().y() + 1.0f);
        }
    }

    @Test
    void zhuyinStacksBesideTheCharacterAndTonesStandBesideTheStack() {
        List<Glyph> glyphs = layout("{ruby=ㄏㄠˇ ㄇㄚ˙}好嗎{/ruby}", 400.0f);
        List<Glyph> symbols = of(glyphs, Role.ZHUYIN);
        List<Glyph> tones = of(glyphs, Role.TONE);

        assertEquals(4, symbols.size());
        assertTrue(symbols.get(0).cell().x() >= of(glyphs, Role.BASE).get(0).cell().right());
        assertTrue(symbols.get(1).cell().y() > symbols.get(0).cell().y());
        assertTrue(tones.get(0).cell().x() >= symbols.get(1).cell().right(), "ˇ rechts neben der Spalte");
        assertTrue(tones.get(0).cell().y() < symbols.get(1).cell().bottom(), "nicht dahinter");
        assertTrue(tones.get(1).cell().y() < symbols.get(2).cell().y(), "leichter Ton oben");
    }

    @Test
    void kaeritenSitInTheLowerLeftQuarter() {
        List<Glyph> glyphs = layout("{kunten=レ}読{/kunten}{kunten=一二}書{/kunten}", 400.0f);
        List<Glyph> base = of(glyphs, Role.BASE);
        List<Glyph> marks = of(glyphs, Role.KUNTEN);

        assertEquals(3, marks.size());
        for (int i = 0; i < 3; i++) {
            Glyph mark = marks.get(i);
            Glyph owner = base.get(i == 0 ? 0 : 1);
            assertEquals(owner.cell().x(), mark.cell().x(), 0.01f);
            assertTrue(mark.cell().y() >= owner.cell().y() + owner.cell().height() * 0.5f);
            assertTrue(mark.cell().right() <= owner.cell().x() + owner.cell().width() * 0.5f);
        }
        assertTrue(marks.get(2).cell().bottom() <= base.get(1).cell().bottom() + 0.01f);
        assertTrue(marks.get(2).cell().y() >= marks.get(1).cell().bottom() - 0.01f);
    }
}

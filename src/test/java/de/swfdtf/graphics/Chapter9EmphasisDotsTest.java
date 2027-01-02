package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2657}: ein Betonungszeichen mittig über jedem Zeichencluster. */
class Chapter9EmphasisDotsTest {

    @Test
    void everyClusterGetsItsOwnCentredMark() {
        StyledTextLayout layout = new StyledTextLayout(TextTagParser.parse("a{em=sesame}漢字か\u3099{/em}b"),
                new FontManager(), 600f, 24f, 1.2f, "#FFFFFF", false);
        List<StyledTextLayout.RubyLayout> marks = layout.getRubyLayouts();
        assertEquals(3, marks.size(), marks.toString());
        List<StyledTextLayout.GlyphQuad> glyphs = layout.getGlyphQuads();
        for (StyledTextLayout.RubyLayout mark : marks) {
            assertEquals("\uFE45", mark.rubyText());
            var base = glyphs.stream().filter(g -> g.charIndex() >= mark.startCharIndex()).toList();
            float left = base.get(0).x();
            // Der dritte Cluster besteht aus Kana und Dakuten.
            var last = mark == marks.get(2) ? base.get(1) : base.get(0);
            assertEquals((left + last.x() + last.width()) / 2, mark.baseCenterX(), 0.75, mark.toString());
        }
    }

    @Test
    void unknownMarkStaysVisibleText() {
        assertEquals("{em=star}x", TextTagParser.parse("{em=star}x").plainText());
    }
}

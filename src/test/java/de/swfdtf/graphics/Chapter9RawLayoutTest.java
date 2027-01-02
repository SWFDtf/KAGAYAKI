package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2782}: ASCII-Bilder bleiben spaltengenau. */
class Chapter9RawLayoutTest {

    @Test
    void everyColumnStaysAlignedRegardlessOfWidthAndKerning() {
        String art = "{raw-layout}+--AV--+\n| To.  |\n|   il |\n+------+{/raw-layout}";
        StyledTextLayout layout = StyledTextLayout.layout(TextTagParser.parse(art), new FontManager(), 40.0f, 24.0f,
                1.2f, "#ffffff", false);

        assertEquals(4, layout.getLineCount());
        float cell = layout.getLines().get(0).width() / 8;
        for (int i = 0; i < 4; i++) {
            assertEquals(8 * cell, layout.getLines().get(i).width(), 0.01f);
        }
        for (StyledTextLayout.GlyphQuad quad : layout.getGlyphQuads()) {
            if (quad.codepoint() == '|') {
                List<StyledTextLayout.GlyphQuad> pipes = layout.getGlyphQuads().stream()
                        .filter(q -> q.codepoint() == '|' && Math.abs(q.x() - quad.x()) < cell / 2).toList();
                pipes.forEach(q -> assertEquals(quad.x(), q.x(), 0.01f));
            }
        }
    }
}

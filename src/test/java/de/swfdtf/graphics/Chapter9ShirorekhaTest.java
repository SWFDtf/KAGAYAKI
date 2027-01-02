package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2660}: die Kopflinie eines Devanagari-Worts bleibt durchgehend. */
class Chapter9ShirorekhaTest {

    @Test
    void colourAndKerningTagsLeaveNoGapsInAHindiWord() {
        for (float size : new float[] {24.0f, 48.0f}) {
            try (FontManager fonts = new FontManager()) {
                List<StyledTextLayout.GlyphQuad> quads = StyledTextLayout.layout(
                        TextTagParser.parse("{k=3}नम{color=#f00}सक{/color}र{/k}"), fonts, 2000.0f, size, 1.0f,
                        "#ffffff", false).getGlyphQuads();
                for (int i = 1; i < quads.size(); i++) {
                    StyledTextLayout.GlyphQuad before = quads.get(i - 1);
                    assertEquals(before.x() + before.advance(), quads.get(i).x(), 0.01f, "glyph " + i);
                }
                assertEquals(5, quads.size());
            }
        }
    }
}

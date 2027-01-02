package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2659}: arabischer Blocksatz mit Kashida. */
class Chapter9KashidaTest {

    private static final String TEXT = ("كتب الطالب دروسه في المكتبة ثم عاد الى البيت مسرعا لان المطر بدا ينزل بغزارة "
            + "على المدينة كلها وبقي الجميع في منازلهم حتى المساء").repeat(2);

    private static StyledTextLayout layout(boolean justify) {
        FontManager fonts = new FontManager();
        fonts.setParagraphLayout(justify, justify);
        return StyledTextLayout.layout(TextTagParser.parse(TEXT), fonts, 520.0f, 28.0f, 1.2f, "#ffffff", false);
    }

    private static float spaceWidth(StyledTextLayout layout, int line) {
        // Lücke zwischen zwei Wörtern: die Zeichen links und rechts eines logischen Leerzeichens.
        List<StyledTextLayout.GlyphQuad> quads = layout.getGlyphQuads().stream()
                .filter(q -> q.lineIndex() == line).toList();
        for (StyledTextLayout.GlyphQuad right : quads) {
            if (right.codepoint() == 0x0640 || right.charIndex() < 1 || TEXT.charAt(right.charIndex() - 1) != ' ') {
                continue;
            }
            for (StyledTextLayout.GlyphQuad left : quads) {
                if (left.codepoint() != 0x0640 && left.charIndex() == right.charIndex() - 2) {
                    float penOfRightWordStart = right.x() + right.advance();
                    return left.x() - penOfRightWordStart;
                }
            }
        }
        return Float.NaN;
    }

    @Test
    void linesFillWithTatweelInsteadOfWideSpaces() {
        StyledTextLayout plain = layout(false);
        StyledTextLayout justified = layout(true);

        List<StyledTextLayout.GlyphQuad> kashidas = justified.getGlyphQuads().stream()
                .filter(q -> q.codepoint() == 0x0640).toList();
        assertTrue(kashidas.size() >= justified.getLineCount() - 1, "Kashidas: " + kashidas.size());
        for (StyledTextLayout.GlyphQuad kashida : kashidas) {
            char before = TEXT.charAt(kashida.charIndex());
            assertTrue("ءآأؤإاةدذرزو".indexOf(before) < 0, "Kashida nach " + before);
        }
        float natural = spaceWidth(plain, 0);
        for (int line = 0; line < justified.getLineCount() - 1; line++) {
            float space = spaceWidth(justified, line);
            assertTrue(space <= natural * 1.1f + 1.0f, "Zeile " + line + ": " + space + " statt " + natural);
        }
        assertEquals(plain.getGlyphQuads().size(), justified.getGlyphQuads().size() - kashidas.size());
    }
}

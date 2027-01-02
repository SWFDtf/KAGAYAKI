package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2658} Warichu und {@code #2668} Initialen. */
class Chapter9WarichuDropCapTest {

    private final FontManager fonts = new FontManager();

    private StyledTextLayout layout(String text, float width) {
        return StyledTextLayout.layout(TextTagParser.parse(text), fonts, width, 32.0f, 1.2f, "#ffffff", false);
    }

    @Test
    void warichuUsesTwoEqualHalfRowsWithoutGrowingTheLine() {
        StyledTextLayout plain = layout("Vor nach", 900);
        StyledTextLayout noted = layout("Vor {warichu}abcdefgh{/warichu} nach", 900);

        assertEquals(plain.getTotalHeight(), noted.getTotalHeight(), 0.001f);
        List<StyledTextLayout.GlyphQuad> small = noted.getGlyphQuads().stream()
                .filter(q -> q.effectiveSizePx() < 20).toList();
        assertEquals(8, small.size());
        float top = small.get(0).baselineY();
        float bottom = small.get(7).baselineY();
        assertTrue(bottom > top);
        assertEquals(4, small.stream().filter(q -> q.baselineY() == top).count());
        assertEquals(small.get(0).x(), small.get(4).x(), 2.0f);
        assertTrue(bottom < noted.getLines().get(0).height());
    }

    @Test
    void aDropCapSpansThreeLinesAndTheTextFlowsAroundIt() {
        String text = "{dropcap=3}Es war einmal eine lange Geschichte, die über viele Zeilen lief und lief und "
                + "nicht enden wollte, bis der letzte Satz endlich geschrieben war.";
        StyledTextLayout layout = layout(text, 360);
        List<StyledTextLayout.GlyphQuad> quads = layout.getGlyphQuads();
        StyledTextLayout.GlyphQuad cap = quads.get(0);

        assertEquals('E', cap.codepoint());
        assertEquals(0.0f, cap.y(), 0.001f);
        assertEquals(layout.getLines().get(2).baselineY(), cap.y() + cap.height(), 1.5f);
        assertTrue(layout.getLineCount() > 3);
        for (StyledTextLayout.GlyphQuad quad : quads.subList(1, quads.size())) {
            if (quad.lineIndex() < 3) {
                assertTrue(quad.x() >= cap.width(), "Zeile " + quad.lineIndex() + " läuft in die Initiale");
                assertTrue(quad.x() + quad.width() <= 362, "Zeile " + quad.lineIndex() + " zu breit");
            }
        }
        assertTrue(quads.stream().anyMatch(q -> q.lineIndex() == 3 && q.x() < cap.width() / 2));
        assertEquals(TextTagParser.parse(text).plainText().charAt(0), 'E');
    }
}

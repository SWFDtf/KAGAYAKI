package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Gemischter Arabisch-Englisch-Spieltext im gezeichneten Layout ({@code #1883}). */
class StyledTextLayoutBidiTest {

    // "مرحبا Hello 123 سلام"
    private static final String MIXED = "\u0645\u0631\u062D\u0628\u0627 Hello 123 \u0633\u0644\u0627\u0645";
    private static final String HELLO_SHAPED = "\uFEE3\uFEAE\uFEA3\uFE92\uFE8E";
    private static final String PEACE_SHAPED = "\uFEB3\uFEFC\uFEE1";

    private final FontManager fonts = new FontManager();

    private StyledTextLayout layout(String text, float width) {
        return StyledTextLayout.layout(TextTagParser.parse(text), fonts, width, 24.0f, 1.2f, "#ffffff", false);
    }

    private static List<StyledTextLayout.GlyphQuad> visual(StyledTextLayout layout, int line) {
        return layout.getGlyphQuads().stream().filter(q -> q.lineIndex() == line)
                .sorted(Comparator.comparingDouble(StyledTextLayout.GlyphQuad::x)).toList();
    }

    private static String text(List<StyledTextLayout.GlyphQuad> quads) {
        return quads.stream().map(q -> Character.toString(q.codepoint())).collect(Collectors.joining());
    }

    private static String reversed(String s) {
        return new StringBuilder(s).reverse().toString();
    }

    @Test
    void singleLineIsShapedAndReorderedWithNumbersLeftToRight() {
        StyledTextLayout layout = layout(MIXED, 2000.0f);
        // Von links: سلام, dann der LTR-Lauf „Hello 123“, ganz rechts مرحبا (Absatz läuft von rechts).
        assertEquals(reversed(PEACE_SHAPED) + "Hello123" + reversed(HELLO_SHAPED), text(visual(layout, 0)));
        List<StyledTextLayout.GlyphQuad> line = visual(layout, 0);
        assertTrue(line.get(line.size() - 1).x() > 1900.0f, "RTL-Absatz rechtsbündig");
        // Die Enthüllung folgt der logischen Reihenfolge: Zeichen 0 steht rechts außen.
        assertEquals(0, line.get(line.size() - 1).charIndex());
    }

    @Test
    void wrapsInLogicalOrder() {
        float width = layout("\u0645\u0631\u062D\u0628\u0627 Hello", Float.POSITIVE_INFINITY).getTotalWidth() + 2.0f;
        StyledTextLayout layout = layout(MIXED, width);
        assertTrue(layout.getLines().size() >= 2);
        assertEquals("Hello" + reversed(HELLO_SHAPED), text(visual(layout, 0)), "erste Wörter oben");
        String rest = "";
        for (int i = 1; i < layout.getLines().size(); i++) {
            rest += text(visual(layout, i));
        }
        assertTrue(rest.contains("123") && rest.contains(reversed(PEACE_SHAPED)), rest);
    }

    @Test
    void leftToRightParagraphKeepsDirectionAndMirrorsBracketsOnlyInRtlRuns() {
        // "Say (سلام) 1"
        StyledTextLayout layout = layout("Say (\u0633\u0644\u0627\u0645) 1", 2000.0f);
        assertEquals("Say(" + reversed(PEACE_SHAPED) + ")1", text(visual(layout, 0)));
        assertTrue(visual(layout, 0).get(0).x() < 5.0f);
    }

    @Test
    void underlineCoversTheReorderedGlyphs() {
        StyledTextLayout layout = layout("{u}\u0645\u0631\u062D\u0628\u0627{/u} 1", 500.0f);
        StyledTextLayout.LineDecoration line = layout.getDecorations().get(0);
        float left = visual(layout, 0).stream().filter(q -> q.charIndex() < 5).findFirst().orElseThrow().x();
        assertTrue(line.x() <= left + 1.0f && line.x() + line.width() > 495.0f, line.x() + " " + left);
        assertEquals(0, line.startCharIndex());
        assertEquals(5, line.endCharIndex());
    }
}

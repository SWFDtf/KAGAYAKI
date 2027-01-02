package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2670}: {@code {icon=…}} fließt wie ein Zeichen, auch rechts-nach-links. */
class Chapter9InlineIconTest {

    private static StyledTextLayout layout(String text) {
        return new StyledTextLayout(TextTagParser.parse(text), new FontManager(), 600, 24, 1.2f, "#FFFFFF", false);
    }

    private static float[] span(StyledTextLayout layout, int from, int to) {
        float[] bounds = {Float.MAX_VALUE, -Float.MAX_VALUE};
        layout.getGlyphQuads().stream().filter(q -> q.charIndex() >= from && q.charIndex() < to && q.width() > 0)
                .forEach(q -> {
                    bounds[0] = Math.min(bounds[0], q.x());
                    bounds[1] = Math.max(bounds[1], q.x() + q.width());
                });
        return bounds;
    }

    @Test
    void iconKeepsItsLogicalPlaceInArabicAndLatin() {
        for (boolean rtl : new boolean[] {true, false}) {
            String first = rtl ? "مرحبا" : "Hello";
            String second = rtl ? "عالم" : "world";
            StyledTextLayout layout = layout(first + " {icon=heart} " + second);
            var icon = layout.getInlineImages().get(0);
            assertEquals("assets/images/icons/heart.png", icon.imagePath());
            float[] a = span(layout, 0, first.length());
            float[] b = span(layout, first.length() + 3, first.length() + 3 + second.length());
            float[] left = rtl ? b : a;
            float[] right = rtl ? a : b;
            assertTrue(left[1] <= icon.x() + 0.5f && icon.x() + icon.width() <= right[0] + 0.5f,
                    rtl + " " + left[1] + " " + icon.x() + " " + right[0]);
        }
    }

    @Test
    void unsafeNamesStayText() {
        assertEquals("{icon=../x}", TextTagParser.parse("{icon=../x}").plainText());
    }
}

package de.swfdtf.graphics;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2722} Wellenlinie und {@code #2666} Brüche. */
class Chapter9WaveAndFractionTest {

    private static StyledTextLayout layout(String text) {
        return StyledTextLayout.layout(TextTagParser.parse(text), new FontManager(), 900.0f, 32.0f, 1.2f, "#ffffff",
                false);
    }

    @Test
    void theWaveIsPeriodicWithAConstantStroke() {
        StyledTextLayout layout = layout("a {underline=wave}紅樓夢{/underline} b {u}c{/u}");

        assertEquals(List.of(StyledTextLayout.DecorationKind.WAVY_UNDERLINE, StyledTextLayout.DecorationKind.UNDERLINE),
                layout.getDecorations().stream().map(StyledTextLayout.LineDecoration::kind).toList());
        List<Rect2f> parts = StyledTextLayout.waveSegments(96.0f, 2.0f);
        assertEquals(96, parts.size());
        for (int i = 0; i + 12 < parts.size(); i++) {
            assertEquals(parts.get(i).y(), parts.get(i + 12).y(), 0.01f, "Periode 12 px");
            double slope = 2.0 * 2 * Math.PI / 12 * Math.cos(2 * Math.PI / 12 * (i + 0.5));
            assertEquals(2.0, parts.get(i).height() / Math.sqrt(1 + slope * slope), 0.01);
        }
    }

    @Test
    void fractionsGetARaisedNumeratorAndASmallDenominator() {
        List<StyledTextLayout.GlyphQuad> quads = layout("Nimm {frac}3/16{/frac} Maß").getGlyphQuads();
        StyledTextLayout.GlyphQuad three = quads.stream().filter(q -> q.codepoint() == '3').findFirst().orElseThrow();
        StyledTextLayout.GlyphQuad slash = quads.stream().filter(q -> q.codepoint() == 0x2044).findFirst()
                .orElseThrow();
        StyledTextLayout.GlyphQuad one = quads.stream().filter(q -> q.codepoint() == '1').findFirst().orElseThrow();

        assertTrue(three.effectiveSizePx() < slash.effectiveSizePx() * 0.7f);
        assertEquals(three.effectiveSizePx(), one.effectiveSizePx(), 0.01f);
        assertTrue(three.baselineY() < one.baselineY() - 8.0f);
        assertEquals(slash.baselineY(), one.baselineY(), 0.01f);
        assertTrue(three.x() < slash.x() && slash.x() < one.x());
    }
}

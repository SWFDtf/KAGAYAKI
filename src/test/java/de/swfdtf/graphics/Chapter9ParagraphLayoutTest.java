package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2654} gleichmäßiger Umbruch und {@code #2665} Blocksatzgrenzen im echten Textlayout. */
class Chapter9ParagraphLayoutTest {

    private static final float WIDTH = 640.0f;

    private static List<String> paragraphs() {
        String[] words = ("der die und Sternenkompass Bibliothek leuchtet heute Nacht im alten Turm über dem See "
                + "wo niemand Akademie Geheimnis flüstert ein so er sie es Wanderschaft Licht").split(" ");
        Random random = new Random(7);
        return java.util.stream.IntStream.range(0, 10).mapToObj(p -> java.util.stream.IntStream.range(0, 60)
                .mapToObj(i -> words[random.nextInt(words.length)])
                .collect(java.util.stream.Collectors.joining(" "))).toList();
    }

    private static StyledTextLayout layout(String text, boolean optimal, boolean justify) {
        FontManager fonts = new FontManager();
        fonts.setParagraphLayout(optimal, justify);
        return StyledTextLayout.layout(TextTagParser.parse(text), fonts, WIDTH, 24.0f, 1.2f, "#ffffff", false);
    }

    private static double variance(boolean optimal) {
        double[] slack = paragraphs().stream().flatMapToDouble(text -> {
            List<StyledTextLayout.TextLine> lines = layout(text, optimal, false).getLines();
            return lines.subList(0, lines.size() - 1).stream().mapToDouble(l -> WIDTH - l.width());
        }).toArray();
        double mean = java.util.Arrays.stream(slack).average().orElse(0);
        return java.util.Arrays.stream(slack).map(s -> (s - mean) * (s - mean)).average().orElse(0);
    }

    @Test
    void optimalWrappingCutsTheRaggednessVarianceByAThirdAndMore() {
        double greedy = variance(false);
        double optimal = variance(true);

        assertTrue(optimal <= 0.65 * greedy, optimal + " gegen " + greedy);
    }

    @Test
    void justifiedSpacesStayWithinTheLimitsAndLinesFill() {
        String text = paragraphs().get(0);
        StyledTextLayout plain = layout("a b", false, false);
        float space = plain.getGlyphQuads().get(1).x() - plain.getGlyphQuads().get(0).x()
                - plain.getGlyphQuads().get(0).advance();
        StyledTextLayout justified = layout(text, false, true);
        int lines = justified.getLineCount();
        int full = 0;
        for (int line = 0; line < lines - 1; line++) {
            int index = line;
            List<StyledTextLayout.GlyphQuad> quads = justified.getGlyphQuads().stream()
                    .filter(q -> q.lineIndex() == index && q.width() > 0).toList();
            if (justified.getLines().get(line).width() >= WIDTH * 0.97f) {
                full++;
            }
            for (int i = 1; i < quads.size(); i++) {
                if (quads.get(i).charIndex() - quads.get(i - 1).charIndex() == 2) {
                    float gap = (quads.get(i).x() - quads.get(i - 1).x()) - quads.get(i - 1).advance();
                    assertTrue(gap >= 0.6f * space && gap <= 1.9f * space, "Abstand " + gap / space);
                }
            }
        }
        assertTrue(full >= (lines - 1) * 0.8, full + " von " + (lines - 1) + " Zeilen füllen die Breite");
        assertEquals(layout(text, false, false).getGlyphQuads().size(), justified.getGlyphQuads().size());
    }
}

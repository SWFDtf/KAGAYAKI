package de.swfdtf.graphics;

import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kapitel 9: Absatzumbruch, Blocksatz, koreanischer Umbruch, Kinsoku. */
class Chapter9TypographyTest {

    private static List<String> paragraphs() {
        String[] words = ("der die das alte Spiegel Königin Schneewittchen im Wald hinter den sieben Bergen wohnte "
                + "eine und sprach zu ihr niemand Verantwortungsbewusstsein kam").split(" ");
        Random random = new Random(7);
        List<String> out = new ArrayList<>();
        for (int p = 0; p < 10; p++) {
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < 90; i++) {
                text.append(words[random.nextInt(words.length)]).append(' ');
            }
            out.add(text.toString().trim());
        }
        return out;
    }

    private static double variance(List<List<List<String>>> wrapped, int width) {
        List<Double> rest = new ArrayList<>();
        for (List<List<String>> lines : wrapped) {
            for (int i = 0; i < lines.size() - 1; i++) {
                rest.add((double) width - String.join(" ", lines.get(i)).length());
            }
        }
        double mean = rest.stream().mapToDouble(d -> d).average().orElse(0);
        return rest.stream().mapToDouble(d -> (d - mean) * (d - mean)).average().orElse(0);
    }

    private static List<List<String>> greedy(String text, int width) {
        List<List<String>> lines = new ArrayList<>();
        List<String> line = new ArrayList<>();
        for (String word : text.split(" ")) {
            if (!line.isEmpty() && String.join(" ", line).length() + 1 + word.length() > width) {
                lines.add(line);
                line = new ArrayList<>();
            }
            line.add(word);
        }
        lines.add(line);
        return lines;
    }

    @Test
    void optimalBreakingReducesVarianceByMoreThan35Percent() {
        int width = 60;
        List<List<List<String>>> simple = paragraphs().stream().map(p -> greedy(p, width)).toList();
        List<List<List<String>>> optimal = paragraphs().stream()
                .map(p -> OptimalParagraphBreaker.wrap(p, width, String::length)).toList();
        double ratio = variance(optimal, width) / variance(simple, width);
        assertTrue(ratio <= 0.65, "Verhältnis " + ratio);
    }

    @Test
    void justifiedSpacesStayWithinLimits() {
        var limits = OptimalParagraphBreaker.Justification.DEFAULT;
        for (String paragraph : paragraphs()) {
            var lines = OptimalParagraphBreaker.justify(paragraph, 80, String::length, limits);
            for (int i = 0; i < lines.size() - 1; i++) {
                var line = lines.get(i);
                double total = line.words().stream().mapToInt(String::length).sum() * line.glyphScale()
                        + (line.words().size() - 1) * line.spaceWidth();
                assertEquals(80, total, 1e-6, line.toString());
                assertTrue(line.spaceWidth() >= 0.75 - 1e-9 && line.spaceWidth() <= 1.8 + 1e-9, line.toString());
                assertTrue(Math.abs(line.glyphScale() - 1) <= 0.03 + 1e-9, line.toString());
            }
        }
    }

    private static List<String> lines(String text, float width, boolean keepAll, boolean loose) {
        FontManager fonts = new FontManager().setLineBreakRules(keepAll, loose);
        StyledTextLayout layout = StyledTextLayout.layout(TextTagParser.parse(text), fonts, width, 20f, 1.2f,
                "#ffffff", false);
        return layout.getLines().stream()
                .map(line -> text.substring(line.startCharIndex(),
                        Math.min(text.length(), line.endCharIndex())).strip())
                .toList();
    }

    @Test
    void keepAllHoldsKoreanWordsTogether() {
        String text = "대한민국 사람들 대한민국 사람들";
        float width = 20f * 6;
        assertTrue(lines(text, width, false, false).stream().anyMatch(l -> !l.matches("(대한민국|사람들| )*")));
        for (String line : lines(text, width, true, false)) {
            assertTrue(line.matches("(대한민국|사람들| )*"), line);
        }
    }

    @Test
    void strictKinsokuKeepsSmallKanaOffTheLineStart() {
        String text = "ああああっああああーあああっああ";
        for (float width = 40; width < 200; width += 7) {
            for (String line : lines(text, width, false, false)) {
                assertTrue(line.isEmpty() || "っー".indexOf(line.charAt(0)) < 0, width + ": " + line);
            }
        }
        boolean looseBreaksBefore = false;
        for (float width = 40; width < 200; width += 7) {
            looseBreaksBefore |= lines(text, width, false, true).stream().anyMatch(l -> l.startsWith("っ"));
        }
        assertTrue(looseBreaksBefore);
    }

    @Test
    void configKeysAreParsed() {
        var script = VJavaParser.parse(java.nio.file.Path.of("main.vjava"),
                "config:\n    ko.wordBreak = \"keep-all\"\n    kinsoku = \"loose\"\n");
        assertTrue(script.toString().contains("keep-all") && script.toString().contains("loose"), script.toString());
    }

    private static StyledTextLayout plain(String text, FontManager fonts, float width) {
        return StyledTextLayout.layout(TextTagParser.parse(text), fonts, width, 20f, 1.2f, "#ffffff", false);
    }

    private static float width(String text, FontManager fonts) {
        return plain(text, fonts, 1000f).getLines().get(0).width();
    }

    @Test
    void adjacentFullwidthBracketsMoveTogetherByHalfAnEm() {
        FontManager fonts = new FontManager();
        float unsqueezed = width("」", fonts) + width("あ「", fonts) - width("あ", fonts);
        assertEquals(fonts.scaleFontSize(20f) / 2, unsqueezed - width("」「", fonts), 0.01);
    }

    @Test
    void hangingPunctuationLetsTheLastLetterEndFlush() {
        FontManager fonts = new FontManager();
        float width = plain("aaaa bbbb", fonts, 1000f).getLines().get(0).width();
        assertEquals(2, plain("aaaa bbbb.", fonts, width + 0.01f).getLines().size());
        fonts.setOpticalMarginAlignment(true);
        var hung = plain("aaaa bbbb.", fonts, width + 0.01f).getLines();
        assertEquals(1, hung.size());
        assertTrue(hung.get(0).width() > width);
    }
}

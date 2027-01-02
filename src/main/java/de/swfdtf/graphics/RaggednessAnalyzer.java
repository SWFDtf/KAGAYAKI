package de.swfdtf.graphics;

import java.util.List;

/**
 * Satzbild eines umgebrochenen Absatzes ({@code #2718}): wie ungleich die Zeilen sind und ob ein einzelnes Wort
 * allein in der ersten oder letzten Zeile steht.
 */
public final class RaggednessAnalyzer {

    /**
     * Befund.
     *
     * @param raggedness mittlere Abweichung der Zeilenfüllung ohne letzte Zeile, 0 (glatt) bis 1
     * @param widow letzte Zeile besteht aus einem einzelnen Wort
     * @param orphan erste Zeile besteht aus einem einzelnen Wort
     * @param lines Zeilenzahl
     */
    public record Result(float raggedness, boolean widow, boolean orphan, int lines) {
    }

    private RaggednessAnalyzer() {
    }

    /**
     * Misst einen Absatz.
     *
     * @param layout Umbruch des sichtbaren Texts
     * @param maxWidth Breite des Satzspiegels
     * @return Befund
     */
    public static Result analyze(StyledTextLayout layout, float maxWidth) {
        List<StyledTextLayout.TextLine> lines = layout.getLines();
        int count = lines.size();
        double mean = 0;
        for (int i = 0; i < count - 1; i++) {
            mean += lines.get(i).width() / maxWidth;
        }
        mean = count > 1 ? mean / (count - 1) : 0;
        double deviation = 0;
        for (int i = 0; i < count - 1; i++) {
            deviation += Math.abs(lines.get(i).width() / maxWidth - mean);
        }
        String text = layout.getRichText().plainText();
        return new Result(count > 1 ? (float) (deviation / (count - 1)) : 0,
                count > 1 && singleWord(text, lines.get(count - 1)),
                count > 1 && singleWord(text, lines.get(0)), count);
    }

    private static boolean singleWord(String text, StyledTextLayout.TextLine line) {
        int from = Math.clamp(line.startCharIndex(), 0, text.length());
        int to = Math.clamp(line.endCharIndex(), from, text.length());
        String content = text.substring(from, to).strip();
        return !content.isEmpty() && content.split("\\s+").length == 1;
    }
}

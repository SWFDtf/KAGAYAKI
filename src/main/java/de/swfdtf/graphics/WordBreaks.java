package de.swfdtf.graphics;

import java.text.BreakIterator;
import java.util.Arrays;
import java.util.Locale;

/**
 * Umbruchstellen innerhalb eines Wortes nach UAX #14 ({@code #2629}). Der Web-Build ersetzt diese Klasse, weil
 * dort die Eigenschaftstabelle als Ressource fehlt; Wörter bleiben im Browser wie bisher ganz.
 */
final class WordBreaks {

    private WordBreaks() {
    }

    /**
     * @param codepoints Wort
     * @return je Position {@code i} in {@code 1..length-1}, ob davor umbrochen werden darf
     */
    static boolean[] inside(int[] codepoints) {
        UnicodeLineBreaker.BreakKind[] kinds = UnicodeLineBreaker.classify(codepoints);
        boolean[] allowed = new boolean[codepoints.length];
        for (int i = 1; i < codepoints.length; i++) {
            // Am weichen Trennstrich bleibt das Wort ganz, sonst fehlte der sichtbare Strich.
            allowed[i] = kinds[i] != UnicodeLineBreaker.BreakKind.PROHIBITED && codepoints[i - 1] != 0x00AD;
        }
        thaiWords(codepoints, allowed);
        return allowed;
    }

    /** Thai schreibt ohne Leerzeichen; die Wortgrenzen kennt das Wörterbuch des JDK ({@code #2661}). */
    private static void thaiWords(int[] codepoints, boolean[] allowed) {
        if (Arrays.stream(codepoints).noneMatch(WordBreaks::isThai)) {
            return;
        }
        // Thai liegt in der Basisebene: ein Codepunkt je char, außer bei Zeichen außerhalb (Emoji).
        String text = new String(codepoints, 0, codepoints.length);
        BreakIterator words = BreakIterator.getWordInstance(Locale.of("th"));
        words.setText(text);
        for (int at = words.first(); at != BreakIterator.DONE; at = words.next()) {
            int index = text.codePointCount(0, at);
            if (index > 0 && index < codepoints.length && isThai(codepoints[index])
                    && isThai(codepoints[index - 1])) {
                allowed[index] = true;
            }
        }
    }

    private static boolean isThai(int cp) {
        return cp >= 0x0E01 && cp <= 0x0E5B;
    }
}

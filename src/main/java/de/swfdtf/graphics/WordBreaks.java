package de.swfdtf.graphics;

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
        return allowed;
    }
}

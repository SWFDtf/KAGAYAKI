package de.swfdtf.graphics;

/**
 * Das lange {@code ſ} im Fraktursatz ({@code #2779}), aktiv mit dem Feature {@code hist}.
 *
 * <p>Ein kleines {@code s} wird lang, wenn im Wort noch ein Buchstabe folgt; am Wortende bleibt es rund. Die
 * Silbengrenze im Wortinneren erkennt die Regel nicht: dort hält ein weicher Trennstrich oder ein
 * Nichtverbinder {@code U+200C} das {@code s} davor rund (Haus&#x7c;tür).</p>
 */
final class LongS {

    static final int LONG_S = 0x017F;

    private LongS() {
    }

    /**
     * @param codepoints Wort
     * @param at         Stelle im Wort
     * @return Zeichen an dieser Stelle im historischen Satz
     */
    static int apply(int[] codepoints, int at) {
        int cp = codepoints[at];
        return cp == 's' && at + 1 < codepoints.length && Character.isLetter(codepoints[at + 1]) ? LONG_S : cp;
    }
}

package de.swfdtf.ui;

import java.util.Locale;
import java.util.Set;

/**
 * Schreib- und Layoutrichtung der Oberfläche ({@code #2634}).
 */
public enum UiLayoutDirection {
    /** Links nach rechts. */
    LTR,
    /** Rechts nach links (Arabisch, Hebräisch, Persisch, Urdu …). */
    RTL;

    private static final Set<String> RTL_LANGUAGES = Set.of(
            "ar", "he", "iw", "fa", "ur", "ps", "sd", "ug", "yi", "dv", "ckb",
            "arabic", "arabisch", "hebrew", "hebräisch", "persian", "farsi", "urdu");

    /**
     * Leitet die Richtung aus einer Sprachkennung ab. Erkannt werden BCP-47-/POSIX-Kennungen ({@code ar_SA},
     * {@code ar-EG}, {@code he}) sowie ausgeschriebene Sprachnamen ({@code arabic}).
     *
     * @param language Sprachkennung, darf {@code null} sein
     * @return {@link #RTL} für rechts-nach-links-Sprachen, sonst {@link #LTR}
     */
    public static UiLayoutDirection forLanguage(String language) {
        if (language == null || language.isBlank()) {
            return LTR;
        }
        String normalized = language.trim().toLowerCase(Locale.ROOT).replace('_', '-');
        int dash = normalized.indexOf('-');
        String primary = dash > 0 ? normalized.substring(0, dash) : normalized;
        return RTL_LANGUAGES.contains(primary) ? RTL : LTR;
    }
}

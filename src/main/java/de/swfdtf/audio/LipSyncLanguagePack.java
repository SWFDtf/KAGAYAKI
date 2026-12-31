package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sprachprofil fürs Lip-Sync ({@code #2183}): Silbentrennung und Visem-Gewichte je Sprache. Japanisch trennt Moren
 * aus Kana oder Romaji; {@code FV} kommt dort nicht vor.
 */
public enum LipSyncLanguagePack {

    /** Deutsch. */
    GERMAN("[aeiouyäöü]+"),
    /** Englisch. */
    ENGLISH("[aeiouy]+"),
    /** Japanisch. */
    JAPANESE(""),
    /** Spanisch. */
    SPANISH("[aáeéiíoóuúü]+");

    private static final Pattern ROMAJI = Pattern.compile(
            "(?:ky|gy|sh|ch|ts|ny|hy|by|py|my|ry|j|[kgsztdnhbpmyrwf])?[aeiou]|n|([kstp])(?=\\1)");

    private final String vowels;

    LipSyncLanguagePack(String vowels) {
        this.vowels = vowels;
    }

    /**
     * Profil einer Locale.
     *
     * @param locale Sprache
     * @return Profil, Englisch als Ausweich
     */
    public static LipSyncLanguagePack forLocale(Locale locale) {
        return switch (locale.getLanguage()) {
            case "de" -> GERMAN;
            case "ja" -> JAPANESE;
            case "es" -> SPANISH;
            default -> ENGLISH;
        };
    }

    /**
     * Zerlegt einen Text in Sprecheinheiten (Silben, im Japanischen Moren).
     *
     * @param text Dialogtext
     * @return Einheiten in Reihenfolge
     */
    public List<String> units(String text) {
        List<String> units = new ArrayList<>();
        String lower = text.toLowerCase(Locale.ROOT);
        if (this == JAPANESE) {
            for (int i = 0; i < lower.length();) {
                int c = lower.codePointAt(i);
                if (c >= 0x3041 && c <= 0x30FF) {
                    // Kleine Kana (ゃゅょ) gehören zur vorigen Mora.
                    boolean small = "ぁぃぅぇぉゃゅょゎァィゥェォャュョヮ".indexOf(c) >= 0;
                    if (small && !units.isEmpty()) {
                        units.set(units.size() - 1, units.getLast() + Character.toString(c));
                    } else {
                        units.add(Character.toString(c));
                    }
                    i++;
                    continue;
                }
                Matcher mora = ROMAJI.matcher(lower).region(i, lower.length());
                if (mora.lookingAt()) {
                    units.add(mora.group());
                    i = mora.end();
                } else {
                    i++;
                }
            }
            return units;
        }
        Matcher nucleus = Pattern.compile(vowels).matcher(lower);
        while (nucleus.find()) {
            units.add(nucleus.group());
        }
        return units;
    }

    /**
     * Gewicht eines Visems in dieser Sprache.
     *
     * @param viseme Visem
     * @return {@code 0..1}; nicht vorkommende Formen haben {@code 0}
     */
    public float weight(Viseme viseme) {
        if (this == JAPANESE) {
            return switch (viseme) {
                case FV -> 0f;
                case O, WQ -> 0.7f;
                default -> 0.9f;
            };
        }
        return 1f;
    }
}

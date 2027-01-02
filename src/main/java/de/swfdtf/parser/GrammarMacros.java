package de.swfdtf.parser;

import java.util.Locale;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sprachregeln für eingesetzte Namen und Zitate: {@code {elision, fr, "de", [item]}} ({@code #2726}) und
 * {@code {q}…{/q}} mit den Anführungszeichen der aktiven Sprache ({@code #2724}).
 */
public final class GrammarMacros {

    private static final Pattern ELISION = Pattern.compile(
            "\\{elision,\\s*(fr|it),\\s*\"([\\p{L}]+)\",\\s*\\[([\\p{L}_][\\p{L}\\p{N}_]*)]}");
    private static final Pattern H_ASPIRE = Pattern.compile(
            "(?i)h(?:éros|aine|onte|aricot|ache|ameau|arpe|asard|aut|ibou|ollandais).*");

    private GrammarMacros() {
    }

    /**
     * Setzt Artikel und Präposition vor den Namen. Steht die Variable {@code <name>_gender} auf {@code f}
     * oder {@code female}, gilt die weibliche Form, sonst die männliche.
     *
     * @param text   Text mit Makros
     * @param lookup Variablenwerte
     * @return Text mit aufgelösten Makros
     */
    public static String elide(String text, Function<String, Object> lookup) {
        if (text == null || !text.contains("{elision,")) {
            return text;
        }
        Matcher m = ELISION.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            Object value = lookup.apply(m.group(3));
            if (value == null) {
                continue;
            }
            Object gender = lookup.apply(m.group(3) + "_gender");
            boolean female = gender != null && gender.toString().toLowerCase(Locale.ROOT).startsWith("f");
            String noun = value.toString();
            String phrase = m.group(1).equals("fr") ? french(m.group(2), noun, female)
                    : italian(m.group(2), noun, female);
            m.appendReplacement(out, Matcher.quoteReplacement(phrase));
        }
        return m.appendTail(out).toString();
    }

    private static boolean startsWithVowelSound(String noun) {
        return !noun.isEmpty() && "aàâeéèêëiîïoôuùûhAÀÂEÉÈÊIÎOÔUH".indexOf(noun.charAt(0)) >= 0
                && !H_ASPIRE.matcher(noun).matches();
    }

    private static String french(String word, String noun, boolean female) {
        boolean vowel = startsWithVowelSound(noun);
        return switch (word) {
            case "de" -> (vowel ? "de l'" : female ? "de la " : "du ") + noun;
            case "à" -> (vowel ? "à l'" : female ? "à la " : "au ") + noun;
            case "le", "la" -> (vowel ? "l'" : female ? "la " : "le ") + noun;
            case "que" -> (vowel ? "qu'" : "que ") + noun;
            default -> word + " " + noun;
        };
    }

    private static String italian(String word, String noun, boolean female) {
        String lower = noun.toLowerCase(Locale.ITALIAN);
        boolean vowel = !lower.isEmpty() && "aàeèéiìoòuù".indexOf(lower.charAt(0)) >= 0;
        boolean lo = !female && lower.matches("(z|gn|ps|x|y|s[^aeiouàèéìòù]).*");
        String stem = switch (word) {
            case "di" -> "del";
            case "in" -> "nel";
            case "a" -> "al";
            case "da" -> "dal";
            case "su" -> "sul";
            case "il", "lo", "la" -> "";
            default -> null;
        };
        if (stem == null) {
            return word + " " + noun;
        }
        String base = stem.isEmpty() ? "" : stem.substring(0, stem.length() - 1);
        if (vowel) {
            return base + "ll'".substring(stem.isEmpty() ? 1 : 0) + noun;
        }
        if (female) {
            return (stem.isEmpty() ? "la " : base + "lla ") + noun;
        }
        if (lo) {
            return (stem.isEmpty() ? "lo " : base + "llo ") + noun;
        }
        return (stem.isEmpty() ? "il " : stem + " ") + noun;
    }

    /**
     * Ersetzt {@code {q}} und {@code {/q}} je Verschachtelungstiefe; die dritte Ebene nimmt wieder die erste Form.
     *
     * @param text     Text mit Zitatmarken
     * @param language aktive Sprache
     * @return Text mit Anführungszeichen
     */
    public static String quotes(String text, String language) {
        if (text == null || !text.contains("{q}")) {
            return text;
        }
        String[] marks = switch (IcuPlatform.locale(language).getLanguage()) {
            case "de" -> new String[] {"„", "“", "‚", "‘"};
            case "fr" -> new String[] {"«\u202F", "\u202F»", "‹\u202F", "\u202F›"};
            case "ja" -> new String[] {"「", "」", "『", "』"};
            case "pl" -> new String[] {"„", "”", "«", "»"};
            default -> new String[] {"“", "”", "‘", "’"};
        };
        StringBuilder out = new StringBuilder(text.length());
        int depth = 0;
        for (int i = 0; i < text.length();) {
            if (text.startsWith("{q}", i)) {
                out.append(marks[depth++ % 2 * 2]);
                i += 3;
            } else if (text.startsWith("{/q}", i) && depth > 0) {
                out.append(marks[--depth % 2 * 2 + 1]);
                i += 4;
            } else {
                out.append(text.charAt(i++));
            }
        }
        return out.toString();
    }
}

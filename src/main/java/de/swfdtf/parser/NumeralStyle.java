package de.swfdtf.parser;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Ziffern passend zur Sprache und zum Setting ({@code #2777}): {@code [chapter:num]} im Text wird arabisch-indisch
 * oder, mit der Variablen {@code kanjiNumerals}, in Kanji geschrieben.
 */
final class NumeralStyle {

    private static final Pattern PLACEHOLDER = Pattern.compile("(?<!\\[)\\[\\s*([\\w.]+)\\s*:\\s*num\\s*\\]");
    private static final List<String> EASTERN_ARABIC = List.of("ar", "ar_eg", "ar_sa", "arabic", "arabisch");
    private static final String KANJI = "零一二三四五六七八九";

    private NumeralStyle() {
    }

    static String expand(String raw, String language, java.util.function.Function<String, Object> lookup) {
        if (raw.indexOf(":num") < 0 && !raw.contains("num]")) {
            return raw;
        }
        boolean kanji = String.valueOf(lookup.apply("kanjiNumerals")).equalsIgnoreCase("true");
        Matcher matcher = PLACEHOLDER.matcher(raw);
        StringBuilder out = new StringBuilder();
        while (matcher.find()) {
            Object value = lookup.apply(matcher.group(1));
            String text = value == null ? matcher.group() : format(value, language, kanji);
            matcher.appendReplacement(out, Matcher.quoteReplacement(text));
        }
        return matcher.appendTail(out).toString();
    }

    static String format(Object value, String language, boolean kanji) {
        String plain = String.valueOf(value);
        if (kanji && (value instanceof Integer || value instanceof Long)) {
            long number = ((Number) value).longValue();
            return number >= 0 && number < 100_000_000L ? kanji(number) : plain;
        }
        if (!EASTERN_ARABIC.contains(language.replace('-', '_').toLowerCase(java.util.Locale.ROOT))) {
            return plain;
        }
        StringBuilder digits = new StringBuilder(plain.length());
        plain.chars().forEach(c -> digits.append(c >= '0' && c <= '9' ? (char) ('\u0660' + c - '0') : (char) c));
        return digits.toString();
    }

    /** Bis 99 999 999; die Eins vor 十, 百 und 千 entfällt, vor 万 bleibt sie. */
    private static String kanji(long number) {
        if (number == 0) {
            return KANJI.substring(0, 1);
        }
        if (number >= 10_000) {
            return kanji(number / 10_000) + "万" + (number % 10_000 == 0 ? "" : kanji(number % 10_000));
        }
        StringBuilder out = new StringBuilder();
        int unit = 1000;
        for (String mark : new String[] {"千", "百", "十", ""}) {
            int digit = (int) (number / unit % 10);
            if (digit > 0) {
                if (digit > 1 || mark.isEmpty()) {
                    out.append(KANJI.charAt(digit));
                }
                out.append(mark);
            }
            unit /= 10;
        }
        return out.toString();
    }
}

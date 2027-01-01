package de.swfdtf.parser;

import java.util.Map;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Setzt {@code {x, number|date|time|list, …}} in Dialogtexten ein ({@code #2672}, {@code #2673}). Unbekannte
 * Variablen und ungültige Muster bleiben stehen.
 */
public final class IcuValueBlocks {

    private static final Pattern BLOCK = Pattern.compile(
            "(?<!\\{)\\{\\s*([\\p{L}_][\\w.]*)\\s*,\\s*(?:number|date|time|list)\\s*(?:,[^{}]*)?}");

    private IcuValueBlocks() {
    }

    /**
     * Setzt Zahlen, Daten und Listen ein.
     *
     * @param text Dialogtext
     * @param language aktive Sprache
     * @param lookup Variablenwerte
     * @return Text mit eingesetzten Werten
     */
    public static String expand(String text, String language, Function<String, Object> lookup) {
        if (text == null || text.indexOf(',') < 0) {
            return text;
        }
        Matcher m = BLOCK.matcher(text);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            Object value = lookup.apply(m.group(1));
            String replacement = m.group();
            if (value != null) {
                try {
                    replacement = IcuMessageCompiler.compile(m.group(), IcuPlatform.locale(language))
                            .format(Map.of(m.group(1), value));
                } catch (IllegalArgumentException invalid) {
                    replacement = m.group();
                }
            }
            m.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        return m.appendTail(out).toString();
    }
}

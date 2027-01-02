package de.swfdtf.parser;

import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Sprachkorrekte Aufzählungen ({@code #2673}): {@code and}, {@code or} und {@code unit}.
 *
 * <p>Deckt DE, EN, FR, ES, IT, PT, NL, PL, RU, JA und ZH ab; andere Sprachen erhalten reine Kommas.
 * Das JDK 21 bringt keinen {@code ListFormat} mit, deshalb steht die Tabelle hier.</p>
 */
public final class IcuListFormat {

    private IcuListFormat() {
    }

    /**
     * Verbindet die Elemente.
     *
     * @param items Elemente
     * @param locale Sprache
     * @param type {@code and}, {@code or} oder {@code unit}
     * @return Aufzählung, leer bei keinem Element
     * @throws IllegalArgumentException bei unbekanntem Typ
     */
    public static String format(List<String> items, Locale locale, String type) {
        Objects.requireNonNull(items, "items");
        Objects.requireNonNull(locale, "locale");
        if (!"and".equals(type) && !"or".equals(type) && !"unit".equals(type)) {
            throw new IllegalArgumentException("Unbekannter Listentyp: " + type);
        }
        String lang = locale.getLanguage();
        boolean cjk = "ja".equals(lang) || "zh".equals(lang);
        String separator = ", ";
        if (cjk) {
            separator = "unit".equals(type) ? " " : "、";
        }
        String last = separator;
        String pair = separator;
        if (!"unit".equals(type)) {
            boolean and = "and".equals(type);
            String word = switch (lang) {
                case "de" -> and ? "und" : "oder";
                case "en" -> and ? "and" : "or";
                case "fr" -> and ? "et" : "ou";
                case "es" -> and ? "y" : "o";
                case "it" -> and ? "e" : "o";
                case "pt" -> and ? "e" : "ou";
                case "nl" -> and ? "en" : "of";
                case "pl" -> and ? "i" : "lub";
                case "ru" -> and ? "и" : "или";
                default -> null;
            };
            if (word != null) {
                pair = " " + word + " ";
                // Englisch setzt ab drei Elementen das Oxford-Komma.
                last = "en".equals(lang) ? ", " + word + " " : pair;
            } else if ("zh".equals(lang)) {
                pair = and ? "和" : "或";
                last = pair;
            } else if ("ja".equals(lang) && !and) {
                pair = "または";
                last = pair;
            }
        }
        int n = items.size();
        if (n == 0) {
            return "";
        }
        if (n == 2) {
            return items.get(0) + pair + items.get(1);
        }
        StringBuilder out = new StringBuilder(items.get(0));
        for (int i = 1; i < n; i++) {
            out.append(i == n - 1 ? last : separator).append(items.get(i));
        }
        return out.toString();
    }
}

package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Abfragesprache {@code rarity:epic tag:fire level>=10} ({@code #1926}). Fehlerhafte Tokens werden einzeln markiert
 * und beim Filtern übersprungen; die übrigen gelten weiter. Freie Wörter suchen im Feld {@code name}.
 */
public final class StructuredQuery {

    private static final Pattern TOKEN = Pattern.compile("\\S*?\"[^\"]*\"?\\S*|\\S+");
    private static final Pattern FIELD = Pattern.compile("^([\\p{L}_][\\p{L}\\p{N}_.]*)([:=<>!~]+)(.*)$");
    private static final List<String> OPERATORS = List.of(":", "=", "!=", ">", ">=", "<", "<=");

    /**
     * Ein Token mit Quellposition.
     *
     * @param start         Anfang im Text
     * @param end           Ende (exklusiv)
     * @param field         Feldname oder leer bei freiem Wort
     * @param operator      Operator oder leer
     * @param value         Wert ohne Anführungszeichen
     * @param operatorStart Anfang des Operators oder -1
     * @param error         Fehlertext oder {@code null}
     */
    public record Token(int start, int end, String field, String operator, String value, int operatorStart,
                        String error) {

        /**
         * Gültigkeit.
         *
         * @return {@code true} ohne Fehler
         */
        public boolean valid() {
            return error == null;
        }
    }

    private final List<Token> tokens;

    private StructuredQuery(List<Token> tokens) {
        this.tokens = tokens;
    }

    /**
     * Zerlegt eine Abfrage.
     *
     * @param text Eingabe
     * @return geparste Abfrage
     */
    public static StructuredQuery parse(String text) {
        List<Token> out = new ArrayList<>();
        Matcher m = TOKEN.matcher(text);
        while (m.find()) {
            String raw = m.group();
            Matcher f = FIELD.matcher(raw);
            if (!f.matches()) {
                String error = raw.matches("^[:=<>!~].*") ? "Feldname fehlt" : null;
                out.add(new Token(m.start(), m.end(), "", "", unquote(raw), -1, error));
                continue;
            }
            String op = f.group(2);
            String value = unquote(f.group(3));
            String error = null;
            if (!OPERATORS.contains(op)) {
                error = "Unbekannter Operator " + op;
            } else if (value.isEmpty()) {
                error = "Wert fehlt";
            } else if ((op.startsWith(">") || op.startsWith("<")) && number(value) == null) {
                error = "Zahl erwartet";
            }
            out.add(new Token(m.start(), m.end(), f.group(1), op, value, m.start() + f.start(2), error));
        }
        return new StructuredQuery(List.copyOf(out));
    }

    private static String unquote(String s) {
        return s.replace("\"", "");
    }

    private static Double number(String s) {
        try {
            double d = Double.parseDouble(s);
            return Double.isFinite(d) ? d : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    /**
     * Tokens in Textreihenfolge.
     *
     * @return Tokens
     */
    public List<Token> tokens() {
        return tokens;
    }

    /**
     * Prüft einen Datensatz; Sammlungen (z. B. Tags) passen, wenn ein Element passt.
     *
     * @param item Feldname zu Wert
     * @return {@code true}, wenn alle gültigen Tokens passen
     */
    public boolean matches(Map<String, ?> item) {
        for (Token t : tokens) {
            if (!t.valid()) {
                continue;
            }
            Object actual = item.get(t.field().isEmpty() ? "name" : t.field());
            boolean hit;
            if (t.field().isEmpty()) {
                hit = actual != null && lower(actual).contains(t.value().toLowerCase(Locale.ROOT));
            } else if ("!=".equals(t.operator())) {
                hit = values(actual).stream().noneMatch(v -> equalsValue(v, t.value()));
            } else {
                hit = values(actual).stream().anyMatch(v -> compare(v, t));
            }
            if (!hit) {
                return false;
            }
        }
        return true;
    }

    private static Collection<?> values(Object actual) {
        if (actual == null) {
            return List.of();
        }
        return actual instanceof Collection<?> c ? c : List.of(actual);
    }

    private static String lower(Object o) {
        return o.toString().toLowerCase(Locale.ROOT);
    }

    private static boolean equalsValue(Object actual, String expected) {
        Double a = number(actual.toString());
        Double b = number(expected);
        if (a != null && b != null) {
            return a.doubleValue() == b.doubleValue();
        }
        return actual.toString().equalsIgnoreCase(expected);
    }

    private static boolean compare(Object actual, Token t) {
        if (":".equals(t.operator()) || "=".equals(t.operator())) {
            return equalsValue(actual, t.value());
        }
        Double a = number(actual.toString());
        if (a == null) {
            return false;
        }
        double b = number(t.value());
        return switch (t.operator()) {
            case ">" -> a > b;
            case ">=" -> a >= b;
            case "<" -> a < b;
            default -> a <= b;
        };
    }
}

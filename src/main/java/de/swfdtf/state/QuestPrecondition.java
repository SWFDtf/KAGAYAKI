package de.swfdtf.state;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Predicate;

/**
 * Bedingungs-Gate einer {@link QuestGraph}-Kante ({@code #4026}), ausgewertet gegen den {@link StateStore}.
 *
 * <p>Textform ({@link #parse(String)}): durch {@code &&} verknüpfte Terme {@code key}, {@code !key},
 * {@code key >= n}, {@code key > n}, {@code key <= n}, {@code key < n}, {@code key == wert},
 * {@code key != wert}; leer oder {@code true} = immer.</p>
 */
public interface QuestPrecondition {

    /**
     * Wertet die Bedingung aus.
     *
     * @param state Spielzustand
     * @return {@code true}, wenn erfüllt
     */
    boolean test(StateStore state);

    /**
     * Liefert die kanonische Textform.
     *
     * @return Text
     */
    String describe();

    /**
     * Immer erfüllte Bedingung.
     *
     * @return Bedingung
     */
    static QuestPrecondition always() {
        return of("true", s -> true);
    }

    /**
     * Erfüllt, wenn {@code key} wahr ist.
     *
     * @param key Variablenname
     * @return Bedingung
     */
    static QuestPrecondition flag(String key) {
        return of(key, s -> s.getBoolean(key, false));
    }

    /**
     * Erfüllt, wenn {@code key} nicht wahr ist.
     *
     * @param key Variablenname
     * @return Bedingung
     */
    static QuestPrecondition notFlag(String key) {
        return of("!" + key, s -> !s.getBoolean(key, false));
    }

    /**
     * Numerischer Vergleich.
     *
     * @param key      Variablenname
     * @param operator {@code >=}, {@code >}, {@code <=} oder {@code <}
     * @param value    Vergleichswert
     * @return Bedingung
     */
    static QuestPrecondition compare(String key, String operator, double value) {
        String text = key + " " + operator + " " + formatNumber(value);
        return switch (operator) {
            case ">=" -> of(text, s -> s.getDouble(key, 0.0) >= value);
            case ">" -> of(text, s -> s.getDouble(key, 0.0) > value);
            case "<=" -> of(text, s -> s.getDouble(key, 0.0) <= value);
            case "<" -> of(text, s -> s.getDouble(key, 0.0) < value);
            default -> throw new IllegalArgumentException("Unbekannter Operator: " + operator);
        };
    }

    /**
     * Gleichheit über die Textform des Werts.
     *
     * @param key    Variablenname
     * @param value  erwarteter Wert
     * @param negate {@code true} für Ungleichheit
     * @return Bedingung
     */
    static QuestPrecondition equalsValue(String key, String value, boolean negate) {
        return of(key + (negate ? " != " : " == ") + value,
                s -> value.equals(s.getString(key, "")) != negate);
    }

    /**
     * Konjunktion.
     *
     * @param terms Teilbedingungen
     * @return Bedingung
     */
    static QuestPrecondition all(List<QuestPrecondition> terms) {
        List<QuestPrecondition> copy = List.copyOf(terms);
        if (copy.isEmpty()) {
            return always();
        }
        if (copy.size() == 1) {
            return copy.get(0);
        }
        List<String> parts = new ArrayList<>();
        for (QuestPrecondition t : copy) {
            parts.add(t.describe());
        }
        return of(String.join(" && ", parts), s -> {
            for (QuestPrecondition t : copy) {
                if (!t.test(s)) {
                    return false;
                }
            }
            return true;
        });
    }

    /**
     * Parst die Textform.
     *
     * @param text Bedingungstext
     * @return Bedingung
     * @throws IllegalArgumentException bei Syntaxfehlern
     */
    static QuestPrecondition parse(String text) {
        String trimmed = text == null ? "" : text.trim();
        if (trimmed.isEmpty() || "true".equals(trimmed)) {
            return always();
        }
        List<QuestPrecondition> terms = new ArrayList<>();
        for (String raw : trimmed.split("&&")) {
            String term = raw.trim();
            if (term.isEmpty()) {
                throw new IllegalArgumentException("Leerer Term in Bedingung: " + text);
            }
            terms.add(parseTerm(term));
        }
        return all(terms);
    }

    private static QuestPrecondition parseTerm(String term) {
        for (String op : new String[] {">=", "<=", "==", "!=", ">", "<"}) {
            int idx = term.indexOf(op);
            if (idx > 0) {
                String key = requireKey(term.substring(0, idx).trim(), term);
                String value = term.substring(idx + op.length()).trim();
                if (value.isEmpty()) {
                    throw new IllegalArgumentException("Fehlender Wert in Bedingung: " + term);
                }
                if ("==".equals(op) || "!=".equals(op)) {
                    return equalsValue(key, value, "!=".equals(op));
                }
                try {
                    return compare(key, op, Double.parseDouble(value));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Zahl erwartet in Bedingung: " + term, e);
                }
            }
        }
        if (term.startsWith("!")) {
            return notFlag(requireKey(term.substring(1).trim(), term));
        }
        return flag(requireKey(term, term));
    }

    private static String requireKey(String key, String term) {
        if (!key.matches("[A-Za-z_][A-Za-z0-9_.]*")) {
            throw new IllegalArgumentException("Ungültiger Variablenname in Bedingung: " + term);
        }
        return key;
    }

    private static String formatNumber(double value) {
        return value == Math.rint(value) && Math.abs(value) < 1e15 ? Long.toString((long) value)
                : Double.toString(value);
    }

    private static QuestPrecondition of(String text, Predicate<StateStore> predicate) {
        Objects.requireNonNull(predicate, "predicate");
        return new QuestPrecondition() {
            @Override
            public boolean test(StateStore state) {
                return predicate.test(state);
            }

            @Override
            public String describe() {
                return text;
            }

            @Override
            public String toString() {
                return text;
            }
        };
    }
}

package de.swfdtf.parser;

/**
 * Ergebnis von {@code .get?(index)} im Ausdrucks-Evaluator ({@code #1072}).
 *
 * @param present ob ein Wert vorhanden ist
 * @param value   Wert (bei {@code Option.None} {@code null})
 */
public record VJavaOption(boolean present, Object value) {

    /** Der leere Wert {@code Option.None}. */
    public static final VJavaOption NONE = new VJavaOption(false, null);

    @Override
    public String toString() {
        return present ? "Option.Some(" + value + ")" : "Option.None";
    }
}

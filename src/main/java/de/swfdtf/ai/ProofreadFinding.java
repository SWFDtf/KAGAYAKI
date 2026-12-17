package de.swfdtf.ai;

/**
 * Fund des Lektorats ({@code #6038}).
 *
 * @param line Zeilennummer ab 1
 * @param column Spalte in der Quellzeile (ab 0)
 * @param length Länge des beanstandeten Abschnitts
 * @param category Art des Fundes
 * @param message Begründung
 * @param suggestion Ersatztext oder {@code null}, wenn nur ein Hinweis möglich ist
 */
public record ProofreadFinding(int line, int column, int length, Category category, String message,
                               String suggestion) {

    /** Art eines Fundes. */
    public enum Category {
        /** Rechtschreibung. */
        SPELLING,
        /** Grammatik und Kommasetzung. */
        GRAMMAR,
        /** Zeichensetzung, Leerzeichen, Großschreibung. */
        TYPOGRAPHY,
        /** Wortwiederholung. */
        REPETITION
    }
}

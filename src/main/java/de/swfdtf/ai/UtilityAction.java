package de.swfdtf.ai;

import java.util.List;
import java.util.Objects;

/**
 * Kandidaten-Aktion der Utility-AI ({@code #4432}).
 *
 * @param name           Name
 * @param rank           Prioritätsklasse (erste Bewertungsstufe: höherer Rang mit Score {@code > 0} gewinnt)
 * @param weight         Gewicht des Scores ({@code > 0})
 * @param considerations Considerations
 */
public record UtilityAction(String name, int rank, double weight, List<Consideration> considerations) {

    /**
     * Eine Consideration: Eingabewert, Normierungsbereich und Antwortkurve.
     *
     * @param input Index im Eingabevektor
     * @param min   Wert, der auf {@code 0} abgebildet wird
     * @param max   Wert, der auf {@code 1} abgebildet wird
     * @param curve Antwortkurve
     */
    public record Consideration(int input, double min, double max, UtilityCurve curve) {

        /**
         * Prüft die Parameter.
         *
         * @param input Eingabeindex
         * @param min   Untergrenze
         * @param max   Obergrenze
         * @param curve Kurve
         */
        public Consideration {
            Objects.requireNonNull(curve, "curve");
            if (input < 0 || !(max > min)) {
                throw new IllegalArgumentException("invalid consideration range or input");
            }
        }
    }

    /**
     * Prüft die Parameter.
     *
     * @param name           Name
     * @param rank           Rang
     * @param weight         Gewicht
     * @param considerations Considerations
     */
    public UtilityAction {
        Objects.requireNonNull(name, "name");
        considerations = List.copyOf(considerations);
        if (!(weight > 0)) {
            throw new IllegalArgumentException("weight must be positive");
        }
    }
}

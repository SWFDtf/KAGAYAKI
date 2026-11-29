package de.swfdtf.narrative;

import java.util.Objects;

/**
 * Zeitbegrenzte Auswahl ({@code #4226}): Menü mit Antworttimer {@code timeout(ms)} und Fallback-Kante.
 *
 * @param choiceId      Kennung der Auswahl
 * @param timeoutMillis Antwortzeit in Millisekunden Spielzeit ({@code > 0})
 * @param fallback      Kante, die bei Ablauf gewählt wird
 */
public record TimedChoice(String choiceId, long timeoutMillis, ChoiceEdge fallback) {

    /** Prüft die Komponenten. */
    public TimedChoice {
        Objects.requireNonNull(choiceId, "choiceId");
        Objects.requireNonNull(fallback, "fallback");
        if (timeoutMillis <= 0) {
            throw new IllegalArgumentException("timeoutMillis muss > 0 sein");
        }
    }

    /**
     * Erzeugt die Auswahl aus einer {@link ChoiceEdge.Kind#TIMEOUT}-Kante des Story-Graphen.
     *
     * @param choiceId    Kennung der Auswahl
     * @param timeoutEdge Timeout-Kante mit Text {@code timeout(ms)}
     * @return zeitbegrenzte Auswahl
     */
    public static TimedChoice fromTimeoutEdge(String choiceId, ChoiceEdge timeoutEdge) {
        return new TimedChoice(choiceId, timeoutEdge.timeoutMillis(), timeoutEdge);
    }
}

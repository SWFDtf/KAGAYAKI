package de.swfdtf.ui;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Lernt lokal aus Aktionsfolgen, welche Aktion typischerweise auf eine andere folgt ({@code #1417}).
 *
 * <p>Das Modell zählt Übergänge {@code von -> nach} in einer Häufigkeitstabelle. Gleichstände werden
 * lexikografisch aufgelöst, damit das Ergebnis reproduzierbar bleibt. Es gibt keinerlei Telemetrie oder
 * Netzwerkzugriff; die Daten bleiben im Speicher des Prozesses.</p>
 */
public final class AdaptiveToolSuggester {

    private final Map<String, Map<String, Integer>> transitions = new LinkedHashMap<>();
    private String previous;

    /** Erzeugt ein leeres Modell ohne gelernte Übergänge. */
    public AdaptiveToolSuggester() {
        // Standardzustand: keine Übergänge, keine vorherige Aktion.
    }

    /**
     * Registriert den Übergang von der zuletzt beobachteten Aktion zu {@code action}.
     *
     * @param action ausgeführte Aktion, nicht leer
     */
    public void recordAction(String action) {
        Objects.requireNonNull(action, "action");
        if (action.isBlank()) {
            throw new IllegalArgumentException("action darf nicht leer sein");
        }
        if (previous != null) {
            transitions.computeIfAbsent(previous, ignored -> new LinkedHashMap<>())
                    .merge(action, 1, Integer::sum);
        }
        previous = action;
    }

    /** Vergisst die zuletzt beobachtete Aktion, ohne die gelernten Übergänge zu verwerfen. */
    public void resetSequence() {
        previous = null;
    }

    /**
     * Liefert die Anzahl beobachteter Übergänge {@code from -> to}.
     *
     * @param from Ausgangsaktion
     * @param to   Folgeaktion
     * @return Häufigkeit, {@code 0} wenn unbekannt
     */
    public int transitionCount(String from, String to) {
        return transitions.getOrDefault(from, Map.of()).getOrDefault(to, 0);
    }

    /**
     * Ordnet die Folgeaktionen nach Häufigkeit absteigend, bei Gleichstand alphabetisch.
     *
     * @param from Ausgangsaktion
     * @return geordnete Folgeaktionen, leer wenn keine Übergänge bekannt sind
     */
    public List<String> rank(String from) {
        Map<String, Integer> row = transitions.getOrDefault(from, Map.of());
        List<String> ordered = new ArrayList<>(row.keySet());
        ordered.sort(Comparator.<String>comparingInt(row::get).reversed().thenComparing(Comparator.naturalOrder()));
        return ordered;
    }

    /**
     * Liefert die wahrscheinlichste Folgeaktion, die hervorgehoben werden soll.
     *
     * @param from Ausgangsaktion
     * @return beste Folgeaktion oder leer
     */
    public Optional<String> topSuggestion(String from) {
        List<String> ranked = rank(from);
        return ranked.isEmpty() ? Optional.empty() : Optional.of(ranked.get(0));
    }
}

package de.swfdtf.ai;

import java.util.List;

/**
 * Ergebnis einer GOAP-Planung ({@code #4425}).
 *
 * @param actions  Aktionen in Ausführungsreihenfolge (leer, wenn das Ziel schon erfüllt ist)
 * @param cost     Gesamtkosten
 * @param expanded Anzahl expandierter Suchknoten
 */
public record GoapPlan(List<GoapAction> actions, int cost, int expanded) {

    /**
     * Kopiert die Aktionsliste defensiv.
     *
     * @param actions  Aktionen
     * @param cost     Gesamtkosten
     * @param expanded expandierte Knoten
     */
    public GoapPlan {
        actions = List.copyOf(actions);
    }
}

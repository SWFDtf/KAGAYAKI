package de.swfdtf.ai;

/**
 * Ausführung von Blatt-Knoten (Bedingungen und Aktionen) eines Behavior-Trees ({@code #4422}). Implementierungen
 * sollen pro Aufruf nicht allokieren, damit der Tick allokationsfrei bleibt.
 */
@FunctionalInterface
public interface BtLeafHandler {

    /**
     * Führt ein Blatt für einen Agenten aus.
     *
     * @param agent  Agentenindex
     * @param leafId anwendungsdefinierte Blatt-Kennung
     * @param action {@code true} für Aktionen, {@code false} für Bedingungen
     * @return Ergebnis (Bedingungen liefern nur {@code SUCCESS}/{@code FAILURE})
     */
    BtStatus execute(int agent, int leafId, boolean action);

    /**
     * Wird aufgerufen, wenn eine laufende Aktion abgebrochen wird ({@code #4429}); Vorgabe: nichts.
     *
     * @param agent  Agentenindex
     * @param leafId Blatt-Kennung der Aktion
     */
    default void abort(int agent, int leafId) {
    }
}

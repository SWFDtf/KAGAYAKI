package de.swfdtf.ecs;

/**
 * Feste Ausführungsstufen der deterministischen System-Pipeline ({@code #3437}) in Ausführungsreihenfolge.
 *
 * <p>Zwischen zwei Stufen liegt jeweils eine Sync-Barriere: Alle Systeme der Stufe sind beendet und alle in der
 * Stufe aufgezeichneten {@link CommandBuffer}-Kommandos wurden in die Welt geflusht, bevor die nächste Stufe
 * beginnt ({@link PhasePipeline}).</p>
 */
public enum SystemPhase {
    /** Eingaben einsammeln und in Komponenten/Ressourcen übertragen. */
    INPUT,
    /** Simulation mit festem Zeitschritt (Physik, Netcode). */
    FIXED_UPDATE,
    /** Spiellogik. */
    LOGIC,
    /** Nachgelagerte Logik (Transform-Propagation, Constraints). */
    POST_LOGIC,
    /** Extraktion der Render-Daten (Snapshots für den Render-Thread). */
    RENDER_EXTRACT,
    /** Aufräumen (Despawns, Event-Puffer leeren). */
    CLEANUP
}

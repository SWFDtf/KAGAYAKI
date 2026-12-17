package de.swfdtf.ai;

/**
 * Beobachter der Behavior-Tree-Auswertung ({@code #4431}). Knoten werden über ihren Index in Vorordnung benannt
 * (Wurzel = 0). Ohne Beobachter entsteht kein Zusatzaufwand.
 */
public interface BtTracer {

    /**
     * Wird unmittelbar vor der Auswertung eines Knotens aufgerufen; darf blockieren (Breakpoint).
     *
     * @param agent Agentenindex
     * @param node  Knotenindex
     */
    void beforeNode(int agent, int node);

    /**
     * Wird nach der Auswertung eines Knotens aufgerufen.
     *
     * @param agent  Agentenindex
     * @param node   Knotenindex
     * @param status Ergebnis
     */
    void afterNode(int agent, int node, BtStatus status);

    /**
     * Wird für jeden abgebrochenen laufenden Knoten aufgerufen.
     *
     * @param agent Agentenindex
     * @param node  Knotenindex
     */
    void aborted(int agent, int node);

    /**
     * Wird am Ende eines Ticks aufgerufen.
     *
     * @param agent         Agentenindex
     * @param durationNanos Dauer des Ticks
     */
    void tickFinished(int agent, long durationNanos);
}

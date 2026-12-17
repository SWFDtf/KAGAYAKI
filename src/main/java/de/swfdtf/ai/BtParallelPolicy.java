package de.swfdtf.ai;

/**
 * Abschlussregel eines Parallel-Knotens ({@code #4429}).
 */
public enum BtParallelPolicy {
    /** Erfolg, sobald ein Kind erfolgreich ist; Fehlschlag erst, wenn alle Kinder fehlgeschlagen sind. */
    REQUIRE_ONE,
    /** Erfolg, wenn alle Kinder erfolgreich sind; Fehlschlag beim ersten fehlgeschlagenen Kind. */
    REQUIRE_ALL
}

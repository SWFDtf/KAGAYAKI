package de.swfdtf.physics;

/**
 * Wählbarer Löser-Modus einer {@link PhysicsWorld} ({@code #3642}).
 */
public enum SolverMode {

    /** Sequential Impulses / PGS mit persistenten Manifolds (Standard). */
    SEQUENTIAL_IMPULSE,

    /**
     * Extended Position-Based Dynamics: Substepping, positionsbasierte Kontakte und Kugelgelenke mit physikalisch
     * skalierter Nachgiebigkeit {@code alpha / h²}, Geschwindigkeiten aus Positionsdifferenzen. Sehr stabil bei hohen
     * Massenverhältnissen und langen Ketten. Scharnier- und Schubgelenke werden positionsbasiert (hart) projiziert,
     * Motoren und Geschwindigkeits-Limits dieser Gelenke entfallen.
     */
    XPBD
}

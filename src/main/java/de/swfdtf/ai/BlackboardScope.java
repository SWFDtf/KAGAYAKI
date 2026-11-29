package de.swfdtf.ai;

/**
 * Gültigkeitsbereiche der Blackboard-Hierarchie vom spezifischsten zum allgemeinsten ({@code #4423}).
 */
public enum BlackboardScope {
    /** Einzelner Agent. */
    ENTITY,
    /** Trupp. */
    SQUAD,
    /** Fraktion. */
    FACTION,
    /** Ganze Welt. */
    GLOBAL
}

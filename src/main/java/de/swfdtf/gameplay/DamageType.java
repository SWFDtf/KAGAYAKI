package de.swfdtf.gameplay;

/**
 * Schadenstyp ({@code #4035}). {@link #TRUE} umgeht die {@link DamageTypeMatrix} vollständig.
 */
public enum DamageType {
    /** Körperlicher Schaden. */
    PHYSICAL,
    /** Feuerschaden. */
    FIRE,
    /** Eisschaden. */
    ICE,
    /** Blitzschaden. */
    LIGHTNING,
    /** Wahrer Schaden, unabhängig von Affinitäten. */
    TRUE
}

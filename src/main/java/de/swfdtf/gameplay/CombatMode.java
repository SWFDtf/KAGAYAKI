package de.swfdtf.gameplay;

/** Ablaufmodus der {@link CombatEngine} ({@code #4025}). */
public enum CombatMode {
    /** Rundenbasiert: Initiative-Queue je Runde (Geschwindigkeit absteigend, ID aufsteigend). */
    TURN_BASED,
    /** Active-Time-Battle/Echtzeit: feste Ticks füllen Leisten um die Geschwindigkeit; voll = handlungsbereit. */
    ATB
}

package de.swfdtf.gameplay;

/**
 * Konkrete Kampfzustände ({@code #4037}).
 */
public enum StatusKind {
    /** Brennen: Schaden über Zeit (DoT). */
    BURN,
    /** Bluten: Schaden über Zeit (DoT). */
    BLEED,
    /** Betäubung: überspringt die nächste Aktion. */
    STUN,
    /** Schlaf: überspringt Aktionen, bricht bei Schaden sofort ab. */
    SLEEP,
    /** Schweigen: verhindert Skills, Grundangriffe bleiben erlaubt. */
    SILENCE
}

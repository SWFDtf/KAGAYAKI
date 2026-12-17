package de.swfdtf.gameplay;

/**
 * Zeiteinheit der Laufzeit eines temporären Effekts ({@code #4033}).
 */
public enum DurationUnit {
    /** Laufzeit in Sekunden, reduziert durch {@link BuffManager#tick(double)}. */
    SECONDS,
    /** Laufzeit in Runden, reduziert durch {@link BuffManager#endRound()}. */
    ROUNDS
}

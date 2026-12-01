package de.swfdtf.state;

/**
 * Deklarative Konfliktregel für eine Spielvariable beim Drei-Wege-Merge zweier Geräte ({@code #2236}).
 * Angewendet wird die Regel nur bei echtem Konflikt (beide Seiten haben das Feld unterschiedlich geändert).
 */
public enum FieldMergePolicy {
    /** Last-Writer-Wins: kausal neuere Vektoruhr, bei Nebenläufigkeit der spätere Zeitstempel. */
    LWW,
    /** Der höhere Wert gewinnt (Zahlen numerisch, sonst natürliche Ordnung). */
    MAX,
    /** Vereinigung beider Mengen/Listen. */
    SET_UNION,
    /** Zähler: Basis plus beide Zuwächse ({@code b + (l - b) + (r - b)}). */
    COUNTER_SUM,
    /** Nicht automatisch auflösbar; der Nutzer entscheidet (siehe {@link ConflictQuarantineStore}). */
    PROMPT_USER
}

package de.swfdtf.narrative;

/** Definiertes Ergebnis eines Kombinationsversuchs ({@code #4231}). */
public enum HintCode {
    /** Neue Erkenntnis gewonnen. */
    SUCCESS,
    /** Weniger als zwei verschiedene Hinweise. */
    TOO_FEW,
    /** Mindestens eine ID ist unbekannt. */
    UNKNOWN_CLUE,
    /** Mindestens ein Hinweis wurde noch nicht gefunden. */
    NOT_DISCOVERED,
    /** Richtige Richtung, aber es fehlt noch mindestens ein Hinweis. */
    INCOMPLETE,
    /** Die Auswahl enthält eine gültige Kombination plus Überflüssiges. */
    SURPLUS,
    /** Keine Regel passt. */
    NO_MATCH,
    /** Die Erkenntnis ist bereits bekannt. */
    ALREADY_DEDUCED
}

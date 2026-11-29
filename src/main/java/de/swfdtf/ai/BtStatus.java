package de.swfdtf.ai;

/**
 * Ergebnis einer Behavior-Tree-Auswertung ({@code #4422}).
 */
public enum BtStatus {
    /** Knoten erfolgreich abgeschlossen. */
    SUCCESS,
    /** Knoten fehlgeschlagen. */
    FAILURE,
    /** Knoten läuft im nächsten Tick weiter. */
    RUNNING
}

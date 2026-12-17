package de.swfdtf.gameplay;

/**
 * Regel, wie sich eine erneute Anwendung desselben Buffs verhält ({@code #4033}).
 */
public enum StackPolicy {
    /** Die bestehende Instanz wird nicht vervielfacht, ihre Laufzeit wird neu gestartet. */
    REFRESH,
    /** Die bestehende Instanz erhöht ihre Intensität: Wert × Stapelanzahl, Laufzeit wird neu gestartet. */
    STACK_INTENSITY,
    /** Jede Anwendung erzeugt eine eigene, unabhängig ablaufende Instanz. */
    INDEPENDENT
}

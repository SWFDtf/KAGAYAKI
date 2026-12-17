package de.swfdtf.ai;

/**
 * Wahrnehmungszustand eines Agenten, aufsteigend nach Dringlichkeit ({@code #4439}).
 */
public enum PerceptionState {

    /** Nichts Auffälliges wahrgenommen. */
    UNAWARE,
    /** Verdacht durch leises Geräusch. */
    SUSPICIOUS,
    /** Alarm, z. B. durch einen Schuss. */
    ALERT
}

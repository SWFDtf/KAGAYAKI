package de.swfdtf.gameplay;

/** Phasen der {@link CombatEngine}-State-Machine ({@code #4025}). */
public enum CombatPhase {
    /** Initialisierung (Lebenspunkte, Initiative/ATB-Leisten). */
    SETUP,
    /** Nächsten Akteur bestimmen: Initiative-Queue (rundenbasiert) oder ATB-Ticks. */
    TURN_OR_TICK,
    /** Aktion wählen und über den {@link ActionDispatcher} auflösen. */
    ACTION_RESOLVE,
    /** Sieg/Niederlage prüfen. */
    CHECK_VICTORY,
    /** Aufräumen (Statuseffekte beenden, Ergebnis einfrieren). */
    CLEANUP,
    /** Kampf beendet. */
    FINISHED
}

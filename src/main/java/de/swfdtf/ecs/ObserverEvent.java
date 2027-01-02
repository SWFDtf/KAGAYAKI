package de.swfdtf.ecs;

/**
 * Ereignisarten für reaktive Komponenten-Observer ({@code #3456}).
 */
public enum ObserverEvent {
    /** Wird ausgelöst, nachdem eine Komponente neu hinzugefügt oder gespawnt wurde. */
    ON_ADD,
    /** Wird deterministisch ausgelöst, bevor eine Komponente entfernt oder eine Entity despawnt wird. */
    ON_REMOVE,
    /** Wird ausgelöst, nachdem ein Komponentenwert beschrieben wurde. */
    ON_SET
}

package de.swfdtf.gameplay;

/**
 * Lebenszyklus-Zustände eines {@link GenreSubsystem} ({@code #3024}).
 */
public enum GenreLifecycle {
    /** Instanziiert, aber noch nicht initialisiert. */
    CREATED,
    /** Initialisiert und tick-/befehlsbereit. */
    RUNNING,
    /** Freigegeben; keine weitere Nutzung erlaubt. */
    DISPOSED
}

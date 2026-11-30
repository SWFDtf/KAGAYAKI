package de.swfdtf.core;

/**
 * Lebenszyklus-Vertrag eines Subsystems im {@link EngineKernel} ({@code #6026}).
 *
 * <p>Abhängigkeiten werden ausschließlich über den Konstruktor injiziert; {@link #start()} wird erst aufgerufen,
 * wenn alle Abhängigkeiten gestartet sind, {@link #stop()} bevor eine Abhängigkeit gestoppt wird.</p>
 */
public interface KernelSubsystem {

    /**
     * Startet das Subsystem.
     *
     * @throws Exception wenn der Start fehlschlägt (der Kern stoppt dann bereits gestartete Subsysteme)
     */
    default void start() throws Exception {
    }

    /**
     * Stoppt das Subsystem.
     *
     * @throws Exception wenn das Stoppen fehlschlägt (der Kern stoppt die übrigen trotzdem)
     */
    default void stop() throws Exception {
    }
}

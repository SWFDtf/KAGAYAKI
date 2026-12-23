package de.swfdtf.core;

import java.util.Objects;

/**
 * Simuliert eine Plattform ohne Erlaubnis zur dynamischen Codegenerierung ({@code #5522}).
 *
 * <p>Im No-JIT-Modus dürfen Parser und Bytecode-Emitter keine Klassen zur Laufzeit erzeugen oder definieren
 * (In-Memory-{@code javac}, Bytecode-Emission). Vorkompilierter Skript-Bytecode und der Interpreter-Pfad bleiben
 * erlaubt. Der Schalter gilt prozessweit; {@link #simulateNoJit()} aktiviert ihn für die Dauer eines
 * try-with-resources-Blocks und stellt danach den vorherigen Zustand wieder her.</p>
 */
public final class DynamicCodegenPolicy {

    private static volatile boolean noJit;

    private DynamicCodegenPolicy() {
    }

    /**
     * Aktiviert den No-JIT-Modus bis zum Schließen des Bereichs.
     *
     * @return Bereich, dessen {@link Scope#close()} den vorherigen Zustand wiederherstellt
     */
    public static Scope simulateNoJit() {
        boolean previous = noJit;
        noJit = true;
        return () -> noJit = previous;
    }

    /**
     * Gibt an, ob der No-JIT-Modus aktiv ist.
     *
     * @return {@code true} im No-JIT-Modus
     */
    public static boolean isNoJit() {
        return noJit;
    }

    /**
     * Prüft, ob ein Vorgang dynamische Codegenerierung auslösen darf.
     *
     * @param operation Name des Vorgangs für die Fehlermeldung, nicht {@code null}
     * @throws IllegalStateException wenn der No-JIT-Modus aktiv ist
     */
    public static void requireAllowed(String operation) {
        Objects.requireNonNull(operation, "operation");
        if (noJit) {
            throw new IllegalStateException("Dynamische Codegenerierung ist im No-JIT-Modus verboten: " + operation);
        }
    }

    /**
     * Bereich eines aktivierten No-JIT-Modus.
     */
    public interface Scope extends AutoCloseable {

        /**
         * Stellt den vorherigen Zustand wieder her; wirft keine Ausnahme.
         */
        @Override
        void close();
    }
}

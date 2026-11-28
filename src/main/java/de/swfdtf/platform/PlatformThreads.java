package de.swfdtf.platform;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;

/**
 * Thread-Dienst der Plattform ({@code #5422}).
 *
 * <p>Mit Hintergrund-Threads ({@link WorkerPlatformThreads}) laufen Aufgaben sofort parallel; ohne
 * ({@link CooperativePlatformThreads}, z. B. Web ohne {@code SharedArrayBuffer}) werden sie in eine Warteschlange
 * gestellt und vom Haupt-Thread mit {@link #runPending()} abgearbeitet. Aufrufer rufen {@code runPending()} daher
 * einmal pro Frame auf; bei echten Threads ist es ein No-op.</p>
 */
public interface PlatformThreads extends AutoCloseable {

    /**
     * Gibt an, ob Aufgaben auf echten Hintergrund-Threads laufen.
     *
     * @return {@code true} bei Multithreading
     */
    boolean supportsBackgroundThreads();

    /**
     * Anzahl paralleler Worker.
     *
     * @return Worker-Anzahl ({@code 0} bei kooperativer Ausführung)
     */
    int workerCount();

    /**
     * Reicht eine Aufgabe ein.
     *
     * @param task Aufgabe
     * @param <T>  Ergebnistyp
     * @return Future des Ergebnisses
     */
    <T> CompletableFuture<T> submit(Callable<T> task);

    /**
     * Arbeitet auf dem aufrufenden Thread wartende Aufgaben ab.
     *
     * @return Anzahl ausgeführter Aufgaben
     */
    int runPending();

    /** Beendet die Worker; wartende Aufgaben werden verworfen. */
    @Override
    void close();
}

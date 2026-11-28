package de.swfdtf.platform;

import java.util.Queue;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;

/**
 * Kooperativer {@link PlatformThreads}-Dienst ohne Hintergrund-Threads ({@code #5422}, {@code #5425}).
 *
 * <p>Für Plattformen ohne Multithreading (Web ohne Cross-Origin-Isolation) und als Fallback, wenn
 * {@link PlatformCapabilities#multithreading()} {@code false} ist: Aufgaben werden in FIFO-Reihenfolge auf dem
 * Haupt-Thread in {@link #runPending()} ausgeführt.</p>
 */
public final class CooperativePlatformThreads implements PlatformThreads {

    private final Queue<Runnable> queue = new ConcurrentLinkedQueue<>();
    private volatile boolean closed;

    /** Erzeugt einen leeren Dienst. */
    public CooperativePlatformThreads() {
    }

    @Override
    public boolean supportsBackgroundThreads() {
        return false;
    }

    @Override
    public int workerCount() {
        return 0;
    }

    @Override
    public <T> CompletableFuture<T> submit(Callable<T> task) {
        if (closed) {
            throw new IllegalStateException("Thread-Dienst ist geschlossen");
        }
        CompletableFuture<T> future = new CompletableFuture<>();
        queue.add(() -> WorkerPlatformThreads.complete(future, task));
        return future;
    }

    @Override
    public int runPending() {
        int executed = 0;
        Runnable next;
        while (!closed && (next = queue.poll()) != null) {
            next.run();
            executed++;
        }
        return executed;
    }

    @Override
    public void close() {
        closed = true;
        queue.clear();
    }
}

package de.swfdtf.platform;

import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * {@link PlatformThreads} mit einem festen Pool von Daemon-Plattform-Threads ({@code #5422}).
 */
public final class WorkerPlatformThreads implements PlatformThreads {

    private final int workers;
    private final ExecutorService executor;

    /**
     * Erzeugt den Pool.
     *
     * @param workers    Anzahl Worker (mindestens 1)
     * @param namePrefix Präfix der Thread-Namen
     */
    public WorkerPlatformThreads(int workers, String namePrefix) {
        if (workers < 1) {
            throw new IllegalArgumentException("workers muss >= 1 sein");
        }
        this.workers = workers;
        AtomicInteger counter = new AtomicInteger();
        this.executor = Executors.newFixedThreadPool(workers, runnable -> {
            Thread thread = new Thread(runnable, namePrefix + "-" + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        });
    }

    @Override
    public boolean supportsBackgroundThreads() {
        return true;
    }

    @Override
    public int workerCount() {
        return workers;
    }

    @Override
    public <T> CompletableFuture<T> submit(Callable<T> task) {
        CompletableFuture<T> future = new CompletableFuture<>();
        executor.execute(() -> complete(future, task));
        return future;
    }

    @Override
    public int runPending() {
        return 0;
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }

    static <T> void complete(CompletableFuture<T> future, Callable<T> task) {
        try {
            future.complete(task.call());
        } catch (Exception | Error e) {
            future.completeExceptionally(e);
        }
    }
}

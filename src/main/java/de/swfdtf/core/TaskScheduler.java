package de.swfdtf.core;

import java.util.ArrayDeque;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.LongSupplier;

/**
 * Aufgabenplaner mit Single-Thread-Rückfall ({@code #5450}).
 *
 * <p>Im Modus {@link Mode#WORKER_THREADS} laufen Aufgaben auf einem Pool von Worker-Threads. Steht keine echte
 * Nebenläufigkeit zur Verfügung (Browser ohne {@code SharedArrayBuffer}, siehe {@link #detectMode(boolean, int)}),
 * arbeitet der Planer im Modus {@link Mode#SINGLE_THREAD_COOPERATIVE}: Aufgaben landen in einer Warteschlange und
 * werden vom Hauptthread in {@link #runFrameSlice()} kooperativ in Zeitscheiben abgearbeitet. Eine Scheibe beginnt
 * einen weiteren Schritt nur, wenn er nach der laufenden Schrittdauer-Schätzung noch ins Frame-Budget passt (der
 * erste Schritt einer Scheibe läuft immer, damit jede Aufgabe vorankommt); lange Aufgaben werden als
 * {@link SlicedTask} in kleine Schritte zerlegt.</p>
 */
public final class TaskScheduler implements AutoCloseable {

    /** Standardbudget einer Zeitscheibe pro Frame (4 ms). */
    public static final long DEFAULT_SLICE_BUDGET_NANOS = 4_000_000L;

    /** Ausführungsmodus. */
    public enum Mode {
        /** Aufgaben laufen parallel auf Worker-Threads. */
        WORKER_THREADS,
        /** Aufgaben laufen kooperativ in Zeitscheiben auf dem Hauptthread. */
        SINGLE_THREAD_COOPERATIVE
    }

    /**
     * In Schritte zerlegbare Aufgabe für kooperatives Scheduling.
     */
    @FunctionalInterface
    public interface SlicedTask {
        /**
         * Führt den nächsten kurzen Arbeitsschritt aus.
         *
         * @return {@code true}, wenn die Aufgabe vollständig erledigt ist
         * @throws Exception bei Fehlern; die Aufgabe gilt dann als gescheitert
         */
        boolean step() throws Exception;
    }

    private record Pending(SlicedTask task, CompletableFuture<?> future, Callable<?> result) {
    }

    private final Mode mode;
    private final long sliceBudgetNanos;
    private final LongSupplier clock;
    private final ExecutorService workers;
    private final ArrayDeque<Pending> queue = new ArrayDeque<>();
    private long lastSliceNanos;
    private long maxSliceNanos;
    private long stepEstimateNanos;
    private boolean closed;

    /**
     * Erzeugt einen Planer mit Standardbudget und {@link System#nanoTime()}.
     *
     * @param mode        Ausführungsmodus
     * @param workerCount Anzahl Worker-Threads (nur {@link Mode#WORKER_THREADS}, mindestens 1)
     */
    public TaskScheduler(Mode mode, int workerCount) {
        this(mode, workerCount, DEFAULT_SLICE_BUDGET_NANOS, System::nanoTime);
    }

    /**
     * Erzeugt einen Planer.
     *
     * @param mode             Ausführungsmodus
     * @param workerCount      Anzahl Worker-Threads (nur {@link Mode#WORKER_THREADS}, mindestens 1)
     * @param sliceBudgetNanos Zeitbudget einer kooperativen Scheibe in Nanosekunden ({@code > 0})
     * @param clock            monotone Uhr in Nanosekunden
     * @throws IllegalArgumentException bei ungültigem Budget oder Worker-Anzahl
     */
    public TaskScheduler(Mode mode, int workerCount, long sliceBudgetNanos, LongSupplier clock) {
        this.mode = Objects.requireNonNull(mode, "mode must not be null");
        this.clock = Objects.requireNonNull(clock, "clock must not be null");
        if (sliceBudgetNanos <= 0) {
            throw new IllegalArgumentException("sliceBudgetNanos must be > 0");
        }
        this.sliceBudgetNanos = sliceBudgetNanos;
        if (mode == Mode.WORKER_THREADS) {
            if (workerCount < 1) {
                throw new IllegalArgumentException("workerCount must be >= 1");
            }
            AtomicInteger ids = new AtomicInteger();
            ThreadFactory factory = runnable -> {
                Thread thread = new Thread(runnable, "kagayaki-task-" + ids.incrementAndGet());
                thread.setDaemon(true);
                return thread;
            };
            workers = Executors.newFixedThreadPool(workerCount, factory);
        } else {
            workers = null;
        }
    }

    /**
     * Wählt den Modus anhand der Laufzeitumgebung: ohne {@code SharedArrayBuffer} (Browser ohne Cross-Origin-
     * Isolation) oder mit nur einem Prozessor gibt es keine echten Worker-Threads.
     *
     * @param sharedArrayBufferAvailable ob geteilter Speicher zwischen Threads verfügbar ist (Desktop: {@code true})
     * @param processors                 Anzahl verfügbarer Prozessoren
     * @return passender Modus
     */
    public static Mode detectMode(boolean sharedArrayBufferAvailable, int processors) {
        return sharedArrayBufferAvailable && processors > 1 ? Mode.WORKER_THREADS : Mode.SINGLE_THREAD_COOPERATIVE;
    }

    /**
     * Liefert den Ausführungsmodus.
     *
     * @return Modus
     */
    public Mode mode() {
        return mode;
    }

    /**
     * Reicht eine unteilbare Aufgabe ein.
     *
     * @param task Aufgabe
     * @param <T>  Ergebnistyp
     * @return Zukunft des Ergebnisses
     * @throws IllegalStateException nach {@link #close()}
     */
    public <T> CompletableFuture<T> submit(Callable<T> task) {
        Objects.requireNonNull(task, "task must not be null");
        ensureOpen();
        CompletableFuture<T> future = new CompletableFuture<>();
        if (workers != null) {
            workers.execute(() -> complete(future, task));
        } else {
            synchronized (queue) {
                queue.addLast(new Pending(() -> true, future, task));
            }
        }
        return future;
    }

    /**
     * Reicht eine in Schritte zerlegte Aufgabe ein. Im Worker-Modus laufen alle Schritte am Stück auf einem Worker.
     *
     * @param task Aufgabe
     * @return Zukunft, die nach dem letzten Schritt erfüllt wird
     * @throws IllegalStateException nach {@link #close()}
     */
    public CompletableFuture<Void> submitSliced(SlicedTask task) {
        Objects.requireNonNull(task, "task must not be null");
        ensureOpen();
        CompletableFuture<Void> future = new CompletableFuture<>();
        if (workers != null) {
            workers.execute(() -> complete(future, () -> {
                boolean done = false;
                while (!done) {
                    done = task.step();
                }
                return null;
            }));
        } else {
            synchronized (queue) {
                queue.addLast(new Pending(task, future, () -> null));
            }
        }
        return future;
    }

    /**
     * Arbeitet im kooperativen Modus Aufgaben ab, bis das Budget verbraucht oder die Warteschlange leer ist. Muss
     * einmal pro Frame vom Hauptthread aufgerufen werden; im Worker-Modus kehrt die Methode sofort zurück.
     *
     * @return Anzahl in dieser Scheibe ausgeführter Schritte
     */
    public int runFrameSlice() {
        if (workers != null) {
            lastSliceNanos = 0;
            return 0;
        }
        long start = clock.getAsLong();
        int steps = 0;
        long elapsed = 0;
        // Ein Schritt beginnt nur, wenn er voraussichtlich noch ins Budget passt; der erste Schritt läuft immer.
        while (steps == 0 ? elapsed < sliceBudgetNanos : elapsed + stepEstimateNanos <= sliceBudgetNanos) {
            Pending pending;
            synchronized (queue) {
                pending = queue.pollFirst();
            }
            if (pending == null) {
                break;
            }
            steps++;
            long stepStart = clock.getAsLong();
            boolean done;
            try {
                done = pending.task().step();
                if (done) {
                    finish(pending);
                }
            } catch (Exception | LinkageError e) {
                pending.future().completeExceptionally(e);
                done = true;
            }
            long now = clock.getAsLong();
            long stepNanos = now - stepStart;
            // Schätzung: schneller Anstieg bei langen Schritten, langsamer Abfall (EWMA 1/4)
            stepEstimateNanos = stepNanos > stepEstimateNanos ? stepNanos
                    : stepEstimateNanos - (stepEstimateNanos - stepNanos) / 4;
            elapsed = now - start;
            if (!done) {
                synchronized (queue) {
                    queue.addFirst(pending);
                }
            }
        }
        lastSliceNanos = clock.getAsLong() - start;
        maxSliceNanos = Math.max(maxSliceNanos, lastSliceNanos);
        return steps;
    }

    /**
     * Liefert die Anzahl wartender kooperativer Aufgaben.
     *
     * @return Warteschlangenlänge (im Worker-Modus {@code 0})
     */
    public int pendingTasks() {
        synchronized (queue) {
            return queue.size();
        }
    }

    /**
     * Liefert die Dauer der letzten Zeitscheibe.
     *
     * @return Nanosekunden
     */
    public long lastSliceNanos() {
        return lastSliceNanos;
    }

    /**
     * Liefert die längste bisher gemessene Zeitscheibe.
     *
     * @return Nanosekunden
     */
    public long maxSliceNanos() {
        return maxSliceNanos;
    }

    /**
     * Beendet die Worker und bricht wartende kooperative Aufgaben ab.
     */
    @Override
    public void close() {
        closed = true;
        if (workers != null) {
            workers.shutdownNow();
            try {
                workers.awaitTermination(5, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        synchronized (queue) {
            for (Pending pending : queue) {
                pending.future().cancel(false);
            }
            queue.clear();
        }
    }

    @SuppressWarnings("unchecked")
    private static void finish(Pending pending) {
        complete((CompletableFuture<Object>) pending.future(), (Callable<Object>) pending.result());
    }

    private static <T> void complete(CompletableFuture<T> future, Callable<T> task) {
        try {
            future.complete(task.call());
        } catch (Exception | LinkageError e) {
            future.completeExceptionally(e);
        }
    }

    private void ensureOpen() {
        if (closed) {
            throw new IllegalStateException("TaskScheduler is closed");
        }
    }
}

package de.swfdtf.core;

import java.util.Collection;
import java.util.Objects;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.LockSupport;

/**
 * Wait-free Completion-Handle mit atomarem Abhängigkeitszähler und lock-freier Continuation-Liste ({@code #3440}).
 *
 * <p>Ein {@code JobHandle} zählt offene Vorbedingungen über einen atomaren {@link AtomicInteger} und verwaltet
 * registrierte Continuations in einem lock-freien Treiber-Stack mit Abschluss-Sentinel. Beim Übergang des
 * Zählers von {@code 1 -> 0} werden alle wartenden Continuations genau einmal ohne verlorene Wakeups
 * aktiviert. {@link #await()} nutzt {@link LockSupport#park(Object)} und entkoppelt damit auf Java-21-
 * Virtual-Threads die Continuation vom Träger-OS-Thread, ohne einen OS-Thread zu blockieren.</p>
 */
public final class JobHandle {

    private static final WaiterNode COMPLETED = new WaiterNode(null, null);

    private static final class WaiterNode {

        private final Runnable callback;
        private final Executor executor;
        private WaiterNode next;

        private WaiterNode(Runnable callback, Executor executor) {
            this.callback = callback;
            this.executor = executor;
        }
    }

    private final AtomicInteger remaining;
    private final AtomicReference<WaiterNode> waiters;
    private final AtomicReference<Throwable> failure = new AtomicReference<>();

    private JobHandle(int dependencyCount) {
        if (dependencyCount < 0) {
            throw new IllegalArgumentException("dependencyCount must be >= 0");
        }
        this.remaining = new AtomicInteger(dependencyCount);
        this.waiters = new AtomicReference<>(dependencyCount == 0 ? COMPLETED : null);
    }

    /**
     * Erzeugt ein Handle mit {@code dependencyCount} offenen Abhängigkeiten. Bei {@code 0} ist das Handle
     * sofort abgeschlossen.
     *
     * @param dependencyCount Anzahl benötigter {@link #signal()}-Aufrufe (&gt;= 0)
     * @return neues Handle
     */
    public static JobHandle withCount(int dependencyCount) {
        return new JobHandle(dependencyCount);
    }

    /**
     * Erzeugt ein Handle mit genau einer offenen Abhängigkeit (Zähler {@code 1}).
     *
     * @return neues Handle
     */
    public static JobHandle single() {
        return new JobHandle(1);
    }

    /**
     * Erzeugt ein bereits abgeschlossenes Handle.
     *
     * @return fertiges Handle
     */
    public static JobHandle completed() {
        return new JobHandle(0);
    }

    /**
     * Reicht einen Job beim {@code executor} ein, der erst nach Abschluss aller {@code dependencies}
     * per Continuation-Wakeup (ohne Thread-Blockade) gestartet wird.
     *
     * @param executor     Ziel-Executor (z. B. {@link JobSystem} oder Virtual-Thread-Executor)
     * @param body         auszuführender Job-Rumpf
     * @param dependencies optionale Vorbedingungen
     * @return Completion-Handle des neuen Jobs
     */
    public static JobHandle submit(Executor executor, Runnable body, JobHandle... dependencies) {
        Objects.requireNonNull(executor, "executor must not be null");
        Objects.requireNonNull(body, "body must not be null");
        Objects.requireNonNull(dependencies, "dependencies must not be null");

        JobHandle result = single();
        if (dependencies.length == 0) {
            dispatchBody(executor, body, result);
            return result;
        }

        JobHandle gate = withCount(dependencies.length);
        gate.onComplete(() -> {
            Throwable depFailure = gate.failure();
            if (depFailure != null) {
                result.fail(depFailure);
            } else {
                dispatchBody(executor, body, result);
            }
        });

        for (JobHandle dep : dependencies) {
            Objects.requireNonNull(dep, "dependency must not be null");
            dep.onComplete(() -> {
                Throwable err = dep.failure();
                if (err != null) {
                    gate.fail(err);
                } else {
                    gate.signal();
                }
            });
        }
        return result;
    }

    /**
     * Wartet auf den Abschluss aller angegebenen Handles.
     *
     * @param handles zu erwartende Handles
     * @throws CompletionException wenn eines der Handles fehlgeschlagen ist
     */
    public static void awaitAll(JobHandle... handles) {
        Objects.requireNonNull(handles, "handles must not be null");
        for (JobHandle handle : handles) {
            Objects.requireNonNull(handle, "handle must not be null").await();
        }
    }

    /**
     * Wartet auf den Abschluss aller Handles einer Collection.
     *
     * @param handles zu erwartende Handles
     * @throws CompletionException wenn eines der Handles fehlgeschlagen ist
     */
    public static void awaitAll(Collection<JobHandle> handles) {
        Objects.requireNonNull(handles, "handles must not be null");
        for (JobHandle handle : handles) {
            Objects.requireNonNull(handle, "handle must not be null").await();
        }
    }

    /**
     * Erhöht den offenen Abhängigkeitszähler um 1, solange das Handle noch nicht abgeschlossen ist.
     *
     * @throws IllegalStateException wenn das Handle bereits abgeschlossen ist
     */
    public void addDependency() {
        while (true) {
            int cur = remaining.get();
            if (cur <= 0) {
                throw new IllegalStateException("Cannot add dependency to an already completed JobHandle");
            }
            if (remaining.compareAndSet(cur, cur + 1)) {
                return;
            }
        }
    }

    /**
     * Verringert den Abhängigkeitszähler atomar um 1 und weckt bei Erreichen von {@code 0} alle
     * registrierten Continuations und Wartenden auf.
     *
     * @return {@code true}, wenn dieser Aufruf den Abschluss ausgelöst hat
     * @throws IllegalStateException wenn der Zähler bereits {@code 0} war
     */
    public boolean signal() {
        while (true) {
            int cur = remaining.get();
            if (cur <= 0) {
                throw new IllegalStateException("JobHandle already completed");
            }
            if (remaining.compareAndSet(cur, cur - 1)) {
                if (cur == 1) {
                    completeNow();
                    return true;
                }
                return false;
            }
        }
    }

    /**
     * Registriert einen Fehler (nur der erste Fehler wird behalten) und verringert den Zähler wie
     * {@link #signal()}.
     *
     * @param error aufgetretener Fehler
     * @return {@code true}, wenn dieser Aufruf den Abschluss ausgelöst hat
     */
    public boolean fail(Throwable error) {
        Objects.requireNonNull(error, "error must not be null");
        failure.compareAndSet(null, error);
        return signal();
    }

    /**
     * Registriert eine Continuation, die beim Abschluss des Handles auf dem signalisierenden Thread (oder
     * sofort bei bereits abgeschlossenem Handle) ausgeführt wird.
     *
     * @param callback Continuation
     */
    public void onComplete(Runnable callback) {
        onComplete(null, callback);
    }

    /**
     * Registriert eine Continuation, die beim Abschluss des Handles über den angegebenen {@link Executor}
     * gestartet wird (oder sofort, falls {@code executor == null} bzw. bereits abgeschlossen).
     *
     * @param executor Ziel-Executor (oder {@code null} für direkte Ausführung)
     * @param callback Continuation
     */
    public void onComplete(Executor executor, Runnable callback) {
        Objects.requireNonNull(callback, "callback must not be null");
        WaiterNode node = new WaiterNode(callback, executor);
        while (true) {
            WaiterNode head = waiters.get();
            if (head == COMPLETED) {
                dispatchWaiter(node);
                return;
            }
            node.next = head;
            if (waiters.compareAndSet(head, node)) {
                return;
            }
        }
    }

    /**
     * Wartet ohne OS-Thread-Blockade (Continuation-Parken auf Virtual-Threads) auf den Abschluss des Handles.
     *
     * @throws CompletionException wenn das Handle mit einem Fehler abgeschlossen wurde
     */
    public void await() {
        if (isDone()) {
            throwIfFailed();
            return;
        }
        final Thread current = Thread.currentThread();
        onComplete(() -> LockSupport.unpark(current));
        boolean interrupted = false;
        try {
            while (!isDone()) {
                LockSupport.park(this);
                if (Thread.interrupted()) {
                    interrupted = true;
                }
            }
        } finally {
            if (interrupted) {
                Thread.currentThread().interrupt();
            }
        }
        throwIfFailed();
    }

    /**
     * Wartet höchstens bis zum angegebenen Timeout auf den Abschluss des Handles.
     *
     * @param timeout Wartezeit
     * @param unit    Zeiteinheit
     * @return {@code true}, wenn das Handle innerhalb des Timeouts abgeschlossen wurde
     * @throws InterruptedException wenn der aufrufende Thread unterbrochen wurde
     * @throws CompletionException  wenn das Handle mit einem Fehler abgeschlossen wurde
     */
    public boolean await(long timeout, TimeUnit unit) throws InterruptedException {
        Objects.requireNonNull(unit, "unit must not be null");
        if (isDone()) {
            throwIfFailed();
            return true;
        }
        long nanosTimeout = Math.max(0L, unit.toNanos(timeout));
        if (nanosTimeout == 0L) {
            return false;
        }
        final Thread current = Thread.currentThread();
        onComplete(() -> LockSupport.unpark(current));
        long deadline = System.nanoTime() + nanosTimeout;
        while (!isDone()) {
            long remainingNanos = deadline - System.nanoTime();
            if (remainingNanos <= 0L) {
                return false;
            }
            LockSupport.parkNanos(this, remainingNanos);
            if (Thread.interrupted()) {
                throw new InterruptedException("Interrupted while awaiting JobHandle");
            }
        }
        throwIfFailed();
        return true;
    }

    /**
     * Prüft wait-free, ob alle Abhängigkeiten erfüllt sind und alle Wakeups ausgelöst wurden.
     *
     * @return {@code true}, wenn abgeschlossen
     */
    public boolean isDone() {
        return waiters.get() == COMPLETED;
    }

    /**
     * Liefert die aktuelle Restanzahl offener Abhängigkeiten.
     *
     * @return Restzähler (&gt;= 0)
     */
    public int remainingDependencies() {
        return remaining.get();
    }

    /**
     * Liefert den ersten registrierten Fehler oder {@code null}.
     *
     * @return Fehler oder {@code null}
     */
    public Throwable failure() {
        return failure.get();
    }

    private void throwIfFailed() {
        Throwable err = failure.get();
        if (err != null) {
            throw new CompletionException(err);
        }
    }

    private void completeNow() {
        WaiterNode stack = waiters.getAndSet(COMPLETED);
        if (stack == null || stack == COMPLETED) {
            return;
        }
        WaiterNode reversed = null;
        while (stack != null) {
            WaiterNode next = stack.next;
            stack.next = reversed;
            reversed = stack;
            stack = next;
        }
        while (reversed != null) {
            WaiterNode next = reversed.next;
            reversed.next = null;
            dispatchWaiter(reversed);
            reversed = next;
        }
    }

    private static void dispatchWaiter(WaiterNode node) {
        if (node.executor != null) {
            node.executor.execute(node.callback);
        } else {
            node.callback.run();
        }
    }

    private static void dispatchBody(Executor executor, Runnable body, JobHandle result) {
        try {
            executor.execute(() -> {
                try {
                    body.run();
                    result.signal();
                } catch (Throwable t) {
                    result.fail(t);
                }
            });
        } catch (Throwable t) {
            result.fail(t);
        }
    }
}

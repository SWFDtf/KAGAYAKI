package de.swfdtf.core;

import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.LockSupport;

/**
 * Work-Stealing-Job-System für feingranulare Frame-Jobs ({@code #3425}).
 *
 * <p>Jeder Worker besitzt eine {@link ChaseLevDeque}; Jobs, die innerhalb eines Workers erzeugt werden,
 * landen in dessen eigener Deque (LIFO, cache-warm), externe Einreichungen in einer lock-freien
 * Injektions-Queue. Leerlaufende Worker stehlen zufällig von anderen Workern. Verschachtelte Jobs werden
 * über {@link #submitChild(JobHandle, Runnable)} an einen Eltern-Job gebunden, der erst als fertig gilt,
 * wenn sein Rumpf und alle Kinder abgeschlossen sind. {@link #waitFor(JobHandle)} hilft auf Worker-Threads
 * aktiv mit (Helping-Wait) und kann dadurch nicht verklemmen.</p>
 *
 * <p>Fiber-Jobs ({@link #startFiber(Runnable)}) laufen auf Java-21-Virtual-Threads, deren Continuations vom
 * JDK-eigenen {@code ForkJoinPool}-Scheduler getragen werden; {@link #fiberYield()} gibt den Träger-Thread
 * kooperativ frei.</p>
 */
public final class JobSystem implements Executor, AutoCloseable {

    private static final int SPINS_BEFORE_PARK = 128;
    private static final long PARK_NANOS = 100_000L;
    private static final long EXTERNAL_WAIT_PARK_NANOS = 50_000L;

    private final Worker[] workers;
    private final ConcurrentLinkedQueue<JobHandle> injectionQueue = new ConcurrentLinkedQueue<>();
    private final AtomicInteger sleepingWorkers = new AtomicInteger();
    private final AtomicLong fiberCounter = new AtomicLong();
    private final ThreadLocal<JobHandle> currentJob = new ThreadLocal<>();
    private volatile boolean running = true;

    /**
     * Handle eines eingereichten Jobs inklusive Kind-Zählung für verschachtelte Jobs.
     */
    public static final class JobHandle {

        private final AtomicInteger pending = new AtomicInteger(1);
        private final JobHandle parent;
        private final Runnable body;
        private volatile Throwable failure;

        private JobHandle(JobHandle parent, Runnable body) {
            this.parent = parent;
            this.body = body;
        }

        /**
         * Prüft, ob Rumpf und alle Kind-Jobs abgeschlossen sind.
         *
         * @return {@code true}, wenn der Job fertig ist
         */
        public boolean isDone() {
            return pending.get() == 0;
        }

        /**
         * Liefert den ersten aufgetretenen Fehler dieses Jobs oder eines Kind-Jobs.
         *
         * @return Fehler oder {@code null}
         */
        public Throwable failure() {
            return failure;
        }

        private void run() {
            try {
                body.run();
            } catch (Throwable t) {
                recordFailure(t);
            }
            finishOne();
        }

        private void recordFailure(Throwable t) {
            if (failure == null) {
                failure = t;
            }
            if (parent != null) {
                parent.recordFailure(t);
            }
        }

        private void finishOne() {
            if (pending.decrementAndGet() == 0 && parent != null) {
                parent.finishOne();
            }
        }
    }

    /**
     * Unveränderliche Auslastungs-Momentaufnahme des Job-Systems.
     *
     * @param workerCount   Anzahl der Worker-Threads
     * @param executedJobs  Anzahl der von Workern ausgeführten Jobs
     * @param stolenJobs    Anzahl der per Work-Stealing übernommenen Jobs
     * @param busyNanos     Summe der Nanosekunden, die Worker in Job-Ausführung verbrachten
     */
    public record Stats(int workerCount, long executedJobs, long stolenJobs, long busyNanos) {
    }

    /**
     * Erzeugt ein Job-System mit der angegebenen Anzahl Worker-Threads.
     *
     * @param workerCount Anzahl der Worker (mindestens 1)
     * @throws IllegalArgumentException wenn {@code workerCount < 1}
     */
    public JobSystem(int workerCount) {
        if (workerCount < 1) {
            throw new IllegalArgumentException("workerCount must be >= 1");
        }
        workers = new Worker[workerCount];
        for (int i = 0; i < workerCount; i++) {
            workers[i] = new Worker(this, i);
        }
        for (Worker worker : workers) {
            worker.start();
        }
    }

    /**
     * Empfohlene Worker-Anzahl: verfügbare Prozessoren minus Haupt-Thread, mindestens 1.
     *
     * @return empfohlene Worker-Anzahl
     */
    public static int defaultWorkerCount() {
        return Math.max(1, Runtime.getRuntime().availableProcessors() - 1);
    }

    /**
     * Reicht einen unabhängigen Job ein.
     *
     * @param job auszuführender Rumpf
     * @return Handle des Jobs
     */
    public JobHandle submit(Runnable job) {
        return enqueue(new JobHandle(null, requireJob(job)));
    }

    /**
     * Reicht einen verschachtelten Kind-Job ein; der Eltern-Job wird erst fertig, wenn das Kind fertig ist.
     * Muss aufgerufen werden, solange der Eltern-Job noch nicht abgeschlossen ist (typisch: aus seinem Rumpf).
     *
     * @param parent Eltern-Handle
     * @param job    auszuführender Rumpf
     * @return Handle des Kind-Jobs
     * @throws IllegalStateException wenn der Eltern-Job bereits abgeschlossen ist
     */
    public JobHandle submitChild(JobHandle parent, Runnable job) {
        if (parent == null) {
            throw new NullPointerException("parent must not be null");
        }
        Runnable body = requireJob(job);
        while (true) {
            int current = parent.pending.get();
            if (current == 0) {
                throw new IllegalStateException("parent job already completed");
            }
            if (parent.pending.compareAndSet(current, current + 1)) {
                break;
            }
        }
        return enqueue(new JobHandle(parent, body));
    }

    /**
     * Reicht einen Kind-Job des gerade auf diesem Thread laufenden Jobs ein (siehe {@link #currentJob()}).
     *
     * @param job auszuführender Rumpf
     * @return Handle des Kind-Jobs
     * @throws IllegalStateException wenn der aufrufende Thread gerade keinen Job dieses Systems ausführt
     */
    public JobHandle spawnChild(Runnable job) {
        JobHandle parent = currentJob.get();
        if (parent == null) {
            throw new IllegalStateException("spawnChild must be called from inside a running job");
        }
        return submitChild(parent, job);
    }

    /**
     * Liefert den Job, den der aufrufende Thread gerade ausführt.
     *
     * @return laufender Job oder {@code null} außerhalb eines Jobs
     */
    public JobHandle currentJob() {
        return currentJob.get();
    }

    /**
     * {@link Executor}-Anbindung: entspricht {@link #submit(Runnable)}.
     *
     * @param command auszuführender Rumpf
     */
    @Override
    public void execute(Runnable command) {
        submit(command);
    }

    /**
     * Wartet auf einen Job. Auf Worker-Threads werden währenddessen andere Jobs ausgeführt (Helping-Wait).
     *
     * @param handle zu erwartender Job
     * @throws CompletionException wenn der Job oder ein Kind-Job mit einem Fehler endete
     */
    public void waitFor(JobHandle handle) {
        Worker self = currentWorker();
        while (!handle.isDone()) {
            if (self != null) {
                JobHandle other = self.findJob();
                if (other != null) {
                    self.executed++;
                    runJob(other);
                } else {
                    Thread.onSpinWait();
                }
            } else {
                LockSupport.parkNanos(EXTERNAL_WAIT_PARK_NANOS);
            }
        }
        Throwable failure = handle.failure();
        if (failure != null) {
            throw new CompletionException(failure);
        }
    }

    /**
     * Startet einen Fiber-Job auf einem Virtual-Thread (Continuation des JDK-{@code ForkJoinPool}-Schedulers).
     *
     * @param body Rumpf des Fibers; darf {@link #fiberYield()} und blockierende Aufrufe nutzen
     * @return Handle, das nach Ende des Fibers fertig ist
     */
    public JobHandle startFiber(Runnable body) {
        JobHandle handle = new JobHandle(null, requireJob(body));
        Thread.ofVirtual()
                .name("kagayaki-fiber-" + fiberCounter.incrementAndGet())
                .start(() -> runJob(handle));
        return handle;
    }

    /**
     * Gibt den Träger-Thread eines Fibers kooperativ frei (Fiber-Yield); auf Plattform-Threads ein Hinweis
     * an den OS-Scheduler.
     */
    public static void fiberYield() {
        Thread.yield();
    }

    /**
     * Liefert die Anzahl der Worker-Threads.
     *
     * @return Worker-Anzahl
     */
    public int workerCount() {
        return workers.length;
    }

    /**
     * Liefert eine Auslastungs-Momentaufnahme über alle Worker.
     *
     * @return Statistik
     */
    public Stats stats() {
        long executed = 0;
        long stolen = 0;
        long busy = 0;
        for (Worker worker : workers) {
            executed += worker.executed;
            stolen += worker.stolen;
            busy += worker.busyNanos;
        }
        return new Stats(workers.length, executed, stolen, busy);
    }

    /**
     * Beendet alle Worker; noch nicht gestartete Jobs werden verworfen.
     */
    @Override
    public void close() {
        running = false;
        for (Worker worker : workers) {
            LockSupport.unpark(worker);
        }
        for (Worker worker : workers) {
            try {
                worker.join();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            }
        }
    }

    private void runJob(JobHandle handle) {
        JobHandle previous = currentJob.get();
        currentJob.set(handle);
        try {
            handle.run();
        } finally {
            currentJob.set(previous);
        }
    }

    private static Runnable requireJob(Runnable job) {
        if (job == null) {
            throw new NullPointerException("job must not be null");
        }
        return job;
    }

    private JobHandle enqueue(JobHandle handle) {
        if (!running) {
            throw new IllegalStateException("JobSystem is closed");
        }
        Worker self = currentWorker();
        if (self != null) {
            self.deque.push(handle);
        } else {
            injectionQueue.offer(handle);
        }
        if (sleepingWorkers.get() > 0) {
            for (Worker worker : workers) {
                if (worker.sleeping) {
                    LockSupport.unpark(worker);
                    break;
                }
            }
        }
        return handle;
    }

    private Worker currentWorker() {
        if (Thread.currentThread() instanceof Worker worker && worker.owner == this) {
            return worker;
        }
        return null;
    }

    private static final class Worker extends Thread {

        private final JobSystem owner;
        private final int index;
        private final ChaseLevDeque<JobHandle> deque = new ChaseLevDeque<>();
        private int randomState;
        private volatile boolean sleeping;
        private volatile long executed;
        private volatile long stolen;
        private volatile long busyNanos;

        private Worker(JobSystem owner, int index) {
            super("kagayaki-job-worker-" + index);
            this.owner = owner;
            this.index = index;
            this.randomState = 0x9E3779B9 ^ (index + 1) * 0x85EBCA6B;
            setDaemon(true);
        }

        @Override
        public void run() {
            int idleSpins = 0;
            while (owner.running) {
                JobHandle job = findJob();
                if (job != null) {
                    long start = System.nanoTime();
                    owner.runJob(job);
                    busyNanos += System.nanoTime() - start;
                    executed++;
                    idleSpins = 0;
                } else if (++idleSpins < SPINS_BEFORE_PARK) {
                    Thread.onSpinWait();
                } else {
                    sleeping = true;
                    owner.sleepingWorkers.incrementAndGet();
                    if (owner.injectionQueue.isEmpty()) {
                        LockSupport.parkNanos(PARK_NANOS);
                    }
                    owner.sleepingWorkers.decrementAndGet();
                    sleeping = false;
                    idleSpins = 0;
                }
            }
        }

        private JobHandle findJob() {
            JobHandle job = deque.pop();
            if (job != null) {
                return job;
            }
            job = owner.injectionQueue.poll();
            if (job != null) {
                return job;
            }
            Worker[] all = owner.workers;
            if (all.length == 1) {
                return null;
            }
            int start = nextRandom(all.length);
            for (int i = 0; i < all.length; i++) {
                Worker victim = all[(start + i) % all.length];
                if (victim == this) {
                    continue;
                }
                job = victim.deque.steal();
                if (job != null) {
                    stolen++;
                    return job;
                }
            }
            return null;
        }

        private int nextRandom(int bound) {
            int x = randomState;
            x ^= x << 13;
            x ^= x >>> 17;
            x ^= x << 5;
            randomState = x;
            return Math.floorMod(x, bound);
        }

        @Override
        public String toString() {
            return "Worker[" + index + "]";
        }
    }
}

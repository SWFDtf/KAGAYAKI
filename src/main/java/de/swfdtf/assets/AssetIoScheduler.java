package de.swfdtf.assets;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Prioritäts-I/O-Planer für Asset-Lese- und Dekodieraufträge ({@code #5627}).
 *
 * <p>Aufträge landen in einer FIFO-Warteschlange je {@link Priority}; freie Leseslots nehmen stets den ältesten
 * Auftrag der höchsten nicht leeren Klasse. Die Anzahl gleichzeitiger Plattenzugriffe ist durch die Zahl der
 * Lese-Worker begrenzt. Dekodierung läuft nach Freigabe des Leseslots auf einem separaten {@link Executor}, damit
 * CPU-Arbeit keine Plattenslots blockiert. Ein neu eingereihter szenenkritischer Auftrag überholt damit alle
 * wartenden Prefetch-/Hintergrundaufträge und wartet höchstens auf das Ende eines bereits laufenden Lesevorgangs.
 * Thread-sicher.</p>
 */
public final class AssetIoScheduler implements AutoCloseable {

    /** Prioritätsklassen in absteigender Dringlichkeit. */
    public enum Priority {
        /** Sofort benötigt (blockiert sonst den aktuellen Frame). */
        IMMEDIATE,
        /** Für die aktuelle bzw. gerade startende Szene erforderlich. */
        SCENE,
        /** Vorausladen für absehbar benötigte Inhalte. */
        PREFETCH,
        /** Niedrigste Klasse (Caches aufwärmen, Thumbnails …). */
        BACKGROUND
    }

    /** Lesevorgang eines Auftrags (läuft auf einem Leseslot). */
    @FunctionalInterface
    public interface IoRead {
        /**
         * Liest die Rohdaten.
         *
         * @return gelesene Bytes
         * @throws IOException bei Lesefehlern
         */
        byte[] read() throws IOException;
    }

    private final ReentrantLock lock = new ReentrantLock();
    private final Condition workAvailable = lock.newCondition();
    private final Map<Priority, ArrayDeque<Job>> queues = new EnumMap<>(Priority.class);
    private final Executor decodeExecutor;
    private final List<Thread> workers = new ArrayList<>();
    private int activeReads;
    private int maxObservedReads;
    private long completedReads;
    private boolean closed;

    /**
     * Erstellt einen Planer.
     *
     * @param maxConcurrentReads maximale Anzahl gleichzeitiger Plattenzugriffe (≥ 1)
     * @param decodeExecutor Executor für Dekodierschritte (z. B. Job-System)
     */
    public AssetIoScheduler(int maxConcurrentReads, Executor decodeExecutor) {
        if (maxConcurrentReads < 1) {
            throw new IllegalArgumentException("maxConcurrentReads muss >= 1 sein: " + maxConcurrentReads);
        }
        this.decodeExecutor = Objects.requireNonNull(decodeExecutor, "decodeExecutor");
        for (Priority priority : Priority.values()) {
            queues.put(priority, new ArrayDeque<>());
        }
        for (int i = 0; i < maxConcurrentReads; i++) {
            Thread worker = new Thread(this::workerLoop, "kagayaki-asset-io-" + i);
            worker.setDaemon(true);
            workers.add(worker);
            worker.start();
        }
    }

    /**
     * Reiht einen reinen Leseauftrag ein.
     *
     * @param priority Prioritätsklasse
     * @param read Lesevorgang
     * @return Future mit den gelesenen Bytes
     */
    public CompletableFuture<byte[]> submitRead(Priority priority, IoRead read) {
        return submit(priority, read, Function.identity());
    }

    /**
     * Reiht einen Lese- und Dekodierauftrag ein.
     *
     * @param priority Prioritätsklasse
     * @param read Lesevorgang (auf einem Leseslot)
     * @param decoder Dekodierung (auf dem Dekodier-Executor)
     * @param <T> Ergebnistyp
     * @return Future des dekodierten Ergebnisses; {@code cancel} entfernt noch wartende Aufträge
     * @throws IllegalStateException nach {@link #close()}
     */
    public <T> CompletableFuture<T> submit(Priority priority, IoRead read, Function<byte[], T> decoder) {
        Objects.requireNonNull(priority, "priority");
        Objects.requireNonNull(read, "read");
        Objects.requireNonNull(decoder, "decoder");
        CompletableFuture<T> result = new CompletableFuture<>();
        Job job = new Job(read, bytes -> {
            if (result.isDone()) {
                return;
            }
            try {
                decodeExecutor.execute(() -> {
                    try {
                        result.complete(decoder.apply(bytes));
                    } catch (RuntimeException ex) {
                        result.completeExceptionally(ex);
                    }
                });
            } catch (RuntimeException ex) {
                result.completeExceptionally(ex);
            }
        }, result::completeExceptionally, result);
        lock.lock();
        try {
            if (closed) {
                throw new IllegalStateException("AssetIoScheduler ist geschlossen");
            }
            queues.get(priority).addLast(job);
            workAvailable.signal();
        } finally {
            lock.unlock();
        }
        return result;
    }

    private void workerLoop() {
        while (true) {
            Job job;
            lock.lock();
            try {
                job = pollHighest();
                while (job == null) {
                    if (closed) {
                        return;
                    }
                    workAvailable.awaitUninterruptibly();
                    job = pollHighest();
                }
                activeReads++;
                maxObservedReads = Math.max(maxObservedReads, activeReads);
            } finally {
                lock.unlock();
            }
            byte[] bytes = null;
            Throwable failure = null;
            try {
                bytes = job.read.read();
            } catch (IOException | RuntimeException ex) {
                failure = ex;
            } finally {
                lock.lock();
                try {
                    activeReads--;
                    completedReads++;
                } finally {
                    lock.unlock();
                }
            }
            if (failure != null) {
                job.onFailure.accept(failure);
            } else {
                job.onRead.accept(bytes);
            }
        }
    }

    private Job pollHighest() {
        for (ArrayDeque<Job> queue : queues.values()) {
            while (!queue.isEmpty()) {
                Job job = queue.pollFirst();
                if (!job.result.isDone()) {
                    return job;
                }
            }
        }
        return null;
    }

    /**
     * Liefert die Anzahl wartender Aufträge einer Klasse.
     *
     * @param priority Prioritätsklasse
     * @return Anzahl
     */
    public int queuedCount(Priority priority) {
        lock.lock();
        try {
            return queues.get(priority).size();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Liefert die Anzahl aller wartenden Aufträge.
     *
     * @return Anzahl
     */
    public int queuedCount() {
        lock.lock();
        try {
            int total = 0;
            for (ArrayDeque<Job> queue : queues.values()) {
                total += queue.size();
            }
            return total;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Liefert die höchste bisher beobachtete Zahl gleichzeitiger Lesevorgänge.
     *
     * @return Maximum
     */
    public int maxObservedConcurrentReads() {
        lock.lock();
        try {
            return maxObservedReads;
        } finally {
            lock.unlock();
        }
    }

    /**
     * Liefert die Anzahl abgeschlossener Lesevorgänge.
     *
     * @return Anzahl
     */
    public long completedReads() {
        lock.lock();
        try {
            return completedReads;
        } finally {
            lock.unlock();
        }
    }

    /** Beendet die Worker; noch wartende Aufträge werden mit {@link CancellationException} abgebrochen. */
    @Override
    public void close() {
        List<Job> pending = new ArrayList<>();
        lock.lock();
        try {
            if (closed) {
                return;
            }
            closed = true;
            for (ArrayDeque<Job> queue : queues.values()) {
                pending.addAll(queue);
                queue.clear();
            }
            workAvailable.signalAll();
        } finally {
            lock.unlock();
        }
        for (Job job : pending) {
            job.onFailure.accept(new CancellationException("AssetIoScheduler geschlossen"));
        }
    }

    private record Job(IoRead read, Consumer<byte[]> onRead, Consumer<Throwable> onFailure,
            CompletableFuture<?> result) {
    }
}

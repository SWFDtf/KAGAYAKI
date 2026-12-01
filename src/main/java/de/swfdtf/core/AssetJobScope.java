package de.swfdtf.core;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Strukturierter Concurrency-Scope für parallele Asset-Ladevorgänge (Texturen, Shader, {@code .vjava}-Skripte)
 * mit Cancel-Propagation und automatischem Schließen temporärer {@link FrameLinearArena}-Instanzen ({@code #3434}).
 *
 * <p>Hinweis zu Java 21: {@code java.util.concurrent.StructuredTaskScope} ist in Java 21 noch Preview-API;
 * da KAGAYAKI ohne {@code --enable-preview} baut, bildet {@link AssetJobScope} die {@code StructuredTaskScope}-
 * Semantik exakt auf Java-21-Virtual-Threads ab. Jeder geforkte Ladejob erhält eine auf seinen Virtual-Thread
 * beschränkte temporäre {@link FrameLinearArena}, die beim regulären Abschluss ebenso wie beim Abbruch
 * eines Parent-Scopes deterministisch im {@code finally}-Block des Worker-Threads geschlossen wird.</p>
 */
public final class AssetJobScope implements AutoCloseable {

    /** Standardgröße einer temporären {@link FrameLinearArena} pro Ladejob: 64 KiB. */
    public static final int DEFAULT_TEMP_ARENA_BYTES = 64 * 1024;

    private static final AtomicLong THREAD_SEQ = new AtomicLong();

    /**
     * Art des zu ladenden Assets.
     */
    public enum AssetKind {
        /** Bild-/Texturdaten (z. B. PNG/DDS-Dekodierung). */
        TEXTURE,
        /** Shader-Quellen oder -Bytecode. */
        SHADER,
        /** {@code .vjava}-Skriptdatei oder -Modul. */
        VJAVA_SCRIPT,
        /** Sonstige Asset-Daten. */
        GENERIC
    }

    /**
     * Fehlerbehandlungs-Strategie analog zu {@code StructuredTaskScope}.
     */
    public enum ShutdownPolicy {
        /** Bricht bei erstem Fehler eines Subtasks automatisch alle Geschwister- und Child-Scopes ab. */
        SHUTDOWN_ON_FAILURE,
        /** Wartet auf alle Subtasks und sammelt eventuelle Fehler. */
        WAIT_ALL
    }

    /**
     * Lebenszyklus-Zustand eines geforkten Ladejobs.
     */
    public enum SubtaskState {
        /** Läuft noch oder wurde noch nicht abgeschlossen. */
        UNAVAILABLE,
        /** Erfolgreich abgeschlossen. */
        SUCCESS,
        /** Mit Ausnahme fehlgeschlagen. */
        FAILED,
        /** Durch Scope-Abbruch oder Thread-Interrupt beendet. */
        CANCELLED
    }

    /**
     * Funktionaler Vertrag für einen strukturierten Asset-Ladejob.
     *
     * @param <T> Ergebnistyp des Ladejobs
     */
    @FunctionalInterface
    public interface AssetTask<T> {

        /**
         * Führt den Ladevorgang im angegebenen {@link JobContext} aus.
         *
         * @param context Ausführungskontext mit Abbruchprüfung und temporärer Arena
         * @return geladenes Asset-Ergebnis
         * @throws Exception bei Lade- oder Abbruchfehler
         */
        T load(JobContext context) throws Exception;
    }

    /**
     * Ausführungskontext innerhalb eines geforkten Ladejobs.
     */
    public static final class JobContext {

        private final AssetJobScope scope;
        private final AssetKind assetKind;
        private final String assetId;
        private final FrameLinearArena primaryArena;
        private final List<FrameLinearArena> ownedArenas;

        private JobContext(
                AssetJobScope scope,
                AssetKind assetKind,
                String assetId,
                FrameLinearArena primaryArena,
                List<FrameLinearArena> ownedArenas
        ) {
            this.scope = scope;
            this.assetKind = assetKind;
            this.assetId = assetId;
            this.primaryArena = primaryArena;
            this.ownedArenas = ownedArenas;
        }

        /**
         * Liefert die Asset-Kategorie dieses Jobs.
         *
         * @return Asset-Typ
         */
        public AssetKind assetKind() {
            return assetKind;
        }

        /**
         * Liefert die Kennung bzw. den Pfad des Assets.
         *
         * @return Asset-ID
         */
        public String assetId() {
            return assetId;
        }

        /**
         * Liefert die primäre temporäre {@link FrameLinearArena} dieses Jobs (nur für diesen Virtual-Thread).
         *
         * @return temporäre Arena
         */
        public FrameLinearArena tempArena() {
            return primaryArena;
        }

        /**
         * Alloziert eine weitere temporäre {@link FrameLinearArena} für diesen Job, die beim Job-Ende oder
         * Scope-Abbruch ebenfalls automatisch geschlossen wird.
         *
         * @param capacityBytes Kapazität in Bytes (&gt; 0)
         * @return neu erzeugte {@link FrameLinearArena}
         * @throws CancellationException wenn der Scope bereits abgebrochen wurde
         */
        public FrameLinearArena allocateTempArena(int capacityBytes) {
            checkCancelled();
            FrameLinearArena extra = FrameLinearArena.ofConfined(capacityBytes);
            ownedArenas.add(extra);
            scope.trackedArenas.add(extra);
            return extra;
        }

        /**
         * Prüft, ob dieser Scope (oder ein übergeordneter Parent-Scope) abgebrochen oder der Thread
         * unterbrochen wurde.
         *
         * @return {@code true} bei Abbruch
         */
        public boolean isCancelled() {
            return scope.isCancelled() || Thread.currentThread().isInterrupted();
        }

        /**
         * Wirft eine {@link CancellationException}, falls der Scope abgebrochen wurde.
         *
         * @throws CancellationException bei aktivem Abbruch
         */
        public void checkCancelled() {
            if (isCancelled()) {
                throw new CancellationException("Asset-Job '" + assetId + "' abgebrochen");
            }
        }
    }

    /**
     * Handle auf einen geforkten Asset-Ladejob innerhalb eines {@link AssetJobScope}.
     *
     * @param <T> Ergebnistyp
     */
    public static final class Subtask<T> {

        private final AssetKind assetKind;
        private final String assetId;
        private final Thread thread;
        private final CountDownLatch doneLatch = new CountDownLatch(1);
        private volatile SubtaskState state = SubtaskState.UNAVAILABLE;
        private volatile T result;
        private volatile Throwable failure;

        private Subtask(AssetKind assetKind, String assetId, Thread thread) {
            this.assetKind = assetKind;
            this.assetId = assetId;
            this.thread = thread;
        }

        /**
         * Liefert die Asset-Kategorie.
         *
         * @return Asset-Typ
         */
        public AssetKind assetKind() {
            return assetKind;
        }

        /**
         * Liefert die Asset-Kennung.
         *
         * @return Asset-ID
         */
        public String assetId() {
            return assetId;
        }

        /**
         * Liefert den aktuellen Zustand dieses Subtasks.
         *
         * @return Zustand
         */
        public SubtaskState state() {
            return state;
        }

        /**
         * Prüft, ob der Subtask vollständig beendet ist (inklusive Arena-Bereinigung).
         *
         * @return {@code true}, sobald fertig
         */
        public boolean isDone() {
            return doneLatch.getCount() == 0;
        }

        /**
         * Liefert das Ergebnis nach erfolgreichem Abschluss.
         *
         * @return Ladeergebnis
         * @throws IllegalStateException wenn der Subtask nicht im Zustand {@link SubtaskState#SUCCESS} ist
         */
        public T get() {
            if (state != SubtaskState.SUCCESS) {
                throw new IllegalStateException(
                        "Subtask '" + assetId + "' ist nicht erfolgreich abgeschlossen (Zustand: " + state + ")");
            }
            return result;
        }

        /**
         * Liefert die aufgetretene Ausnahme bei {@link SubtaskState#FAILED} oder {@link SubtaskState#CANCELLED}.
         *
         * @return Ausnahme oder {@code null}
         */
        public Throwable exception() {
            return failure;
        }

        private void awaitUninterruptibly() {
            boolean interrupted = false;
            while (true) {
                try {
                    doneLatch.await();
                    break;
                } catch (InterruptedException e) {
                    interrupted = true;
                }
            }
            if (interrupted) {
                Thread.currentThread().interrupt();
            }
        }
    }

    private final String name;
    private final ShutdownPolicy policy;
    private final Object scopeLock = new Object();
    private final AtomicBoolean cancelled = new AtomicBoolean(false);
    private final AtomicInteger activeJobs = new AtomicInteger(0);
    private final List<Subtask<?>> subtasks = new ArrayList<>();
    private final List<AssetJobScope> childScopes = new ArrayList<>();
    private final CopyOnWriteArrayList<FrameLinearArena> trackedArenas = new CopyOnWriteArrayList<>();
    private boolean closed;
    private boolean joined;

    private AssetJobScope(String name, ShutdownPolicy policy) {
        this.name = Objects.requireNonNull(name, "name must not be null");
        this.policy = Objects.requireNonNull(policy, "policy must not be null");
    }

    /**
     * Öffnet einen neuen Scope mit {@link ShutdownPolicy#SHUTDOWN_ON_FAILURE}.
     *
     * @param name beschreibender Name des Ladescopes
     * @return geöffneter Scope
     */
    public static AssetJobScope open(String name) {
        return new AssetJobScope(name, ShutdownPolicy.SHUTDOWN_ON_FAILURE);
    }

    /**
     * Öffnet einen neuen Scope mit expliziter Fehler-Strategie.
     *
     * @param name   beschreibender Name des Ladescopes
     * @param policy Fehler-Strategie
     * @return geöffneter Scope
     */
    public static AssetJobScope open(String name, ShutdownPolicy policy) {
        return new AssetJobScope(name, policy);
    }

    /**
     * Öffnet einen untergeordneten Child-Scope, dessen Lebenszyklus und Abbruch direkt an diesen
     * Parent-Scope gekoppelt sind.
     *
     * @param childName Name des Child-Scopes
     * @return geöffneter Child-Scope
     * @throws IllegalStateException wenn dieser Parent-Scope bereits geschlossen ist
     */
    public AssetJobScope openChildScope(String childName) {
        AssetJobScope child = new AssetJobScope(childName, policy);
        synchronized (scopeLock) {
            if (closed) {
                throw new IllegalStateException("Parent-Scope '" + name + "' ist bereits geschlossen");
            }
            childScopes.add(child);
            if (cancelled.get()) {
                child.cancel();
            }
        }
        return child;
    }

    /**
     * Startet einen Textur-Ladejob auf einem Virtual-Thread.
     *
     * @param assetId Asset-Pfad oder -ID
     * @param task    Ladelogik
     * @param <T>     Ergebnistyp
     * @return Subtask-Handle
     */
    public <T> Subtask<T> forkTexture(String assetId, AssetTask<T> task) {
        return fork(AssetKind.TEXTURE, assetId, DEFAULT_TEMP_ARENA_BYTES, task);
    }

    /**
     * Startet einen Textur-Ladejob mit benutzerdefinierter temporärer Arena-Größe.
     *
     * @param assetId        Asset-Pfad oder -ID
     * @param tempArenaBytes Größe der temporären Arena in Bytes
     * @param task           Ladelogik
     * @param <T>            Ergebnistyp
     * @return Subtask-Handle
     */
    public <T> Subtask<T> forkTexture(String assetId, int tempArenaBytes, AssetTask<T> task) {
        return fork(AssetKind.TEXTURE, assetId, tempArenaBytes, task);
    }

    /**
     * Startet einen Shader-Ladejob auf einem Virtual-Thread.
     *
     * @param assetId Asset-Pfad oder -ID
     * @param task    Ladelogik
     * @param <T>     Ergebnistyp
     * @return Subtask-Handle
     */
    public <T> Subtask<T> forkShader(String assetId, AssetTask<T> task) {
        return fork(AssetKind.SHADER, assetId, DEFAULT_TEMP_ARENA_BYTES, task);
    }

    /**
     * Startet einen {@code .vjava}-Skript-Ladejob auf einem Virtual-Thread.
     *
     * @param assetId Asset-Pfad oder -ID
     * @param task    Ladelogik
     * @param <T>     Ergebnistyp
     * @return Subtask-Handle
     */
    public <T> Subtask<T> forkScript(String assetId, AssetTask<T> task) {
        return fork(AssetKind.VJAVA_SCRIPT, assetId, DEFAULT_TEMP_ARENA_BYTES, task);
    }

    /**
     * Startet einen beliebigen Asset-Ladejob mit Standard-Arena-Größe.
     *
     * @param kind    Asset-Typ
     * @param assetId Asset-Pfad oder -ID
     * @param task    Ladelogik
     * @param <T>     Ergebnistyp
     * @return Subtask-Handle
     */
    public <T> Subtask<T> fork(AssetKind kind, String assetId, AssetTask<T> task) {
        return fork(kind, assetId, DEFAULT_TEMP_ARENA_BYTES, task);
    }

    /**
     * Startet einen Asset-Ladejob mit eigener temporärer {@link FrameLinearArena} auf einem Virtual-Thread.
     *
     * @param kind           Asset-Typ
     * @param assetId        Asset-Pfad oder -ID
     * @param tempArenaBytes Kapazität der temporären Arena in Bytes (&gt; 0)
     * @param task           Ladelogik
     * @param <T>            Ergebnistyp
     * @return Subtask-Handle
     * @throws IllegalStateException    wenn der Scope bereits geschlossen ist
     * @throws IllegalArgumentException wenn {@code tempArenaBytes <= 0}
     */
    public <T> Subtask<T> fork(AssetKind kind, String assetId, int tempArenaBytes, AssetTask<T> task) {
        Objects.requireNonNull(kind, "kind must not be null");
        Objects.requireNonNull(assetId, "assetId must not be null");
        Objects.requireNonNull(task, "task must not be null");
        if (tempArenaBytes <= 0) {
            throw new IllegalArgumentException("tempArenaBytes must be > 0");
        }

        @SuppressWarnings("unchecked")
        final Subtask<T>[] holder = new Subtask[1];
        Thread thread = Thread.ofVirtual()
                .name("kagayaki-asset-" + THREAD_SEQ.incrementAndGet())
                .unstarted(() -> runSubtask(holder[0], kind, assetId, tempArenaBytes, task));
        Subtask<T> subtask = new Subtask<>(kind, assetId, thread);
        holder[0] = subtask;

        synchronized (scopeLock) {
            if (closed) {
                throw new IllegalStateException("Scope '" + name + "' ist bereits geschlossen");
            }
            subtasks.add(subtask);
            activeJobs.incrementAndGet();
            boolean cancelNow = cancelled.get();
            thread.start();
            if (cancelNow) {
                thread.interrupt();
            }
        }
        return subtask;
    }

    /**
     * Bricht diesen Scope sowie rekursiv alle Child-Scopes und laufenden Subtasks ab.
     */
    public void cancel() {
        List<Subtask<?>> tasksSnapshot;
        List<AssetJobScope> childrenSnapshot;
        synchronized (scopeLock) {
            cancelled.set(true);
            tasksSnapshot = List.copyOf(subtasks);
            childrenSnapshot = List.copyOf(childScopes);
        }
        for (AssetJobScope child : childrenSnapshot) {
            child.cancel();
        }
        for (Subtask<?> task : tasksSnapshot) {
            if (!task.isDone()) {
                task.thread.interrupt();
            }
        }
    }

    /**
     * Alias für {@link #cancel()} analog zu {@code StructuredTaskScope.shutdown()}.
     */
    public void shutdown() {
        cancel();
    }

    /**
     * Prüft, ob ein Abbruch angefordert wurde.
     *
     * @return {@code true}, wenn {@link #cancel()} aufgerufen oder ausgelöst wurde
     */
    public boolean isCancelled() {
        return cancelled.get();
    }

    /**
     * Wartet auf den Abschluss aller geforkten Subtasks und Child-Scopes.
     *
     * @return dieser Scope für flüssige Verkettung
     * @throws InterruptedException wenn der aufrufende Thread unterbrochen wird
     */
    public AssetJobScope join() throws InterruptedException {
        List<Subtask<?>> tasksSnapshot;
        List<AssetJobScope> childrenSnapshot;
        synchronized (scopeLock) {
            tasksSnapshot = List.copyOf(subtasks);
            childrenSnapshot = List.copyOf(childScopes);
        }
        for (Subtask<?> task : tasksSnapshot) {
            task.doneLatch.await();
        }
        for (AssetJobScope child : childrenSnapshot) {
            child.join();
        }
        synchronized (scopeLock) {
            joined = true;
        }
        return this;
    }

    /**
     * Wartet höchstens bis zum angegebenen Zeitpunkt auf den Abschluss aller Subtasks und Child-Scopes.
     *
     * @param deadline spätester Zeitpunkt
     * @return dieser Scope
     * @throws InterruptedException wenn der aufrufende Thread unterbrochen wird
     * @throws TimeoutException     wenn die Frist abgelaufen ist, bevor alle Jobs beendet waren
     */
    public AssetJobScope joinUntil(Instant deadline) throws InterruptedException, TimeoutException {
        Objects.requireNonNull(deadline, "deadline must not be null");
        List<Subtask<?>> tasksSnapshot;
        List<AssetJobScope> childrenSnapshot;
        synchronized (scopeLock) {
            tasksSnapshot = List.copyOf(subtasks);
            childrenSnapshot = List.copyOf(childScopes);
        }
        for (Subtask<?> task : tasksSnapshot) {
            long remainingNanos = Duration.between(Instant.now(), deadline).toNanos();
            if (remainingNanos <= 0L || !task.doneLatch.await(remainingNanos, TimeUnit.NANOSECONDS)) {
                throw new TimeoutException("Timeout beim Warten auf AssetJobScope '" + name + "'");
            }
        }
        for (AssetJobScope child : childrenSnapshot) {
            child.joinUntil(deadline);
        }
        synchronized (scopeLock) {
            joined = true;
        }
        return this;
    }

    /**
     * Wirft die erste fehlgeschlagene Ausnahme, falls ein Subtask im Zustand {@link SubtaskState#FAILED} endete.
     *
     * @throws ExecutionException wenn mindestens ein Subtask fehlgeschlagen ist
     */
    public void throwIfFailed() throws ExecutionException {
        List<Subtask<?>> tasksSnapshot;
        List<AssetJobScope> childrenSnapshot;
        synchronized (scopeLock) {
            tasksSnapshot = List.copyOf(subtasks);
            childrenSnapshot = List.copyOf(childScopes);
        }
        for (Subtask<?> task : tasksSnapshot) {
            if (task.state() == SubtaskState.FAILED) {
                throw new ExecutionException(task.exception());
            }
        }
        for (AssetJobScope child : childrenSnapshot) {
            child.throwIfFailed();
        }
    }

    /**
     * Schließt den Scope: falls noch nicht gejoint wurde oder aktive Jobs laufen, werden alle Jobs und
     * Child-Scopes abgebrochen und bis zu deren vollständigem Beenden (inklusive Arena-Freigabe) gewartet.
     */
    @Override
    public void close() {
        List<Subtask<?>> tasksSnapshot;
        List<AssetJobScope> childrenSnapshot;
        boolean shouldCancel;
        synchronized (scopeLock) {
            closed = true;
            shouldCancel = !joined || activeJobs.get() > 0 || cancelled.get();
            tasksSnapshot = List.copyOf(subtasks);
            childrenSnapshot = List.copyOf(childScopes);
        }
        if (shouldCancel) {
            cancel();
        }
        for (AssetJobScope child : childrenSnapshot) {
            child.close();
        }
        for (Subtask<?> task : tasksSnapshot) {
            task.awaitUninterruptibly();
        }
    }

    /**
     * Liefert den Namen dieses Scopes.
     *
     * @return Scope-Name
     */
    public String name() {
        return name;
    }

    /**
     * Liefert die Anzahl aktuell noch laufender Subtasks (inklusive Child-Scopes).
     *
     * @return aktive Jobs
     */
    public int activeJobCount() {
        int total = activeJobs.get();
        List<AssetJobScope> childrenSnapshot;
        synchronized (scopeLock) {
            childrenSnapshot = List.copyOf(childScopes);
        }
        for (AssetJobScope child : childrenSnapshot) {
            total += child.activeJobCount();
        }
        return total;
    }

    /**
     * Liefert alle in diesem Scope und seinen Child-Scopes erzeugten temporären {@link FrameLinearArena}-Instanzen.
     *
     * @return unveränderliche Liste der Arenen
     */
    public List<FrameLinearArena> trackedArenas() {
        List<FrameLinearArena> all = new ArrayList<>(trackedArenas);
        List<AssetJobScope> childrenSnapshot;
        synchronized (scopeLock) {
            childrenSnapshot = List.copyOf(childScopes);
        }
        for (AssetJobScope child : childrenSnapshot) {
            all.addAll(child.trackedArenas());
        }
        return List.copyOf(all);
    }

    /**
     * Zählt, wie viele der getrackten temporären Arenen aktuell noch nicht geschlossen sind.
     *
     * @return Anzahl offener Arenen
     */
    public int openArenaCount() {
        int open = 0;
        for (FrameLinearArena arena : trackedArenas()) {
            if (!arena.isClosed()) {
                open++;
            }
        }
        return open;
    }

    private <T> void runSubtask(
            Subtask<T> subtask,
            AssetKind kind,
            String assetId,
            int tempArenaBytes,
            AssetTask<T> task
    ) {
        FrameLinearArena primary = FrameLinearArena.ofConfined(tempArenaBytes);
        List<FrameLinearArena> ownedArenas = new ArrayList<>(2);
        ownedArenas.add(primary);
        trackedArenas.add(primary);
        JobContext context = new JobContext(this, kind, assetId, primary, ownedArenas);

        try {
            context.checkCancelled();
            T value = task.load(context);
            if (context.isCancelled()) {
                subtask.failure = new CancellationException("Asset-Job '" + assetId + "' nach Abschluss abgebrochen");
                subtask.state = SubtaskState.CANCELLED;
            } else {
                subtask.result = value;
                subtask.state = SubtaskState.SUCCESS;
            }
        } catch (CancellationException | InterruptedException ex) {
            subtask.failure = ex;
            subtask.state = SubtaskState.CANCELLED;
        } catch (Throwable t) {
            if (cancelled.get()) {
                subtask.failure = t;
                subtask.state = SubtaskState.CANCELLED;
            } else {
                subtask.failure = t;
                subtask.state = SubtaskState.FAILED;
                if (policy == ShutdownPolicy.SHUTDOWN_ON_FAILURE) {
                    cancel();
                }
            }
        } finally {
            for (FrameLinearArena arena : ownedArenas) {
                arena.close();
            }
            activeJobs.decrementAndGet();
            subtask.doneLatch.countDown();
        }
    }
}

package de.swfdtf.assets;

import java.time.Duration;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

/**
 * Asynchroner, referenzgezählter Handle auf ein Asset aus einem {@link AssetCache} ({@code #5626}).
 *
 * <p>Jede Instanz hält genau eine Referenz. {@link #state()}, {@link #isReady()} und {@link #getNow()} blockieren
 * nie und sind für den Render-Thread gedacht; {@link #await()} blockiert (Lade-Threads, Tests);
 * {@link #onReady(Consumer)}/{@link #onError(Consumer)} registrieren Callbacks. {@link #retain()} erzeugt einen
 * weiteren Handle, {@link #release()} (bzw. {@link #close()}) gibt diese Referenz idempotent frei. Gibt der letzte
 * Handle frei, entlädt der Cache das Asset. Thread-sicher.</p>
 *
 * @param <T> Asset-Typ
 */
public final class AssetHandle<T> implements AutoCloseable {

    /** Ladezustand aus Sicht eines Handles. */
    public enum State {
        /** Ladevorgang läuft. */
        LOADING,
        /** Asset ist geladen und nutzbar. */
        READY,
        /** Laden ist fehlgeschlagen ({@link #error()}). */
        FAILED,
        /** Dieser Handle wurde freigegeben. */
        RELEASED
    }

    private final AssetCache<T> cache;
    private final AssetCache.Entry<T> entry;
    private final AtomicBoolean released = new AtomicBoolean();

    AssetHandle(AssetCache<T> cache, AssetCache.Entry<T> entry) {
        this.cache = cache;
        this.entry = entry;
    }

    /**
     * Liefert die GUID des Assets.
     *
     * @return GUID
     */
    public AssetGuid guid() {
        return entry.guid;
    }

    /**
     * Liefert den aktuellen Zustand, ohne zu blockieren.
     *
     * @return Zustand
     */
    public State state() {
        if (released.get()) {
            return State.RELEASED;
        }
        CompletableFuture<T> future = entry.future;
        if (!future.isDone()) {
            return State.LOADING;
        }
        return future.isCompletedExceptionally() ? State.FAILED : State.READY;
    }

    /**
     * Prüft, ob das Asset geladen ist.
     *
     * @return {@code true} im Zustand {@link State#READY}
     */
    public boolean isReady() {
        return state() == State.READY;
    }

    /**
     * Liefert das Asset, falls geladen, ohne zu blockieren.
     *
     * @return Asset oder {@code null}, solange es lädt oder fehlgeschlagen ist
     * @throws IllegalStateException wenn dieser Handle freigegeben wurde
     */
    public T getNow() {
        checkLive();
        CompletableFuture<T> future = entry.future;
        return future.isDone() && !future.isCompletedExceptionally() ? future.join() : null;
    }

    /**
     * Liefert den Ladefehler, falls vorhanden.
     *
     * @return Fehler oder leer
     */
    public Optional<Throwable> error() {
        CompletableFuture<T> future = entry.future;
        if (!future.isCompletedExceptionally()) {
            return Optional.empty();
        }
        try {
            future.join();
            return Optional.empty();
        } catch (RuntimeException ex) {
            return Optional.of(ex.getCause() != null ? ex.getCause() : ex);
        }
    }

    /**
     * Wartet blockierend auf das Asset (nicht auf dem Render-Thread verwenden).
     *
     * @return Asset
     * @throws InterruptedException bei Unterbrechung
     * @throws ExecutionException wenn das Laden fehlschlug
     */
    public T await() throws InterruptedException, ExecutionException {
        checkLive();
        return entry.future.get();
    }

    /**
     * Wartet höchstens {@code timeout} auf das Asset.
     *
     * @param timeout maximale Wartezeit
     * @return Asset
     * @throws InterruptedException bei Unterbrechung
     * @throws ExecutionException wenn das Laden fehlschlug
     * @throws TimeoutException bei Zeitüberschreitung
     */
    public T await(Duration timeout) throws InterruptedException, ExecutionException, TimeoutException {
        checkLive();
        return entry.future.get(timeout.toNanos(), TimeUnit.NANOSECONDS);
    }

    /**
     * Registriert einen Callback für den Erfolgsfall (läuft sofort, falls bereits geladen, sonst auf dem
     * Lade-Thread). Wurde der Handle bis dahin freigegeben, entfällt der Aufruf.
     *
     * @param callback Callback
     * @return dieser Handle
     */
    public AssetHandle<T> onReady(Consumer<? super T> callback) {
        Objects.requireNonNull(callback, "callback");
        entry.future.thenAccept(value -> {
            if (!released.get()) {
                callback.accept(value);
            }
        });
        return this;
    }

    /**
     * Registriert einen Callback für den Fehlerfall.
     *
     * @param callback Callback mit der Ursache
     * @return dieser Handle
     */
    public AssetHandle<T> onError(Consumer<? super Throwable> callback) {
        Objects.requireNonNull(callback, "callback");
        entry.future.whenComplete((value, error) -> {
            if (error != null) {
                callback.accept(error);
            }
        });
        return this;
    }

    /**
     * Erzeugt einen weiteren Handle auf dasselbe Asset (Referenzzähler + 1).
     *
     * @return neuer Handle
     * @throws IllegalStateException wenn dieser Handle freigegeben wurde
     */
    public AssetHandle<T> retain() {
        checkLive();
        return cache.retain(entry);
    }

    /** Gibt diese Referenz frei (idempotent). */
    public void release() {
        if (released.compareAndSet(false, true)) {
            cache.release(entry);
        }
    }

    /**
     * Prüft, ob dieser Handle freigegeben wurde.
     *
     * @return {@code true} nach {@link #release()}
     */
    public boolean isReleased() {
        return released.get();
    }

    /** Entspricht {@link #release()}. */
    @Override
    public void close() {
        release();
    }

    private void checkLive() {
        if (released.get()) {
            throw new IllegalStateException("AssetHandle bereits freigegeben: " + entry.guid);
        }
    }
}

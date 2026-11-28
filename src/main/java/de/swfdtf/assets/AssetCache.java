package de.swfdtf.assets;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.Executor;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Referenzgezählter, asynchroner Asset-Cache, der {@link AssetHandle}s ausgibt ({@code #5626}).
 *
 * <p>{@link #acquire(AssetGuid)} liefert für dieselbe GUID dasselbe geladene Objekt und erhöht den Referenzzähler;
 * der Ladevorgang läuft auf dem übergebenen {@link Executor}, der aufrufende (Render-)Thread blockiert nie. Gibt
 * der letzte Handle frei, wird das Asset aus dem Cache entfernt und über den Entlader freigegeben — sofort, falls
 * es geladen ist, sonst unmittelbar nach Abschluss des noch laufenden Ladevorgangs. {@link #orphanedResources()}
 * meldet geladene, nicht entladene Ressourcen ohne lebenden Handle (Leak-Prüfung). Thread-sicher.</p>
 *
 * @param <T> Asset-Typ
 */
public final class AssetCache<T> {

    private final Executor loadExecutor;
    private final Function<AssetGuid, T> loader;
    private final Consumer<? super T> unloader;
    private final Map<AssetGuid, Entry<T>> entries = new HashMap<>();
    private final Set<Entry<T>> resident = Collections.newSetFromMap(new IdentityHashMap<>());
    private long loads;
    private long unloads;

    /**
     * Erstellt einen Cache.
     *
     * @param loadExecutor Executor für Ladevorgänge (z. B. I/O-Planer oder Job-System)
     * @param loader lädt ein Asset (darf werfen; der Handle wird dann {@link AssetHandle.State#FAILED})
     * @param unloader gibt ein geladenes Asset frei (z. B. GPU-Ressource löschen)
     */
    public AssetCache(Executor loadExecutor, Function<AssetGuid, T> loader, Consumer<? super T> unloader) {
        this.loadExecutor = Objects.requireNonNull(loadExecutor, "loadExecutor");
        this.loader = Objects.requireNonNull(loader, "loader");
        this.unloader = Objects.requireNonNull(unloader, "unloader");
    }

    /**
     * Fordert ein Asset an, ohne zu blockieren.
     *
     * @param guid Asset-GUID
     * @return neuer Handle (Referenzzähler + 1)
     */
    public AssetHandle<T> acquire(AssetGuid guid) {
        Objects.requireNonNull(guid, "guid");
        Entry<T> entry;
        boolean start = false;
        synchronized (this) {
            entry = entries.get(guid);
            if (entry == null) {
                entry = new Entry<>(guid);
                entries.put(guid, entry);
                start = true;
            }
            entry.refCount++;
        }
        if (start) {
            Entry<T> loading = entry;
            CompletableFuture.supplyAsync(() -> loader.apply(guid), loadExecutor)
                    .whenComplete((value, error) -> onLoaded(loading, value, error));
        }
        return new AssetHandle<>(this, entry);
    }

    private void onLoaded(Entry<T> entry, T value, Throwable error) {
        boolean unloadNow;
        synchronized (this) {
            if (error == null) {
                entry.value = value;
                loads++;
                resident.add(entry);
            }
            unloadNow = error == null && entry.refCount == 0;
        }
        if (unloadNow) {
            unload(entry, value);
        }
        if (error != null) {
            entry.future.completeExceptionally(error instanceof CompletionException
                    && error.getCause() != null ? error.getCause() : error);
        } else {
            entry.future.complete(value);
        }
    }

    AssetHandle<T> retain(Entry<T> entry) {
        synchronized (this) {
            if (entry.refCount <= 0) {
                throw new IllegalStateException("Asset bereits entladen: " + entry.guid);
            }
            entry.refCount++;
        }
        return new AssetHandle<>(this, entry);
    }

    void release(Entry<T> entry) {
        T value = null;
        boolean unloadNow = false;
        synchronized (this) {
            entry.refCount--;
            if (entry.refCount > 0) {
                return;
            }
            entries.remove(entry.guid, entry);
            if (resident.contains(entry)) {
                value = entry.value;
                unloadNow = true;
            }
        }
        if (unloadNow) {
            unload(entry, value);
        }
    }

    private void unload(Entry<T> entry, T value) {
        synchronized (this) {
            if (!resident.remove(entry)) {
                return;
            }
            unloads++;
        }
        unloader.accept(value);
    }

    /**
     * Liefert den aktuellen Referenzzähler einer GUID.
     *
     * @param guid Asset-GUID
     * @return Anzahl lebender Handles (0, falls nicht im Cache)
     */
    public synchronized int referenceCount(AssetGuid guid) {
        Entry<T> entry = entries.get(guid);
        return entry == null ? 0 : entry.refCount;
    }

    /**
     * Liefert die Anzahl der Cache-Einträge (geladen oder ladend).
     *
     * @return Anzahl
     */
    public synchronized int size() {
        return entries.size();
    }

    /**
     * Liefert die Anzahl geladener, noch nicht entladener Ressourcen.
     *
     * @return Anzahl
     */
    public synchronized int residentCount() {
        return resident.size();
    }

    /**
     * Liefert die Gesamtzahl erfolgreicher Ladevorgänge.
     *
     * @return Ladevorgänge
     */
    public synchronized long loadCount() {
        return loads;
    }

    /**
     * Liefert die Gesamtzahl der Entladevorgänge.
     *
     * @return Entladevorgänge
     */
    public synchronized long unloadCount() {
        return unloads;
    }

    /**
     * Leak-Prüfung: geladene, nicht entladene Ressourcen ohne lebenden Handle.
     *
     * @return GUIDs verwaister Ressourcen (leer, wenn alles korrekt freigegeben wurde)
     */
    public synchronized List<AssetGuid> orphanedResources() {
        List<AssetGuid> out = new ArrayList<>();
        for (Entry<T> entry : resident) {
            if (entry.refCount <= 0) {
                out.add(entry.guid);
            }
        }
        Collections.sort(out);
        return out;
    }

    /** Gemeinsamer Zustand aller Handles einer GUID. */
    static final class Entry<T> {
        final AssetGuid guid;
        final CompletableFuture<T> future = new CompletableFuture<>();
        int refCount;
        T value;

        Entry(AssetGuid guid) {
            this.guid = guid;
        }
    }
}

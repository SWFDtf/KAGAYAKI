package de.swfdtf.assets;

import java.util.EnumMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Kategoriebasiertes Speicherbudget über einem {@link AssetCache} ({@code #5643}): begrenzt die Summe der
 * deklarierten Größen je {@link Category} und verdrängt bei Überschreitung nach LRU.
 *
 * <p>Jedes resident gehaltene Asset trägt einen eigenen Budget-Handle ("Pin") im {@link AssetCache}; das Asset bleibt
 * also auch ohne Nutzer-Handles warm im Speicher. Als Verdrängungskandidat gilt nur, wer ausschließlich diesen Pin
 * hat ({@code referenceCount == 1}); Assets mit aktiven Nutzer-Handles sind geschützt. Die Größe wird vor dem Laden
 * reserviert: passt ein neues Asset auch nach Verdrängung aller Kandidaten nicht ins Limit, scheitert
 * {@link #acquire} mit {@link BudgetExceededException}, ohne etwas zu verändern. Damit ist
 * {@code usedBytes(Kategorie) <= limit(Kategorie)} zu jedem Zeitpunkt garantiert. Alle Methoden sind
 * threadsicher.</p>
 *
 * @param <T> Typ der geladenen Ressource
 */
public final class AssetMemoryBudget<T> {

    /** Budgetkategorie. */
    public enum Category {
        /** Texturen. */
        TEXTURE,
        /** Audiodaten. */
        AUDIO,
        /** Meshes. */
        MESH
    }

    /** Wird geworfen, wenn ein Asset trotz Verdrängung nicht ins Kategorie-Limit passt. */
    public static final class BudgetExceededException extends RuntimeException {

        private static final long serialVersionUID = 1L;

        /**
         * Erzeugt die Ausnahme.
         *
         * @param message Beschreibung
         */
        public BudgetExceededException(String message) {
            super(message);
        }
    }

    private static final class Resident<T> {
        final Category category;
        final long bytes;
        final AssetHandle<T> pin;

        Resident(Category category, long bytes, AssetHandle<T> pin) {
            this.category = category;
            this.bytes = bytes;
            this.pin = pin;
        }
    }

    private final AssetCache<T> cache;
    private final EnumMap<Category, Long> limits = new EnumMap<>(Category.class);
    private final EnumMap<Category, Long> used = new EnumMap<>(Category.class);
    private final EnumMap<Category, Long> peak = new EnumMap<>(Category.class);
    private final LinkedHashMap<AssetGuid, Resident<T>> residents = new LinkedHashMap<>(16, 0.75f, true);
    private long evictions;

    /**
     * Erzeugt ein Budget.
     *
     * @param cache zugrunde liegender Cache
     * @param limits Limit in Byte je Kategorie; fehlende Kategorien sind unbegrenzt
     */
    public AssetMemoryBudget(AssetCache<T> cache, Map<Category, Long> limits) {
        this.cache = Objects.requireNonNull(cache, "cache");
        for (Category category : Category.values()) {
            long limit = limits.getOrDefault(category, Long.MAX_VALUE);
            if (limit < 0) {
                throw new IllegalArgumentException("Limit negativ: " + category);
            }
            this.limits.put(category, limit);
            used.put(category, 0L);
            peak.put(category, 0L);
        }
    }

    /**
     * Besorgt ein Asset und verbucht seine Größe; bei Bedarf werden unbenutzte Assets der Kategorie
     * least-recently-used verdrängt.
     *
     * @param guid Asset
     * @param category Kategorie
     * @param bytes deklarierte Größe in Byte
     * @return Nutzer-Handle (vom Aufrufer freizugeben)
     * @throws BudgetExceededException wenn das Asset nicht ins Limit passt, weil der Rest durch aktive Handles
     *         geschützt ist
     */
    public synchronized AssetHandle<T> acquire(AssetGuid guid, Category category, long bytes) {
        Objects.requireNonNull(guid, "guid");
        Objects.requireNonNull(category, "category");
        if (bytes < 0) {
            throw new IllegalArgumentException("bytes negativ: " + bytes);
        }
        Resident<T> existing = residents.get(guid);
        if (existing != null) {
            return cache.acquire(guid);
        }
        long limit = limits.get(category);
        if (bytes > limit) {
            throw new BudgetExceededException("Asset " + guid + " (" + bytes + " B) größer als das "
                    + category + "-Limit (" + limit + " B)");
        }
        long needed = used.get(category) + bytes - limit;
        if (needed > 0 && evictableBytes(category) < needed) {
            throw new BudgetExceededException("Kein Platz für " + guid + " (" + bytes + " B) in " + category
                    + ": " + used.get(category) + "/" + limit + " B, Rest durch aktive Handles geschützt");
        }
        evict(category, needed);
        used.merge(category, bytes, Long::sum);
        peak.merge(category, used.get(category), Math::max);
        AssetHandle<T> pin = cache.acquire(guid);
        Resident<T> resident = new Resident<>(category, bytes, pin);
        residents.put(guid, resident);
        pin.onError(error -> dropFailed(guid, resident));
        return cache.acquire(guid);
    }

    private void dropFailed(AssetGuid guid, Resident<T> resident) {
        synchronized (this) {
            if (residents.get(guid) != resident) {
                return;
            }
            residents.remove(guid);
            used.merge(resident.category, -resident.bytes, Long::sum);
        }
        resident.pin.release();
    }

    private long evictableBytes(Category category) {
        long total = 0;
        for (Map.Entry<AssetGuid, Resident<T>> entry : residents.entrySet()) {
            Resident<T> r = entry.getValue();
            if (r.category == category && cache.referenceCount(entry.getKey()) == 1) {
                total += r.bytes;
            }
        }
        return total;
    }

    private void evict(Category category, long needed) {
        long freed = 0;
        Iterator<Map.Entry<AssetGuid, Resident<T>>> it = residents.entrySet().iterator();
        while (freed < needed && it.hasNext()) {
            Map.Entry<AssetGuid, Resident<T>> entry = it.next();
            Resident<T> r = entry.getValue();
            if (r.category == category && cache.referenceCount(entry.getKey()) == 1) {
                it.remove();
                used.merge(category, -r.bytes, Long::sum);
                freed += r.bytes;
                evictions++;
                r.pin.release();
            }
        }
    }

    /**
     * Aktuell verbuchte Bytes einer Kategorie.
     *
     * @param category Kategorie
     * @return Byte
     */
    public synchronized long usedBytes(Category category) {
        return used.get(category);
    }

    /**
     * Höchster je verbuchter Stand einer Kategorie.
     *
     * @param category Kategorie
     * @return Byte
     */
    public synchronized long peakBytes(Category category) {
        return peak.get(category);
    }

    /**
     * Limit einer Kategorie.
     *
     * @param category Kategorie
     * @return Byte ({@link Long#MAX_VALUE} = unbegrenzt)
     */
    public long limit(Category category) {
        return limits.get(category);
    }

    /**
     * Anzahl der Verdrängungen seit Erzeugung.
     *
     * @return Verdrängungen
     */
    public synchronized long evictionCount() {
        return evictions;
    }

    /**
     * Prüft, ob ein Asset im Budget gehalten wird.
     *
     * @param guid Asset
     * @return {@code true}, wenn resident oder ladend
     */
    public synchronized boolean isResident(AssetGuid guid) {
        return residents.containsKey(guid);
    }
}

package de.swfdtf.platform;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * Referenz-{@link IndexedDbBackend} im Speicher mit atomaren Transaktionen und fester Quota ({@code #5438}).
 * Der Inhalt überlebt das Verwerfen eines {@link IndexedDbSaveStore} (Simulation eines Seiten-Neuladens), solange
 * die Backend-Instanz lebt. Thread-sicher über einen internen Monitor.
 */
public final class InMemoryIndexedDbBackend implements IndexedDbBackend {

    private final Map<String, Map<String, byte[]>> stores = new HashMap<>();
    private final long quota;

    /**
     * Erzeugt ein leeres Backend.
     *
     * @param quota Quota in Bytes
     */
    public InMemoryIndexedDbBackend(long quota) {
        this.quota = quota;
    }

    @Override
    public synchronized Transaction begin() {
        return new Tx();
    }

    @Override
    public synchronized StorageEstimate estimate() {
        return new StorageEstimate(usage(stores), quota);
    }

    private static long usage(Map<String, Map<String, byte[]>> data) {
        long sum = 0;
        for (Map<String, byte[]> store : data.values()) {
            for (Map.Entry<String, byte[]> e : store.entrySet()) {
                sum += e.getKey().length() + e.getValue().length;
            }
        }
        return sum;
    }

    // Schreibpuffer: Änderungen werden erst bei commit() atomar in stores übernommen.
    private final class Tx implements Transaction {

        private final Map<String, Map<String, byte[]>> puts = new HashMap<>();
        private final Map<String, Set<String>> deletes = new HashMap<>();

        @Override
        public byte[] get(String store, String key) {
            synchronized (InMemoryIndexedDbBackend.this) {
                if (deletes.getOrDefault(store, Set.of()).contains(key)) {
                    return null;
                }
                byte[] pending = puts.getOrDefault(store, Map.of()).get(key);
                byte[] value = pending != null ? pending : stores.getOrDefault(store, Map.of()).get(key);
                return value == null ? null : value.clone();
            }
        }

        @Override
        public void put(String store, String key, byte[] value) {
            puts.computeIfAbsent(store, s -> new HashMap<>()).put(key, value.clone());
            deletes.getOrDefault(store, new HashSet<>()).remove(key);
        }

        @Override
        public void delete(String store, String key) {
            puts.getOrDefault(store, new HashMap<>()).remove(key);
            deletes.computeIfAbsent(store, s -> new HashSet<>()).add(key);
        }

        @Override
        public List<String> keys(String store) {
            synchronized (InMemoryIndexedDbBackend.this) {
                Set<String> keys = new HashSet<>(stores.getOrDefault(store, Map.of()).keySet());
                keys.addAll(puts.getOrDefault(store, Map.of()).keySet());
                keys.removeAll(deletes.getOrDefault(store, Set.of()));
                return new ArrayList<>(keys);
            }
        }

        @Override
        public void commit() throws QuotaExceededException {
            synchronized (InMemoryIndexedDbBackend.this) {
                Map<String, Map<String, byte[]>> next = new HashMap<>();
                stores.forEach((name, data) -> next.put(name, new TreeMap<>(data)));
                deletes.forEach((name, keys) -> keys.forEach(k -> next.computeIfAbsent(name,
                        s -> new TreeMap<>()).remove(k)));
                puts.forEach((name, data) -> next.computeIfAbsent(name, s -> new TreeMap<>()).putAll(data));
                if (usage(next) > quota) {
                    throw new QuotaExceededException("Quota überschritten: " + usage(next) + " > " + quota);
                }
                stores.clear();
                stores.putAll(next);
                puts.clear();
                deletes.clear();
            }
        }

        @Override
        public void close() {
            puts.clear();
            deletes.clear();
        }
    }
}

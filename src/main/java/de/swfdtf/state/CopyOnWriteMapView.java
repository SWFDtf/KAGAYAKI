package de.swfdtf.state;

import java.util.AbstractMap;
import java.util.AbstractSet;
import java.util.Collections;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Map whose snapshots stay unchanged ({@code #2256}). Writing goes through {@link #put}, {@link #remove} and
 * {@link #clear}; the entry set is read-only. Not thread-safe.
 *
 * @param <K> key type
 * @param <V> value type; values should be immutable
 */
public final class CopyOnWriteMapView<K, V> extends AbstractMap<K, V> {

    private Map<K, V> entries = new LinkedHashMap<>();
    private boolean shared;

    /** Creates an empty map. */
    public CopyOnWriteMapView() {
    }

    /**
     * Freezes the current content.
     *
     * @return unmodifiable snapshot
     */
    public Map<K, V> takeSnapshot() {
        shared = true;
        return Collections.unmodifiableMap(entries);
    }

    @Override
    public V get(Object key) {
        return entries.get(key);
    }

    @Override
    public boolean containsKey(Object key) {
        return entries.containsKey(key);
    }

    @Override
    public V put(K key, V value) {
        return own().put(key, value);
    }

    @Override
    public V remove(Object key) {
        return entries.containsKey(key) ? own().remove(key) : null;
    }

    @Override
    public void clear() {
        own().clear();
    }

    @Override
    public Set<Map.Entry<K, V>> entrySet() {
        // Reads the current map on every access, so a held view stays valid after a copy.
        return new AbstractSet<>() {
            @Override
            public Iterator<Map.Entry<K, V>> iterator() {
                return Collections.unmodifiableMap(entries).entrySet().iterator();
            }

            @Override
            public int size() {
                return entries.size();
            }
        };
    }

    private Map<K, V> own() {
        if (shared) {
            entries = new LinkedHashMap<>(entries);
            shared = false;
        }
        return entries;
    }
}

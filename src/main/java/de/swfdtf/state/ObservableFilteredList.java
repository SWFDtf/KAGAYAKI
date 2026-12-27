package de.swfdtf.state;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Gefilterte und sortierte Sicht auf eine Liste ({@code #1860}). Eine Einzeländerung findet alte und neue Position
 * per binärer Suche ({@code O(log n)} Vergleiche) statt neu zu sortieren. Elemente sind unveränderlich zu behandeln:
 * Änderungen kommen als neue Instanz mit gleichem Schlüssel.
 *
 * @param <K> Schlüssel
 * @param <E> Element
 */
public final class ObservableFilteredList<K, E> extends AbstractList<E> {

    /** Beobachter einzelner Änderungen. */
    @FunctionalInterface
    public interface Listener {
        /**
         * Ein Element hat die Sicht verlassen, betreten oder die Position gewechselt.
         *
         * @param oldIndex alte Position oder {@code -1}
         * @param newIndex neue Position oder {@code -1}
         */
        void changed(int oldIndex, int newIndex);
    }

    private record Entry<E>(E item, long sequence) {
    }

    private final Function<? super E, ? extends K> key;
    private final Predicate<? super E> filter;
    private final Comparator<Entry<E>> order;
    private final Map<K, Entry<E>> entries = new LinkedHashMap<>();
    private final List<Entry<E>> view = new ArrayList<>();
    private final List<Listener> listeners = new ArrayList<>();
    private long sequence;

    /**
     * Erzeugt eine leere Sicht.
     *
     * @param key        stabiler Schlüssel eines Elements
     * @param filter     Prädikat
     * @param comparator Sortierung; Gleichstände behalten die Einfügereihenfolge
     */
    public ObservableFilteredList(Function<? super E, ? extends K> key, Predicate<? super E> filter,
            Comparator<? super E> comparator) {
        this.key = Objects.requireNonNull(key, "key");
        this.filter = Objects.requireNonNull(filter, "filter");
        Objects.requireNonNull(comparator, "comparator");
        this.order = (a, b) -> {
            int result = comparator.compare(a.item(), b.item());
            return result != 0 ? result : Long.compare(a.sequence(), b.sequence());
        };
    }

    /**
     * Registriert einen Beobachter.
     *
     * @param listener Beobachter
     */
    public void addListener(Listener listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Fügt ein Element ein oder ersetzt das mit gleichem Schlüssel.
     *
     * @param item Element
     */
    public void upsert(E item) {
        K k = key.apply(item);
        Entry<E> old = entries.get(k);
        if (old != null && old.item().equals(item)) {
            return;
        }
        Entry<E> entry = new Entry<>(item, old != null ? old.sequence() : sequence++);
        entries.put(k, entry);
        int from = detach(old);
        int to = -1;
        if (filter.test(item)) {
            to = -Collections.binarySearch(view, entry, order) - 1;
            view.add(to, entry);
        }
        fire(from, to);
    }

    /**
     * Entfernt ein Element.
     *
     * @param itemKey Schlüssel
     */
    public void removeKey(K itemKey) {
        fire(detach(entries.remove(itemKey)), -1);
    }

    /**
     * Gleicht mit dem Stand der Quellliste ab; nur geänderte Elemente werden umsortiert.
     *
     * @param source Quellliste
     */
    public void sync(Collection<? extends E> source) {
        Set<K> present = new HashSet<>();
        for (E item : source) {
            present.add(key.apply(item));
            upsert(item);
        }
        for (K stale : new ArrayList<>(entries.keySet())) {
            if (!present.contains(stale)) {
                removeKey(stale);
            }
        }
    }

    /**
     * Gleicht mit einer Liste im {@link StateStore} ab; fehlt sie, wird die Sicht leer.
     *
     * @param store Variablen
     * @param path  Name der Listen-Variable
     * @param type  Elementtyp
     */
    public void sync(StateStore store, String path, Class<E> type) {
        Object value = store.get(path);
        List<E> source = new ArrayList<>();
        if (value instanceof Collection<?> collection) {
            collection.forEach(item -> source.add(type.cast(item)));
        }
        sync(source);
    }

    private int detach(Entry<E> old) {
        if (old == null) {
            return -1;
        }
        int index = Collections.binarySearch(view, old, order);
        if (index < 0) {
            return -1;
        }
        view.remove(index);
        return index;
    }

    private void fire(int oldIndex, int newIndex) {
        if (oldIndex >= 0 || newIndex >= 0) {
            listeners.forEach(listener -> listener.changed(oldIndex, newIndex));
        }
    }

    @Override
    public E get(int index) {
        return view.get(index).item();
    }

    @Override
    public int size() {
        return view.size();
    }
}

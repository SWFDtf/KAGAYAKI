package de.swfdtf.state;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;

/**
 * Schlüsselbasierter Listen-Reconciler ({@code #1857}): gleicht eine Liste mit ihren Knoten ab. Knoten mit bekanntem
 * Schlüssel bleiben dieselbe Instanz (Fokus und Animation bleiben erhalten); die längste aufsteigende Teilfolge der
 * alten Positionen bleibt stehen, nur der Rest wird verschoben.
 *
 * @param <T> Datenelement
 * @param <K> Schlüssel
 * @param <N> Knoten, z. B. {@code UiNode}
 */
public final class KeyedListReconciler<T, K, N> {

    /**
     * Container, der die Änderungen ausführt.
     *
     * @param <N> Knoten
     */
    public interface Host<N> {
        /**
         * Fügt einen neuen Knoten ein oder verschiebt einen vorhandenen.
         *
         * @param node   Knoten
         * @param before Nachfolger oder {@code null} für das Ende
         */
        void insertBefore(N node, N before);

        /**
         * Entfernt einen Knoten.
         *
         * @param node Knoten
         */
        void remove(N node);
    }

    private final Function<? super T, ? extends K> key;
    private final Function<? super T, ? extends N> factory;
    private final BiConsumer<? super N, ? super T> updater;
    private List<K> keys = new ArrayList<>();
    private Map<K, N> nodes = new HashMap<>();

    /**
     * Erzeugt den Reconciler.
     *
     * @param key     Schlüssel eines Elements
     * @param factory erzeugt den Knoten eines neuen Elements
     * @param updater aktualisiert den Knoten eines vorhandenen Elements
     */
    public KeyedListReconciler(Function<? super T, ? extends K> key, Function<? super T, ? extends N> factory,
            BiConsumer<? super N, ? super T> updater) {
        this.key = Objects.requireNonNull(key, "key");
        this.factory = Objects.requireNonNull(factory, "factory");
        this.updater = Objects.requireNonNull(updater, "updater");
    }

    /**
     * Gleicht den Host mit {@code items} ab.
     *
     * @param items neue Liste
     * @param host  Container mit dem Stand des letzten Aufrufs
     * @return Knoten in neuer Reihenfolge
     * @throws IllegalArgumentException bei doppeltem Schlüssel
     */
    public List<N> reconcile(List<? extends T> items, Host<N> host) {
        List<K> newKeys = new ArrayList<>(items.size());
        Set<K> present = new HashSet<>();
        for (T item : items) {
            K k = key.apply(item);
            if (!present.add(k)) {
                throw new IllegalArgumentException("Doppelter Schlüssel: " + k);
            }
            newKeys.add(k);
        }
        Map<K, Integer> oldIndex = new HashMap<>();
        for (int i = 0; i < keys.size(); i++) {
            K k = keys.get(i);
            if (present.contains(k)) {
                oldIndex.put(k, i);
            } else {
                host.remove(nodes.get(k));
            }
        }
        int[] sources = new int[newKeys.size()];
        for (int i = 0; i < sources.length; i++) {
            sources[i] = oldIndex.getOrDefault(newKeys.get(i), -1);
        }
        boolean[] stays = longestIncreasing(sources);
        Map<K, N> next = new HashMap<>();
        List<N> result = new ArrayList<>(newKeys.size());
        for (int i = 0; i < newKeys.size(); i++) {
            T item = items.get(i);
            N node = nodes.get(newKeys.get(i));
            if (sources[i] < 0) {
                node = factory.apply(item);
            } else {
                updater.accept(node, item);
            }
            next.put(newKeys.get(i), node);
            result.add(node);
        }
        N before = null;
        for (int i = result.size() - 1; i >= 0; i--) {
            N node = result.get(i);
            if (!stays[i]) {
                host.insertBefore(node, before);
            }
            before = node;
        }
        keys = newKeys;
        nodes = next;
        return result;
    }

    /** Markiert eine längste aufsteigende Teilfolge; negative Werte (neue Elemente) zählen nicht. */
    private static boolean[] longestIncreasing(int[] values) {
        int[] tails = new int[values.length];
        int[] previous = new int[values.length];
        int length = 0;
        for (int i = 0; i < values.length; i++) {
            if (values[i] < 0) {
                continue;
            }
            int low = 0;
            int high = length;
            while (low < high) {
                int mid = (low + high) >>> 1;
                if (values[tails[mid]] < values[i]) {
                    low = mid + 1;
                } else {
                    high = mid;
                }
            }
            previous[i] = low > 0 ? tails[low - 1] : -1;
            tails[low] = i;
            length = Math.max(length, low + 1);
        }
        boolean[] marked = new boolean[values.length];
        for (int i = length > 0 ? tails[length - 1] : -1; i >= 0; i = previous[i]) {
            marked[i] = true;
        }
        return marked;
    }
}

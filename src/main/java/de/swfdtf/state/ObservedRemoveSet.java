package de.swfdtf.state;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Observed-remove set for cloud sync of collections ({@code #2273}). A remove only cancels the additions it has seen,
 * so merging is commutative, associative and idempotent. Not thread-safe.
 *
 * @param <E> element type
 */
public final class ObservedRemoveSet<E> {

    private final Map<E, Set<String>> added = new HashMap<>();
    private final Set<String> removed = new HashSet<>();

    /** Creates an empty set. */
    public ObservedRemoveSet() {
    }

    /**
     * Adds an element.
     *
     * @param element element
     */
    public void add(E element) {
        added.computeIfAbsent(element, e -> new HashSet<>()).add(UUID.randomUUID().toString());
    }

    /**
     * Removes the additions of an element known here.
     *
     * @param element element
     */
    public void remove(E element) {
        removed.addAll(added.getOrDefault(element, Set.of()));
    }

    /**
     * Takes over the state of another replica.
     *
     * @param other replica
     */
    public void merge(ObservedRemoveSet<E> other) {
        other.added.forEach((element, tags) -> added.computeIfAbsent(element, e -> new HashSet<>()).addAll(tags));
        removed.addAll(other.removed);
    }

    /**
     * Present elements.
     *
     * @return copy
     */
    public Set<E> elements() {
        Set<E> present = new HashSet<>();
        added.forEach((element, tags) -> {
            if (!removed.containsAll(tags)) {
                present.add(element);
            }
        });
        return present;
    }
}

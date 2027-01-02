package de.swfdtf.state;

import java.util.ArrayList;
import java.util.List;

/**
 * Register that keeps both values after concurrent writes until one write has seen them ({@code #2320}).
 * A map of slots to registers gives a CRDT map.
 *
 * @param <V> value type
 */
public final class MultiValueRegister<V> {

    private record Version<V>(VectorClock clock, V value) {
    }

    private final List<Version<V>> versions = new ArrayList<>();

    /** Creates an empty register. */
    public MultiValueRegister() {
    }

    /**
     * Writes a value that supersedes everything currently visible here.
     *
     * @param device writing device
     * @param value  value
     */
    public void set(String device, V value) {
        VectorClock clock = VectorClock.empty();
        for (Version<V> version : versions) {
            clock = clock.merge(version.clock());
        }
        versions.clear();
        versions.add(new Version<>(clock.increment(device), value));
    }

    /**
     * Takes over the state of another replica.
     *
     * @param other other replica
     */
    public void merge(MultiValueRegister<V> other) {
        for (Version<V> incoming : List.copyOf(other.versions)) {
            boolean known = versions.stream().anyMatch(own -> {
                VectorClock.Order order = incoming.clock().compare(own.clock());
                return order == VectorClock.Order.BEFORE || order == VectorClock.Order.EQUAL;
            });
            if (!known) {
                versions.removeIf(own -> own.clock().compare(incoming.clock()) == VectorClock.Order.BEFORE);
                versions.add(incoming);
            }
        }
    }

    /**
     * Current values; more than one means an unresolved conflict.
     *
     * @return values
     */
    public List<V> values() {
        return versions.stream().map(Version::value).toList();
    }
}

package de.swfdtf.state;

import java.util.Collections;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Unveränderliche Vektoruhr (Geräte-ID → Zähler) für die kausale Ordnung von Save-Ständen über Geräte
 * hinweg ({@code #2225}).
 */
public final class VectorClock {

    private static final VectorClock EMPTY = new VectorClock(new TreeMap<>());

    private final TreeMap<String, Long> counters;

    /** Kausale Beziehung zweier Vektoruhren. */
    public enum Order {
        /** Diese Uhr liegt kausal vor der anderen. */
        BEFORE,
        /** Diese Uhr liegt kausal nach der anderen. */
        AFTER,
        /** Beide Uhren sind identisch. */
        EQUAL,
        /** Keine Uhr dominiert (nebenläufige Änderungen). */
        CONCURRENT
    }

    private VectorClock(TreeMap<String, Long> counters) {
        this.counters = counters;
    }

    /**
     * Leere Vektoruhr.
     *
     * @return leere Uhr
     */
    public static VectorClock empty() {
        return EMPTY;
    }

    /**
     * Erzeugt eine Uhr aus expliziten Zählern.
     *
     * @param counters Geräte-ID → Zähler (nicht negativ)
     * @return Vektoruhr
     */
    public static VectorClock of(Map<String, Long> counters) {
        TreeMap<String, Long> copy = new TreeMap<>();
        counters.forEach((device, value) -> {
            if (value < 0) {
                throw new IllegalArgumentException("Zähler muss >= 0 sein: " + device);
            }
            if (value > 0) {
                copy.put(Objects.requireNonNull(device), value);
            }
        });
        return new VectorClock(copy);
    }

    /**
     * Erhöht den Zähler eines Geräts um eins.
     *
     * @param deviceId Geräte-ID
     * @return neue Uhr
     */
    public VectorClock increment(String deviceId) {
        TreeMap<String, Long> copy = new TreeMap<>(counters);
        copy.merge(Objects.requireNonNull(deviceId), 1L, Long::sum);
        return new VectorClock(copy);
    }

    /**
     * Bildet das komponentenweise Maximum.
     *
     * @param other andere Uhr
     * @return vereinigte Uhr
     */
    public VectorClock merge(VectorClock other) {
        TreeMap<String, Long> copy = new TreeMap<>(counters);
        other.counters.forEach((device, value) -> copy.merge(device, value, Math::max));
        return new VectorClock(copy);
    }

    /**
     * Vergleicht diese Uhr kausal mit einer anderen.
     *
     * @param other andere Uhr
     * @return kausale Beziehung
     */
    public Order compare(VectorClock other) {
        boolean less = false;
        boolean greater = false;
        TreeMap<String, Long> all = new TreeMap<>(counters);
        other.counters.forEach(all::putIfAbsent);
        for (String device : all.keySet()) {
            long mine = get(device);
            long theirs = other.get(device);
            if (mine < theirs) {
                less = true;
            } else if (mine > theirs) {
                greater = true;
            }
        }
        if (less && greater) {
            return Order.CONCURRENT;
        }
        if (less) {
            return Order.BEFORE;
        }
        return greater ? Order.AFTER : Order.EQUAL;
    }

    /**
     * Zähler eines Geräts ({@code 0}, falls unbekannt).
     *
     * @param deviceId Geräte-ID
     * @return Zähler
     */
    public long get(String deviceId) {
        return counters.getOrDefault(deviceId, 0L);
    }

    /**
     * Unveränderliche, sortierte Sicht auf alle Zähler.
     *
     * @return Zähler
     */
    public Map<String, Long> counters() {
        return Collections.unmodifiableMap(counters);
    }

    @Override
    public boolean equals(Object obj) {
        return obj instanceof VectorClock other && counters.equals(other.counters);
    }

    @Override
    public int hashCode() {
        return counters.hashCode();
    }

    @Override
    public String toString() {
        return counters.toString();
    }
}

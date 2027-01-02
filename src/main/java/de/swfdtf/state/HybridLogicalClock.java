package de.swfdtf.state;

import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * Hybrid logical clock ({@code #2272}): timestamps follow the wall clock but never go backwards behind anything
 * already seen, so an event written after receiving another one always orders after it, even if the local clock is
 * wrong. Thread-safe.
 */
public final class HybridLogicalClock {

    /**
     * A timestamp.
     *
     * @param millis  wall-clock component
     * @param counter tie breaker within one millisecond
     * @param node    device id, last tie breaker
     */
    public record Stamp(long millis, int counter, String node) implements Comparable<Stamp> {
        @Override
        public int compareTo(Stamp other) {
            int byTime = Long.compare(millis, other.millis);
            if (byTime != 0) {
                return byTime;
            }
            int byCounter = Integer.compare(counter, other.counter);
            return byCounter != 0 ? byCounter : node.compareTo(other.node);
        }
    }

    private final String node;
    private final LongSupplier wallClock;
    private long millis;
    private int counter;

    /**
     * Creates the clock.
     *
     * @param node      device id
     * @param wallClock milliseconds since the epoch
     */
    public HybridLogicalClock(String node, LongSupplier wallClock) {
        this.node = Objects.requireNonNull(node, "node");
        this.wallClock = Objects.requireNonNull(wallClock, "wallClock");
    }

    /**
     * Stamps a local event.
     *
     * @return timestamp greater than all earlier ones of this clock
     */
    public synchronized Stamp now() {
        long wall = wallClock.getAsLong();
        if (wall > millis) {
            millis = wall;
            counter = 0;
        } else if (counter == Integer.MAX_VALUE) {
            millis++;
            counter = 0;
        } else {
            counter++;
        }
        return new Stamp(millis, counter, node);
    }

    /**
     * Takes over a stamp received from another device.
     *
     * @param remote received stamp
     * @return local stamp ordered after {@code remote}
     */
    public synchronized Stamp observe(Stamp remote) {
        if (remote.millis() > millis || remote.millis() == millis && remote.counter() > counter) {
            millis = remote.millis();
            counter = remote.counter();
        }
        return now();
    }
}

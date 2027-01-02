package de.swfdtf.state;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

/**
 * Keeps the latest {@value #CAPACITY} system events during replay verification, so a hash drift can be reported with
 * what led to it ({@code #2296}). Not thread-safe.
 */
public final class DesyncStacktraceCapturer {

    /** Events kept. */
    public static final int CAPACITY = 64;

    /**
     * One event.
     *
     * @param tick   logic tick
     * @param kind   for example {@code label}, {@code java} or {@code asset}
     * @param detail name
     */
    public record Event(long tick, String kind, String detail) {
    }

    /**
     * A report.
     *
     * @param tick         tick of the divergence
     * @param divergingKey first differing state key
     * @param events       preceding events, oldest first
     */
    public record Report(long tick, String divergingKey, List<Event> events) {
    }

    private final ArrayDeque<Event> events = new ArrayDeque<>(CAPACITY);

    /** Creates an empty buffer. */
    public DesyncStacktraceCapturer() {
    }

    /**
     * Notes an event.
     *
     * @param tick   logic tick
     * @param kind   event kind
     * @param detail name
     */
    public void event(long tick, String kind, String detail) {
        if (events.size() == CAPACITY) {
            events.removeFirst();
        }
        events.addLast(new Event(tick, kind, detail));
    }

    /**
     * Builds the report for a divergence.
     *
     * @param tick         tick
     * @param divergingKey key
     * @return report
     */
    public Report capture(long tick, String divergingKey) {
        return new Report(tick, divergingKey, new ArrayList<>(events));
    }
}

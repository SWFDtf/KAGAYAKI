package de.swfdtf.state;

import java.util.Comparator;
import java.util.PriorityQueue;

/**
 * Timers counted in logic ticks instead of wall-clock time ({@code #2301}). Due timers run in the order of their due
 * tick and then of their creation, however many ticks pass per frame. Not thread-safe.
 */
public final class DeterministicTimerScheduler {

    private record Timer(long due, long sequence, Runnable action) {
    }

    private final PriorityQueue<Timer> timers =
            new PriorityQueue<>(Comparator.comparingLong(Timer::due).thenComparingLong(Timer::sequence));
    private long tick;
    private long sequence;

    /** Creates a scheduler at tick zero. */
    public DeterministicTimerScheduler() {
    }

    /**
     * Schedules an action.
     *
     * @param ticks  delay, at least {@code 1}
     * @param action action
     */
    public void after(long ticks, Runnable action) {
        if (ticks < 1) {
            throw new IllegalArgumentException("ticks must be >= 1");
        }
        timers.add(new Timer(Math.addExact(tick, ticks), sequence++, action));
    }

    /** Advances one logic tick and runs the due timers. */
    public void tick() {
        tick++;
        while (!timers.isEmpty() && timers.peek().due() <= tick) {
            timers.poll().action().run();
        }
    }

    /**
     * Current logic tick.
     *
     * @return tick
     */
    public long now() {
        return tick;
    }
}

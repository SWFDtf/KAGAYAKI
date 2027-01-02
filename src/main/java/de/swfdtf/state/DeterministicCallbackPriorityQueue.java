package de.swfdtf.state;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Runs callbacks of a logic tick in registration order, whatever order the threads deliver them ({@code #2359}). */
public final class DeterministicCallbackPriorityQueue {

    private final Map<Long, TreeMap<Long, Runnable>> due = new TreeMap<>();
    private long sequence;

    /** Creates an empty queue. */
    public DeterministicCallbackPriorityQueue() {
    }

    /**
     * Reserves a position; call from the logic thread.
     *
     * @return sequence number for {@link #deliver}
     */
    public synchronized long register() {
        return sequence++;
    }

    /**
     * Hands over a callback from any thread.
     *
     * @param tick     tick to run in
     * @param number   registration number
     * @param callback callback
     */
    public synchronized void deliver(long tick, long number, Runnable callback) {
        due.computeIfAbsent(tick, t -> new TreeMap<>()).put(number, callback);
    }

    /**
     * Runs everything delivered for a tick.
     *
     * @param tick tick
     */
    public void run(long tick) {
        List<Runnable> callbacks;
        synchronized (this) {
            TreeMap<Long, Runnable> batch = due.remove(tick);
            callbacks = batch == null ? List.of() : new ArrayList<>(batch.values());
        }
        callbacks.forEach(Runnable::run);
    }
}

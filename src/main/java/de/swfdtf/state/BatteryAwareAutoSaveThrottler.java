package de.swfdtf.state;

import java.util.ArrayDeque;
import java.util.Queue;

/** Holds back maintenance work on low battery; manual saves are never delayed ({@code #2399}). */
public final class BatteryAwareAutoSaveThrottler {

    private static final int LOW_PERCENT = 20;

    private final Queue<Runnable> deferred = new ArrayDeque<>();
    private boolean low;

    /** Creates a throttler that assumes mains power. */
    public BatteryAwareAutoSaveThrottler() {
    }

    /**
     * Reports the power state; waiting jobs run as soon as it recovers.
     *
     * @param percent    battery charge
     * @param charging   on a charger
     * @param powerSaver energy saving mode of the system
     */
    public void power(int percent, boolean charging, boolean powerSaver) {
        low = !charging && (powerSaver || percent <= LOW_PERCENT);
        while (!low && !deferred.isEmpty()) {
            deferred.poll().run();
        }
    }

    /**
     * Runs a save the player asked for, immediately.
     *
     * @param save job
     */
    public void manualSave(Runnable save) {
        save.run();
    }

    /**
     * Runs compaction or a cloud scrub now, or later on low battery.
     *
     * @param job maintenance
     */
    public void maintenance(Runnable job) {
        if (low) {
            deferred.add(job);
        } else {
            job.run();
        }
    }

    /**
     * Jobs waiting for power.
     *
     * @return count
     */
    public int waiting() {
        return deferred.size();
    }
}

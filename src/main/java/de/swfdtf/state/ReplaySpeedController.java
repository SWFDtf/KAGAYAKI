package de.swfdtf.state;

import java.util.function.LongConsumer;

/**
 * Replay speed from 0.25x to 16x ({@code #2297}): the speed only changes how many fixed logic ticks run per rendered
 * frame, never the tick length, so the state at a given tick is the same at every speed. Not thread-safe.
 */
public final class ReplaySpeedController {

    private double speed = 1.0;
    private double accumulator;
    private long tick;

    /** Creates a controller at normal speed and tick zero. */
    public ReplaySpeedController() {
    }

    /**
     * Sets the speed.
     *
     * @param value ticks per frame, clamped to {@code [0.25, 16]}
     */
    public void setSpeed(double value) {
        speed = Double.isFinite(value) ? Math.clamp(value, 0.25, 16.0) : 1.0;
    }

    /**
     * Runs the ticks due for one rendered frame.
     *
     * @param lastTick tick to stop at
     * @param step     advances the simulation by one tick; receives the tick index
     * @return ticks run
     */
    public int frame(long lastTick, LongConsumer step) {
        accumulator += speed;
        int run = 0;
        while (accumulator >= 1.0 && tick < lastTick) {
            step.accept(tick++);
            accumulator -= 1.0;
            run++;
        }
        if (tick >= lastTick) {
            accumulator = 0;
        }
        return run;
    }

    /**
     * Next tick to run.
     *
     * @return tick index
     */
    public long tick() {
        return tick;
    }
}

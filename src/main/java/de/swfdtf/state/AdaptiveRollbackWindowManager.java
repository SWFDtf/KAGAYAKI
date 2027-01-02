package de.swfdtf.state;

import java.util.Map;
import java.util.NavigableMap;
import java.util.TreeMap;

/**
 * Rollback history that thins out with age: the last 100 steps all, the 1,000 before every tenth, older ones
 * only chapter starts, always below a byte budget ({@code #2325}).
 */
public final class AdaptiveRollbackWindowManager {

    /** Default memory limit. */
    public static final long DEFAULT_BUDGET = 16L * 1024 * 1024;

    private static final int EXACT = 100;
    private static final int SPARSE = 1000;
    private static final int STRIDE = 10;

    private record Frame(byte[] state, boolean chapterStart) {
    }

    private final long budget;
    private final NavigableMap<Long, Frame> frames = new TreeMap<>();
    private long bytes;

    /**
     * Creates a window.
     *
     * @param budget byte limit for the stored states
     */
    public AdaptiveRollbackWindowManager(long budget) {
        this.budget = budget;
    }

    /**
     * Records a step; steps from this one on are discarded first.
     *
     * @param step         step number, normally the previous one plus one
     * @param state        state
     * @param chapterStart keep as long-term keyframe
     */
    public void record(long step, byte[] state, boolean chapterStart) {
        var future = frames.tailMap(step, true);
        future.values().forEach(frame -> bytes -= frame.state().length);
        future.clear();
        frames.put(step, new Frame(state.clone(), chapterStart));
        bytes += state.length;
        // Only the step that just left a window can have become removable.
        drop(step - EXACT);
        drop(step - EXACT - SPARSE);
        while (bytes > budget && frames.size() > 1) {
            bytes -= frames.pollFirstEntry().getValue().state().length;
        }
    }

    /**
     * The newest kept state at or before a step.
     *
     * @param step wanted step
     * @return step and state, or {@code null} if older than the history
     */
    public Map.Entry<Long, byte[]> floor(long step) {
        var entry = frames.floorEntry(step);
        return entry == null ? null : Map.entry(entry.getKey(), entry.getValue().state().clone());
    }

    /**
     * Memory held by the states.
     *
     * @return bytes
     */
    public long bytes() {
        return bytes;
    }

    private void drop(long step) {
        Frame frame = frames.get(step);
        if (frame == null || frame.chapterStart()) {
            return;
        }
        boolean sparseWindow = frames.lastKey() - step < EXACT + SPARSE;
        if (!sparseWindow || Math.floorMod(step, STRIDE) != 0) {
            frames.remove(step);
            bytes -= frame.state().length;
        }
    }
}

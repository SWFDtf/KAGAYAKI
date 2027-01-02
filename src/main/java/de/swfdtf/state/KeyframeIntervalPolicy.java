package de.swfdtf.state;

import java.util.ArrayList;
import java.util.List;

/**
 * Keyframe with binary deltas that starts a new keyframe by itself ({@code #2252}): when more than
 * {@value #MAX_DEPTH} deltas would follow one base, or together they exceed half of its size. Every delta refers to
 * the keyframe, so reading any save costs one delta however long the chain is. Not thread-safe.
 */
public final class KeyframeIntervalPolicy {

    /** Longest allowed delta chain. */
    public static final int MAX_DEPTH = 32;

    private final BinaryDeltaEncoder encoder = new BinaryDeltaEncoder();
    private final List<byte[]> deltas = new ArrayList<>();
    private byte[] base;
    private long deltaBytes;
    private int keyframes;

    /** Creates an empty chain. */
    public KeyframeIntervalPolicy() {
    }

    /**
     * Appends a save.
     *
     * @param snapshot serialized state
     */
    public void append(byte[] snapshot) {
        byte[] delta = base == null ? null : encoder.encode(base, snapshot);
        if (delta == null || deltas.size() >= MAX_DEPTH || deltaBytes + delta.length > base.length / 2) {
            base = snapshot.clone();
            deltas.clear();
            deltaBytes = 0;
            keyframes++;
        } else {
            deltas.add(delta);
            deltaBytes += delta.length;
        }
    }

    /**
     * Rebuilds the newest save from the keyframe and its delta.
     *
     * @return serialized state
     */
    public byte[] read() {
        if (base == null) {
            throw new IllegalStateException("nothing saved yet");
        }
        return deltas.isEmpty() ? base.clone() : encoder.apply(base, deltas.get(deltas.size() - 1));
    }

    /**
     * Deltas after the current keyframe.
     *
     * @return chain length
     */
    public int depth() {
        return deltas.size();
    }

    /**
     * Keyframes started so far.
     *
     * @return count
     */
    public int keyframes() {
        return keyframes;
    }
}

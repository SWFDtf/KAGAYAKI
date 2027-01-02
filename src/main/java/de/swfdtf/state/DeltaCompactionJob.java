package de.swfdtf.state;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Merges a long chain of binary deltas into one, on a virtual thread ({@code #2258}).
 *
 * <p>Readers see an immutable {@link Chain} that is replaced by a single compare-and-set, so they never wait
 * for the job. Virtual threads have no priority; the caller starts the job while the game is idle or paused.</p>
 */
public final class DeltaCompactionJob {

    /**
     * A base state followed by deltas, each against its predecessor.
     *
     * @param base   full state
     * @param deltas deltas in order
     */
    public record Chain(byte[] base, List<byte[]> deltas) {

        /** Copies the list. */
        public Chain {
            deltas = List.copyOf(deltas);
        }

        /**
         * Rebuilds the newest state.
         *
         * @return state after all deltas
         */
        public byte[] latest() {
            BinaryDeltaEncoder encoder = new BinaryDeltaEncoder();
            byte[] state = base;
            for (byte[] delta : deltas) {
                state = encoder.apply(state, delta);
            }
            return state;
        }
    }

    private final AtomicReference<Chain> chain;

    /**
     * Wraps a chain.
     *
     * @param initial current chain
     */
    public DeltaCompactionJob(Chain initial) {
        this.chain = new AtomicReference<>(initial);
    }

    /**
     * The current chain; never blocks.
     *
     * @return chain
     */
    public Chain chain() {
        return chain.get();
    }

    /**
     * Adds a delta; never blocks.
     *
     * @param delta delta against {@code chain().latest()}
     */
    public void append(byte[] delta) {
        chain.updateAndGet(current -> {
            List<byte[]> deltas = new ArrayList<>(current.deltas());
            deltas.add(delta);
            return new Chain(current.base(), deltas);
        });
    }

    /**
     * Compacts everything present now into base plus one delta. Deltas appended meanwhile are kept.
     *
     * @return the running virtual thread
     */
    public Thread start() {
        return Thread.ofVirtual().name("delta-compaction").start(this::compact);
    }

    private void compact() {
        Chain seen = chain.get();
        if (seen.deltas().size() < 2) {
            return;
        }
        byte[] merged = new BinaryDeltaEncoder().encode(seen.base(), seen.latest());
        chain.updateAndGet(current -> {
            // Another compaction won the race: leave its result in place.
            if (current.base() != seen.base() || current.deltas().size() < seen.deltas().size()
                    || current.deltas().get(0) != seen.deltas().get(0)) {
                return current;
            }
            List<byte[]> deltas = new ArrayList<>();
            deltas.add(merged);
            deltas.addAll(current.deltas().subList(seen.deltas().size(), current.deltas().size()));
            return new Chain(current.base(), deltas);
        });
    }
}

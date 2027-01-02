package de.swfdtf.state;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Tells listeners about a state change only after it is safely on disk ({@code #2309}).
 */
public final class TransactionalBatchCommitObserver {

    /** Writes and forces a batch to disk. */
    @FunctionalInterface
    public interface Persist {
        /**
         * Returns only when the data is durable.
         *
         * @throws IOException if writing or syncing fails
         */
        void run() throws IOException;
    }

    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    /** Creates an observer without listeners. */
    public TransactionalBatchCommitObserver() {
    }

    /**
     * Adds a UI, audio or achievement listener.
     *
     * @param listener callback
     */
    public void addListener(Runnable listener) {
        listeners.add(listener);
    }

    /**
     * Persists a batch and then notifies.
     *
     * @param persist write including {@code fsync}
     * @throws IOException from {@code persist}; no listener runs then
     */
    public void commit(Persist persist) throws IOException {
        persist.run();
        listeners.forEach(Runnable::run);
    }
}

package de.swfdtf.state;

import java.util.HashMap;
import java.util.Map;

/**
 * Keeps snapshot roots alive while a background export reads them; only pinned versions wait for reclamation
 * ({@code #2342}).
 *
 * @param <T> snapshot root
 */
public final class SnapshotPinRegistry<T> {

    private static final class Version<T> {
        private final T root;
        private final Runnable release;
        private int pins;
        private boolean retired;

        private Version(T root, Runnable release) {
            this.root = root;
            this.release = release;
        }
    }

    /** Pin on one version; close with try-with-resources. */
    public final class Handle implements AutoCloseable {
        private final long id;
        private final T root;
        private boolean closed;

        private Handle(long id, T root) {
            this.id = id;
            this.root = root;
        }

        /**
         * The pinned root.
         *
         * @return root
         */
        public T root() {
            return root;
        }

        @Override
        public void close() {
            synchronized (SnapshotPinRegistry.this) {
                if (closed) {
                    return;
                }
                closed = true;
                Version<T> version = versions.get(id);
                version.pins--;
                reclaim(id, version);
            }
        }
    }

    private final Map<Long, Version<T>> versions = new HashMap<>();
    private long next;

    /** Creates an empty registry. */
    public SnapshotPinRegistry() {
    }

    /**
     * Adds a version.
     *
     * @param root    snapshot root
     * @param release frees it
     * @return version id
     */
    public synchronized long publish(T root, Runnable release) {
        versions.put(next, new Version<>(root, release));
        return next++;
    }

    /**
     * Pins a version.
     *
     * @param id version id
     * @return handle
     * @throws IllegalStateException if the version is retired or gone
     */
    public synchronized Handle pin(long id) {
        Version<T> version = versions.get(id);
        if (version == null || version.retired) {
            throw new IllegalStateException("snapshot is retired: " + id);
        }
        version.pins++;
        return new Handle(id, version.root);
    }

    /**
     * Marks a version as obsolete. It is freed now, or when its last pin closes.
     *
     * @param id version id
     */
    public synchronized void retire(long id) {
        Version<T> version = versions.get(id);
        if (version != null) {
            version.retired = true;
            reclaim(id, version);
        }
    }

    /**
     * Versions not yet freed.
     *
     * @return count
     */
    public synchronized int liveVersions() {
        return versions.size();
    }

    private void reclaim(long id, Version<T> version) {
        if (version.retired && version.pins == 0) {
            versions.remove(id);
            version.release.run();
        }
    }
}

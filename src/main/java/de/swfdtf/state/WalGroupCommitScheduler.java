package de.swfdtf.state;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Appends commits to a log and shares one disk flush among all that arrive within a window ({@code #2328}). A
 * commit counts as done only after the flush that covers it.
 */
public final class WalGroupCommitScheduler implements AutoCloseable {

    /** Forces written data to disk. */
    @FunctionalInterface
    public interface Flush {

        /**
         * Flushes.
         *
         * @param channel log
         * @throws IOException on failure
         */
        void force(FileChannel channel) throws IOException;
    }

    private record Pending(byte[] data, CompletableFuture<Void> done) {
    }

    private final FileChannel log;
    private final Flush flush;
    private final long windowMillis;
    private final ScheduledExecutorService writer = Executors.newSingleThreadScheduledExecutor(
            Thread.ofPlatform().daemon().name("wal-group-commit").factory());
    private final List<Pending> queue = new ArrayList<>();
    private boolean closed;
    private int flushes;

    /**
     * Opens the log for appending.
     *
     * @param file         log file
     * @param windowMillis collection window, 8 ms for the game
     * @param flush        normally {@code channel -> channel.force(false)}
     * @throws IOException if the file cannot be opened
     */
    public WalGroupCommitScheduler(Path file, long windowMillis, Flush flush) throws IOException {
        this.log = FileChannel.open(file, StandardOpenOption.CREATE, StandardOpenOption.WRITE,
                StandardOpenOption.APPEND);
        this.windowMillis = windowMillis;
        this.flush = flush;
    }

    /**
     * Queues one record.
     *
     * @param record bytes to append
     * @return completes after the record is durable, or fails with the write error
     */
    public synchronized CompletableFuture<Void> commit(byte[] record) {
        if (closed) {
            throw new IllegalStateException("scheduler is closed");
        }
        CompletableFuture<Void> done = new CompletableFuture<>();
        queue.add(new Pending(record.clone(), done));
        if (queue.size() == 1) {
            writer.schedule(this::drain, windowMillis, TimeUnit.MILLISECONDS);
        }
        return done;
    }

    /**
     * Number of flushes so far.
     *
     * @return count
     */
    public synchronized int flushes() {
        return flushes;
    }

    private void drain() {
        List<Pending> batch;
        synchronized (this) {
            batch = new ArrayList<>(queue);
            queue.clear();
        }
        if (batch.isEmpty()) {
            return;
        }
        try {
            for (Pending pending : batch) {
                ByteBuffer buffer = ByteBuffer.wrap(pending.data());
                while (buffer.hasRemaining()) {
                    log.write(buffer);
                }
            }
            flush.force(log);
            synchronized (this) {
                flushes++;
            }
            batch.forEach(pending -> pending.done().complete(null));
        } catch (IOException | RuntimeException e) {
            batch.forEach(pending -> pending.done().completeExceptionally(e));
        }
    }

    @Override
    public void close() throws IOException {
        synchronized (this) {
            closed = true;
        }
        writer.execute(this::drain);
        writer.close();
        log.close();
    }
}

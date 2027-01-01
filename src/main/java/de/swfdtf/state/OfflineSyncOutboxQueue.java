package de.swfdtf.state;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.DoubleSupplier;

/**
 * Persistent outbox for sync operations with idempotency keys and jittered exponential backoff ({@code #2276}).
 *
 * <p>Operations are journalled in a {@link WriteAheadSaveLog} and removed once the endpoint accepted them. A
 * lost acknowledgement leads to a second send with the same key; the endpoint has to ignore known keys.</p>
 */
public final class OfflineSyncOutboxQueue implements AutoCloseable {

    /** Receiving side. */
    public interface Endpoint {

        /**
         * Applies one operation; must ignore a key it has already applied.
         *
         * @param key     idempotency key
         * @param payload operation
         * @throws IOException if unreachable or the answer got lost
         */
        void apply(String key, byte[] payload) throws IOException;
    }

    private static final long BASE_DELAY_MILLIS = 500;
    private static final long MAX_DELAY_MILLIS = 300_000;
    private static final byte ENQUEUE = 1;
    private static final byte DONE = 2;

    private final WriteAheadSaveLog log;
    private final DoubleSupplier random;
    private final Map<String, byte[]> pending = new LinkedHashMap<>();
    private int failures;
    private long nextAttemptMillis;

    private OfflineSyncOutboxQueue(WriteAheadSaveLog log, DoubleSupplier random) {
        this.log = log;
        this.random = random;
    }

    /**
     * Opens the outbox and restores unsent operations.
     *
     * @param file   journal file
     * @param random jitter source in {@code [0, 1)}
     * @return outbox
     * @throws IOException on file errors
     */
    public static OfflineSyncOutboxQueue open(Path file, DoubleSupplier random) throws IOException {
        OfflineSyncOutboxQueue queue = new OfflineSyncOutboxQueue(WriteAheadSaveLog.open(file, true), random);
        for (byte[] record : queue.log.replay()) {
            ByteBuffer in = ByteBuffer.wrap(record);
            byte type = in.get();
            byte[] key = new byte[in.get()];
            in.get(key);
            String id = new String(key, StandardCharsets.US_ASCII);
            if (type == ENQUEUE) {
                byte[] payload = new byte[in.remaining()];
                in.get(payload);
                queue.pending.put(id, payload);
            } else {
                queue.pending.remove(id);
            }
        }
        return queue;
    }

    /**
     * Stores an operation durably.
     *
     * @param payload operation
     * @return its idempotency key
     * @throws IOException on file errors
     */
    public String enqueue(byte[] payload) throws IOException {
        String key = UUID.randomUUID().toString();
        log.append(record(ENQUEUE, key, payload));
        pending.put(key, payload.clone());
        return key;
    }

    /**
     * Sends pending operations in order unless a backoff is running.
     *
     * @param endpoint  receiver
     * @param nowMillis current time
     * @return number of operations acknowledged
     * @throws IOException if the journal cannot be written
     */
    public int flush(Endpoint endpoint, long nowMillis) throws IOException {
        if (nowMillis < nextAttemptMillis) {
            return 0;
        }
        int sent = 0;
        for (String key : List.copyOf(pending.keySet())) {
            try {
                endpoint.apply(key, pending.get(key));
            } catch (IOException unreachable) {
                long delay = Math.min(MAX_DELAY_MILLIS, BASE_DELAY_MILLIS << Math.min(failures++, 20));
                nextAttemptMillis = nowMillis + delay / 2 + (long) (random.getAsDouble() * delay / 2);
                return sent;
            }
            log.append(record(DONE, key, new byte[0]));
            pending.remove(key);
            failures = 0;
            nextAttemptMillis = 0;
            sent++;
        }
        if (pending.isEmpty() && sent > 0) {
            log.checkpointCompleted();
        }
        return sent;
    }

    /**
     * Number of unsent operations.
     *
     * @return count
     */
    public int size() {
        return pending.size();
    }

    /**
     * Earliest time of the next attempt.
     *
     * @return time in milliseconds, 0 if none is scheduled
     */
    public long nextAttemptMillis() {
        return nextAttemptMillis;
    }

    @Override
    public void close() throws IOException {
        log.close();
    }

    private static byte[] record(byte type, String key, byte[] payload) {
        byte[] id = key.getBytes(StandardCharsets.US_ASCII);
        return ByteBuffer.allocate(2 + id.length + payload.length)
                .put(type).put((byte) id.length).put(id).put(payload).array();
    }
}

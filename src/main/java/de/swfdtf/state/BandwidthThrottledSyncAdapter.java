package de.swfdtf.state;

import java.io.IOException;
import java.io.OutputStream;
import java.util.Objects;
import java.util.function.LongConsumer;
import java.util.function.LongSupplier;

/** Token bucket around an upload stream so that a transfer does not saturate disk or network ({@code #2278}). */
public final class BandwidthThrottledSyncAdapter extends OutputStream {

    private static final int CHUNK = 16 * 1024;

    private final OutputStream target;
    private final long bytesPerSecond;
    private final LongSupplier nanos;
    private final LongConsumer sleepNanos;
    private double tokens = CHUNK;
    private long last;

    /**
     * Wraps a stream.
     *
     * @param target         receiver
     * @param bytesPerSecond sustained rate, positive
     * @param nanos          clock
     * @param sleepNanos     waits the given time
     */
    public BandwidthThrottledSyncAdapter(OutputStream target, long bytesPerSecond, LongSupplier nanos,
                                         LongConsumer sleepNanos) {
        if (bytesPerSecond <= 0) {
            throw new IllegalArgumentException("bytesPerSecond must be positive");
        }
        this.target = target;
        this.bytesPerSecond = bytesPerSecond;
        this.nanos = nanos;
        this.sleepNanos = sleepNanos;
        this.last = nanos.getAsLong();
    }

    @Override
    public void write(int b) throws IOException {
        write(new byte[] {(byte) b}, 0, 1);
    }

    @Override
    public void write(byte[] buffer, int offset, int length) throws IOException {
        Objects.checkFromIndexSize(offset, length, buffer.length);
        for (int done = 0; done < length;) {
            int size = Math.min(CHUNK, length - done);
            take(size);
            target.write(buffer, offset + done, size);
            done += size;
        }
    }

    @Override
    public void flush() throws IOException {
        target.flush();
    }

    @Override
    public void close() throws IOException {
        target.close();
    }

    private void take(int size) {
        while (true) {
            long now = nanos.getAsLong();
            tokens = Math.min(CHUNK, tokens + (now - last) * (bytesPerSecond / 1e9));
            last = now;
            if (tokens >= size) {
                tokens -= size;
                return;
            }
            sleepNanos.accept((long) Math.ceil((size - tokens) * 1e9 / bytesPerSecond));
        }
    }
}

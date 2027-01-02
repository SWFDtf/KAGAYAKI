package de.swfdtf.state;

import java.util.Locale;
import java.util.concurrent.atomic.AtomicLongArray;

/**
 * Telemetry over delta chains: depth distribution, compression ratio and rebuild time ({@code #2345}). Recording
 * only touches preallocated counters; when disabled it does nothing.
 */
public final class DeltaChainDepthHistogram {

    private static final int BUCKETS = 16;
    private static final int RAW = BUCKETS;
    private static final int STORED = BUCKETS + 1;
    private static final int NANOS = BUCKETS + 2;
    private static final int SAMPLES = BUCKETS + 3;

    private final boolean enabled;
    private final AtomicLongArray counters = new AtomicLongArray(BUCKETS + 4);

    /**
     * Creates a histogram.
     *
     * @param enabled {@code false} for release builds
     */
    public DeltaChainDepthHistogram(boolean enabled) {
        this.enabled = enabled;
    }

    /**
     * Records one reconstruction.
     *
     * @param depth       number of deltas applied; bucket {@code b} holds depths with {@code b} significant bits
     * @param rawBytes    size of the rebuilt state
     * @param storedBytes bytes read for it
     * @param nanos       time needed
     */
    public void record(int depth, long rawBytes, long storedBytes, long nanos) {
        if (!enabled) {
            return;
        }
        int bucket = Math.min(BUCKETS - 1, Integer.SIZE - Integer.numberOfLeadingZeros(Math.max(0, depth)));
        counters.incrementAndGet(bucket);
        counters.addAndGet(RAW, rawBytes);
        counters.addAndGet(STORED, storedBytes);
        counters.addAndGet(NANOS, nanos);
        counters.incrementAndGet(SAMPLES);
    }

    /**
     * Metrics as JSON.
     *
     * @return one JSON object
     */
    public String toJson() {
        StringBuilder buckets = new StringBuilder();
        for (int i = 0; i < BUCKETS; i++) {
            buckets.append(i == 0 ? "" : ",").append(counters.get(i));
        }
        long samples = counters.get(SAMPLES);
        double ratio = counters.get(STORED) == 0 ? 0 : (double) counters.get(RAW) / counters.get(STORED);
        return String.format(Locale.ROOT, "{\"samples\":%d,\"depthBuckets\":[%s],\"compressionRatio\":%.3f,"
                + "\"meanRebuildNanos\":%d}", samples, buckets, ratio,
                samples == 0 ? 0 : counters.get(NANOS) / samples);
    }
}

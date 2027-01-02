package de.swfdtf.core;

import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;

/**
 * Kontinuierlicher Frame-Time-Perzentil-Tracker auf Basis eines HDR-Histogramms ({@code #3253}).
 *
 * <p>Erfasst Frame-Dauern in Nanosekunden allokationsfrei in logarithmisch-linearen Buckets
 * ({@code 0 ns} bis ca. {@code 34,36 s}, exakt bis {@code 255 ns}, sonst relativer Fehler {@code < 0,8 %})
 * zur präzisen Bestimmung von {@code P50}, {@code P95}, {@code P99} und {@code P99.9} sowie zur Erkennung
 * von Mikrorucklern in automatisierten Spieltests.</p>
 *
 * <p><b>Thread-Modell:</b> Der heiße Pfad ({@link #record(long)}, {@link #recordFrameDuration(long, long)})
 * ist sperren- und allokationsfrei und für den einzelnen Render-/Hauptthread ausgelegt.</p>
 */
public final class FrameTimePercentileTracker {

    /** Ziel-Framezeit bei 60 FPS in Millisekunden. */
    public static final double TARGET_60FPS_FRAME_MS = 16.6;

    private static final int SUB_BUCKET_HALF_COUNT_MAGNITUDE = 7;
    private static final int SUB_BUCKET_HALF_COUNT = 1 << SUB_BUCKET_HALF_COUNT_MAGNITUDE; // 128
    private static final int SUB_BUCKET_COUNT = SUB_BUCKET_HALF_COUNT << 1; // 256
    private static final long SUB_BUCKET_MASK = SUB_BUCKET_COUNT - 1L; // 255
    private static final int LEADING_ZERO_COUNT_BASE = Long.SIZE - (SUB_BUCKET_HALF_COUNT_MAGNITUDE + 1); // 56
    private static final int MAX_BUCKET_SHIFT = 27;
    private static final int HISTOGRAM_LENGTH = (MAX_BUCKET_SHIFT + 1) * SUB_BUCKET_HALF_COUNT + SUB_BUCKET_HALF_COUNT;

    /** Größter auflösbarer Messwert in Nanosekunden ({@code ~34,36 s}). */
    public static final long MAX_TRACKABLE_NANOS = ((long) SUB_BUCKET_COUNT << MAX_BUCKET_SHIFT) - 1L;

    private static final double NANOS_PER_MS = 1_000_000.0;

    /**
     * Unveränderlicher Perzentil-Schnappschuss aller bisher erfassten Frames.
     *
     * @param sampleCount   Anzahl erfasster Frames
     * @param minMs         exaktes Minimum in ms
     * @param meanMs        arithmetischer Mittelwert in ms
     * @param p50Ms         50.-Perzentil (Median) in ms
     * @param p95Ms         95.-Perzentil in ms
     * @param p99Ms         99.-Perzentil in ms
     * @param p999Ms        99,9.-Perzentil in ms
     * @param maxMs         exaktes Maximum in ms
     * @param overflowCount Anzahl Messwerte über {@link #MAX_TRACKABLE_NANOS}
     */
    public record Stats(
            long sampleCount,
            double minMs,
            double meanMs,
            double p50Ms,
            double p95Ms,
            double p99Ms,
            double p999Ms,
            double maxMs,
            long overflowCount
    ) {
        /** Leerer Schnappschuss ohne Messpunkte. */
        public static final Stats EMPTY = new Stats(0L, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0L);

        /**
         * Prüft, ob das {@code P99.9}-Frame-Budget eingehalten wurde.
         *
         * @param maxP999Ms erlaubtes {@code P99.9}-Limit in Millisekunden (z. B. {@link #TARGET_60FPS_FRAME_MS})
         * @return {@code true}, wenn mindestens ein Frame gemessen wurde und {@code p999Ms < maxP999Ms}
         */
        public boolean meetsBudget(double maxP999Ms) {
            return sampleCount > 0L && Double.isFinite(maxP999Ms) && p999Ms < maxP999Ms;
        }

        /**
         * Formatiert eine kompakte einzeilige Zusammenfassung mit {@code Locale.ROOT}.
         *
         * @return formatierte Kennzahlenzeile
         */
        public String formatLine() {
            return String.format(
                    Locale.ROOT,
                    "frames=%d min=%.3f ms mean=%.3f ms p50=%.3f ms p95=%.3f ms p99=%.3f ms p99.9=%.3f ms max=%.3f ms",
                    sampleCount, minMs, meanMs, p50Ms, p95Ms, p99Ms, p999Ms, maxMs);
        }
    }

    private final long[] counts = new long[HISTOGRAM_LENGTH];
    private long sampleCount;
    private long overflowCount;
    private long minNanos = Long.MAX_VALUE;
    private long maxNanos;
    private long sumNanos;

    /** Erzeugt einen leeren HDR-Frame-Time-Tracker. */
    public FrameTimePercentileTracker() {
    }

    /**
     * Erfasst eine Frame-Dauer in Nanosekunden (allokationsfrei).
     * Negative Werte werden auf {@code 0} geklemmt; Werte über {@link #MAX_TRACKABLE_NANOS}
     * landen im obersten Bucket und erhöhen {@link #overflowCount()}.
     *
     * @param durationNanos Dauer des Frames in Nanosekunden
     */
    public void record(long durationNanos) {
        long safe = Math.max(0L, durationNanos);
        long bucketValue = safe;
        if (safe > MAX_TRACKABLE_NANOS) {
            bucketValue = MAX_TRACKABLE_NANOS;
            overflowCount++;
        }
        counts[bucketIndexFor(bucketValue)]++;
        sampleCount++;
        if (safe < minNanos) {
            minNanos = safe;
        }
        if (safe > maxNanos) {
            maxNanos = safe;
        }
        sumNanos = saturatingAdd(sumNanos, safe);
    }

    /**
     * Erfasst die Dauer zwischen zwei monotonen {@code System.nanoTime()}-Zeitstempeln (allokationsfrei).
     *
     * @param startNanos Startzeitstempel in ns
     * @param endNanos   Endzeitstempel in ns
     */
    public void recordFrameDuration(long startNanos, long endNanos) {
        long elapsed = endNanos - startNanos;
        record(Math.max(0L, elapsed));
    }

    /**
     * Berechnet ein beliebiges Perzentil im HDR-Histogramm in Nanosekunden.
     *
     * @param percentile gewünschtes Perzentil in {@code [0.0, 100.0]}
     * @return Perzentilwert in Nanosekunden ({@code 0}, wenn noch keine Messwerte vorliegen)
     * @throws IllegalArgumentException wenn {@code percentile} außerhalb {@code [0.0, 100.0]} liegt
     */
    public long percentileNanos(double percentile) {
        if (!Double.isFinite(percentile) || percentile < 0.0 || percentile > 100.0) {
            throw new IllegalArgumentException("percentile muss in [0.0, 100.0] liegen: " + percentile);
        }
        if (sampleCount == 0L) {
            return 0L;
        }
        if (percentile == 0.0) {
            return minNanos;
        }
        if (percentile == 100.0) {
            return maxNanos;
        }
        long targetRank = (long) Math.ceil((percentile / 100.0) * sampleCount);
        if (targetRank < 1L) {
            targetRank = 1L;
        } else if (targetRank > sampleCount) {
            targetRank = sampleCount;
        }
        long cumulative = 0L;
        for (int i = 0; i < counts.length; i++) {
            long c = counts[i];
            if (c == 0L) {
                continue;
            }
            cumulative += c;
            if (cumulative >= targetRank) {
                long value = bucketHighValue(i);
                return Math.max(minNanos, Math.min(maxNanos, value));
            }
        }
        return maxNanos;
    }

    /**
     * Berechnet ein beliebiges Perzentil in Millisekunden.
     *
     * @param percentile gewünschtes Perzentil in {@code [0.0, 100.0]}
     * @return Perzentilwert in ms
     */
    public double percentileMs(double percentile) {
        return percentileNanos(percentile) / NANOS_PER_MS;
    }

    /**
     * Erzeugt einen unveränderlichen Schnappschuss mit {@code min}, {@code mean}, {@code P50},
     * {@code P95}, {@code P99}, {@code P99.9} und {@code max} in Millisekunden.
     *
     * @return {@link Stats}-Schnappschuss
     */
    public Stats snapshot() {
        if (sampleCount == 0L) {
            return Stats.EMPTY;
        }
        double meanMs = (sumNanos / (double) sampleCount) / NANOS_PER_MS;
        return new Stats(
                sampleCount,
                minNanos / NANOS_PER_MS,
                meanMs,
                percentileMs(50.0),
                percentileMs(95.0),
                percentileMs(99.0),
                percentileMs(99.9),
                maxNanos / NANOS_PER_MS,
                overflowCount
        );
    }

    /**
     * Addiert alle Messwerte eines anderen Trackers in diesen Tracker.
     *
     * @param other zu übernehmender Tracker (nicht {@code null})
     */
    public void merge(FrameTimePercentileTracker other) {
        Objects.requireNonNull(other, "other must not be null");
        if (other.sampleCount == 0L) {
            return;
        }
        for (int i = 0; i < counts.length; i++) {
            counts[i] += other.counts[i];
        }
        sampleCount += other.sampleCount;
        overflowCount += other.overflowCount;
        if (other.minNanos < minNanos) {
            minNanos = other.minNanos;
        }
        if (other.maxNanos > maxNanos) {
            maxNanos = other.maxNanos;
        }
        sumNanos = saturatingAdd(sumNanos, other.sumNanos);
    }

    /** Setzt alle Buckets und Statistiken auf den Ausgangszustand zurück. */
    public void reset() {
        Arrays.fill(counts, 0L);
        sampleCount = 0L;
        overflowCount = 0L;
        minNanos = Long.MAX_VALUE;
        maxNanos = 0L;
        sumNanos = 0L;
    }

    /**
     * Anzahl bisher erfasster Frames.
     *
     * @return Frame-Anzahl
     */
    public long sampleCount() {
        return sampleCount;
    }

    /**
     * Anzahl Werte oberhalb von {@link #MAX_TRACKABLE_NANOS}.
     *
     * @return Überlaufzähler
     */
    public long overflowCount() {
        return overflowCount;
    }

    /**
     * Größe des internen Histogramm-Arrays in Slots.
     *
     * @return Anzahl Buckets
     */
    public int bucketCount() {
        return counts.length;
    }

    static int bucketIndexFor(long value) {
        int leadingZeros = Long.numberOfLeadingZeros(value | SUB_BUCKET_MASK);
        int bucket = LEADING_ZERO_COUNT_BASE - leadingZeros;
        int subBucket = (int) (value >>> bucket);
        return (bucket << SUB_BUCKET_HALF_COUNT_MAGNITUDE) + subBucket;
    }

    static long bucketHighValue(int index) {
        if (index < SUB_BUCKET_COUNT) {
            return index;
        }
        int bucket = (index >>> SUB_BUCKET_HALF_COUNT_MAGNITUDE) - 1;
        int subBucket = (index & (SUB_BUCKET_HALF_COUNT - 1)) + SUB_BUCKET_HALF_COUNT;
        long low = ((long) subBucket) << bucket;
        long step = 1L << bucket;
        return low + step - 1L;
    }

    private static long saturatingAdd(long a, long b) {
        long r = a + b;
        if (((a ^ r) & (b ^ r)) < 0L) {
            return Long.MAX_VALUE;
        }
        return r;
    }
}

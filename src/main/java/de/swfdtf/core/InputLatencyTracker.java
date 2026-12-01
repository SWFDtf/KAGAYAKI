package de.swfdtf.core;

import java.util.Arrays;
import java.util.Locale;
import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * End-to-End-Input-Latenz-Profiler mit Rolling-Ringpuffer und Histogramm-Auswertung ({@code #2446}).
 *
 * <p>Misst pro Frame die Zeitspannen zwischen OS/HID-Poll ({@link #beginPoll()}), Start der
 * Tick-Verarbeitung ({@link #markTickStart()}), Abschluss der Simulation ({@link #markSimulationEnd()})
 * und Präsentation via {@code SwapBuffers} ({@link #markSwapBuffers()}) und stellt Live-Perzentile
 * ({@code P50}, {@code P95}, {@code P99}) in Millisekunden bereit.</p>
 */
public final class InputLatencyTracker {

    /** Standardkapazität des rollierenden Messfensters in Frames. */
    public static final int DEFAULT_WINDOW_CAPACITY = 512;

    /**
     * Unveränderlicher Perzentil- und Phasen-Schnappschuss über das aktuelle Rolling-Fenster.
     *
     * @param sampleCount      Anzahl aktiver Messpunkte im Fenster
     * @param p50Ms            50.-Perzentil (Median) der End-to-End-Latenz in ms
     * @param p95Ms            95.-Perzentil der End-to-End-Latenz in ms
     * @param p99Ms            99.-Perzentil der End-to-End-Latenz in ms
     * @param minMs            Minimalwert in ms
     * @param maxMs            Maximalwert in ms
     * @param meanMs           arithmetischer Mittelwert in ms
     * @param pollToTickMeanMs mittlere Dauer OS/HID-Poll bis Tick-Start in ms
     * @param tickToSimMeanMs  mittlere Dauer Tick-Start bis Simulationsende in ms
     * @param simToSwapMeanMs  mittlere Dauer Simulationsende bis SwapBuffers in ms
     */
    public record LatencySnapshot(
            int sampleCount,
            double p50Ms,
            double p95Ms,
            double p99Ms,
            double minMs,
            double maxMs,
            double meanMs,
            double pollToTickMeanMs,
            double tickToSimMeanMs,
            double simToSwapMeanMs
    ) {
        /** Leerer Schnappschuss ohne Messpunkte. */
        public static final LatencySnapshot EMPTY =
                new LatencySnapshot(0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0, 0.0);

        /**
         * Formatiert eine kompakte Statuszeile mit {@code P50}, {@code P95} und {@code P99} in ms
         * für das Studio-Live-Overlay.
         *
         * @return formatierte Overlay-Zeile
         */
        public String formatOverlayLine() {
            return String.format(
                    Locale.ROOT,
                    "Input-to-Render: P50 %.2f ms | P95 %.2f ms | P99 %.2f ms (n=%d)",
                    p50Ms, p95Ms, p99Ms, sampleCount);
        }
    }

    private final int windowCapacity;
    private final long[] endToEndNanos;
    private final long[] pollToTickNanos;
    private final long[] tickToSimNanos;
    private final long[] simToSwapNanos;
    private final long[] scratchSort;
    private LongSupplier nanoClock;

    private int writeIndex;
    private int count;

    private boolean frameOpen;
    private long activePollNanos;
    private long activeTickNanos;
    private long activeSimEndNanos;

    /** Erzeugt einen Profiler mit Standard-Fenstergröße ({@value #DEFAULT_WINDOW_CAPACITY}). */
    public InputLatencyTracker() {
        this(DEFAULT_WINDOW_CAPACITY, System::nanoTime);
    }

    /**
     * Erzeugt einen Profiler mit wählbarer Fenstergröße.
     *
     * @param windowCapacity Größe des Rolling-Fensters in Frames ({@code >= 1})
     */
    public InputLatencyTracker(int windowCapacity) {
        this(windowCapacity, System::nanoTime);
    }

    /**
     * Erzeugt einen Profiler mit konfigurierbarer Fenstergröße und injizierbarer Nanosekunden-Uhr.
     *
     * @param windowCapacity Größe des Rolling-Fensters ({@code >= 1})
     * @param nanoClock      monotone Zeitquelle in Nanosekunden
     */
    public InputLatencyTracker(int windowCapacity, LongSupplier nanoClock) {
        if (windowCapacity < 1) {
            throw new IllegalArgumentException("windowCapacity muss >= 1 sein: " + windowCapacity);
        }
        this.windowCapacity = windowCapacity;
        this.nanoClock = Objects.requireNonNull(nanoClock, "nanoClock");
        this.endToEndNanos = new long[windowCapacity];
        this.pollToTickNanos = new long[windowCapacity];
        this.tickToSimNanos = new long[windowCapacity];
        this.simToSwapNanos = new long[windowCapacity];
        this.scratchSort = new long[windowCapacity];
    }

    /** Markiert den Start des OS-/HID-Input-Polls für den laufenden Frame. */
    public synchronized void beginPoll() {
        beginPoll(nanoClock.getAsLong());
    }

    /**
     * Markiert den Start des OS-/HID-Input-Polls mit explizitem Zeitstempel.
     *
     * @param nanos monotoner Zeitstempel in ns
     */
    public synchronized void beginPoll(long nanos) {
        this.activePollNanos = nanos;
        this.activeTickNanos = nanos;
        this.activeSimEndNanos = nanos;
        this.frameOpen = true;
    }

    /** Markiert den Beginn der Fixed-Timestep-Tick-Verarbeitung. */
    public synchronized void markTickStart() {
        markTickStart(nanoClock.getAsLong());
    }

    /**
     * Markiert den Beginn der Tick-Verarbeitung mit explizitem Zeitstempel.
     *
     * @param nanos monotoner Zeitstempel in ns
     */
    public synchronized void markTickStart(long nanos) {
        if (!frameOpen) {
            return;
        }
        this.activeTickNanos = Math.max(activePollNanos, nanos);
        this.activeSimEndNanos = this.activeTickNanos;
    }

    /** Markiert das Ende der Simulationsschritte vor dem Rendern. */
    public synchronized void markSimulationEnd() {
        markSimulationEnd(nanoClock.getAsLong());
    }

    /**
     * Markiert das Ende der Simulationsschritte mit explizitem Zeitstempel.
     *
     * @param nanos monotoner Zeitstempel in ns
     */
    public synchronized void markSimulationEnd(long nanos) {
        if (!frameOpen) {
            return;
        }
        this.activeSimEndNanos = Math.max(activeTickNanos, nanos);
    }

    /** Schließt die Frame-Messung unmittelbar nach {@code SwapBuffers} ab. */
    public synchronized void markSwapBuffers() {
        markSwapBuffers(nanoClock.getAsLong());
    }

    /**
     * Schließt die Frame-Messung nach {@code SwapBuffers} mit explizitem Zeitstempel ab.
     *
     * @param nanos monotoner Zeitstempel in ns
     */
    public synchronized void markSwapBuffers(long nanos) {
        if (!frameOpen) {
            return;
        }
        long clampedSwap = Math.max(activeSimEndNanos, nanos);
        frameOpen = false;
        recordSampleInternal(activePollNanos, activeTickNanos, activeSimEndNanos, clampedSwap);
    }

    /**
     * Erfasst einen vollständigen Vier-Phasen-Messpunkt direkt in das Rolling-Fenster.
     *
     * @param pollNanos      Zeitstempel des Input-Polls
     * @param tickStartNanos Zeitstempel des Tick-Starts
     * @param simEndNanos    Zeitstempel des Simulationsendes
     * @param swapNanos      Zeitstempel der Präsentation ({@code SwapBuffers})
     */
    public synchronized void recordSample(long pollNanos, long tickStartNanos, long simEndNanos, long swapNanos) {
        long tTick = Math.max(pollNanos, tickStartNanos);
        long tSim = Math.max(tTick, simEndNanos);
        long tSwap = Math.max(tSim, swapNanos);
        recordSampleInternal(pollNanos, tTick, tSim, tSwap);
    }

    /**
     * Erfasst eine reine End-to-End-Latenzdauer in Nanosekunden.
     *
     * @param totalNanos gesamte Latenzdauer ({@code >= 0})
     */
    public synchronized void recordEndToEndNanos(long totalNanos) {
        long clamped = Math.max(0L, totalNanos);
        endToEndNanos[writeIndex] = clamped;
        pollToTickNanos[writeIndex] = 0L;
        tickToSimNanos[writeIndex] = clamped;
        simToSwapNanos[writeIndex] = 0L;
        advanceRing();
    }

    private void recordSampleInternal(long poll, long tick, long simEnd, long swap) {
        endToEndNanos[writeIndex] = Math.max(0L, swap - poll);
        pollToTickNanos[writeIndex] = Math.max(0L, tick - poll);
        tickToSimNanos[writeIndex] = Math.max(0L, simEnd - tick);
        simToSwapNanos[writeIndex] = Math.max(0L, swap - simEnd);
        advanceRing();
    }

    private void advanceRing() {
        writeIndex = (writeIndex + 1) % windowCapacity;
        if (count < windowCapacity) {
            count++;
        }
    }

    /**
     * Berechnet {@code P50}, {@code P95}, {@code P99} und die Phasenmittelwerte über das aktive
     * Rolling-Fenster.
     *
     * @return aktueller {@link LatencySnapshot}
     */
    public synchronized LatencySnapshot snapshot() {
        if (count == 0) {
            return LatencySnapshot.EMPTY;
        }
        long sumTotal = 0L;
        long sumPollTick = 0L;
        long sumTickSim = 0L;
        long sumSimSwap = 0L;
        for (int i = 0; i < count; i++) {
            long total = endToEndNanos[i];
            scratchSort[i] = total;
            sumTotal += total;
            sumPollTick += pollToTickNanos[i];
            sumTickSim += tickToSimNanos[i];
            sumSimSwap += simToSwapNanos[i];
        }
        Arrays.sort(scratchSort, 0, count);

        double invMs = 1.0 / 1_000_000.0;
        double p50 = percentile(scratchSort, count, 50.0) * invMs;
        double p95 = percentile(scratchSort, count, 95.0) * invMs;
        double p99 = percentile(scratchSort, count, 99.0) * invMs;
        double min = scratchSort[0] * invMs;
        double max = scratchSort[count - 1] * invMs;
        double mean = (sumTotal / (double) count) * invMs;
        double pollTickMean = (sumPollTick / (double) count) * invMs;
        double tickSimMean = (sumTickSim / (double) count) * invMs;
        double simSwapMean = (sumSimSwap / (double) count) * invMs;

        return new LatencySnapshot(
                count, p50, p95, p99, min, max, mean, pollTickMean, tickSimMean, simSwapMean);
    }

    /**
     * Erzeugt ein Rolling-Histogramm der End-to-End-Latenzen über das aktuelle Fenster.
     * Der letzte Bucket sammelt alle Überlaufwerte oberhalb {@code (bucketCount - 1) * bucketWidthMs}.
     *
     * @param bucketWidthMs Breite jedes Buckets in Millisekunden ({@code > 0})
     * @param bucketCount   Anzahl Buckets ({@code >= 1})
     * @return Häufigkeiten je Bucket
     */
    public synchronized int[] histogramBuckets(double bucketWidthMs, int bucketCount) {
        if (!(bucketWidthMs > 0.0) || bucketCount < 1) {
            throw new IllegalArgumentException("Ungültige Histogramm-Parameter");
        }
        int[] buckets = new int[bucketCount];
        for (int i = 0; i < count; i++) {
            double ms = endToEndNanos[i] / 1_000_000.0;
            int idx = (int) Math.floor(ms / bucketWidthMs);
            if (idx < 0) {
                idx = 0;
            } else if (idx >= bucketCount) {
                idx = bucketCount - 1;
            }
            buckets[idx]++;
        }
        return buckets;
    }

    private static double percentile(long[] sorted, int n, double p) {
        int rank = (int) Math.ceil((p / 100.0) * n) - 1;
        int idx = Math.max(0, Math.min(n - 1, rank));
        return sorted[idx];
    }

    /**
     * Aktuelle Anzahl Messpunkte im Rolling-Fenster.
     *
     * @return Anzahl Samples
     */
    public synchronized int sampleCount() {
        return count;
    }

    /**
     * Konfigurierte Kapazität des Rolling-Fensters.
     *
     * @return Fenstergröße in Frames
     */
    public int windowCapacity() {
        return windowCapacity;
    }

    /** Löscht alle bisherigen Messwerte. */
    public synchronized void reset() {
        writeIndex = 0;
        count = 0;
        frameOpen = false;
        Arrays.fill(endToEndNanos, 0L);
        Arrays.fill(pollToTickNanos, 0L);
        Arrays.fill(tickToSimNanos, 0L);
        Arrays.fill(simToSwapNanos, 0L);
    }
}

package de.swfdtf.tools;

import de.swfdtf.core.VramTracker;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryType;
import java.lang.management.MemoryUsage;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Live-Monitor für Heap-Pools, Allokationsrate, GC-Pausen (JMX) und Textur-/Puffer-VRAM ({@link VramTracker}) als
 * Zeitreihe ({@code #1246}). Der Sampler läuft in einem Daemon-Thread und ruft nie OpenGL auf. Thread-sicher.
 */
public final class MemoryMonitor implements AutoCloseable {

    /**
     * Ein Messpunkt.
     *
     * @param nanos           Zeitpunkt ({@link System#nanoTime()})
     * @param heapUsedByPool  belegte Bytes je Heap-Pool
     * @param heapUsed        belegte Heap-Bytes gesamt
     * @param allocationMbPerSecond Allokationsrate aller Threads in MB/s (10^6 Bytes) seit dem vorigen Punkt
     * @param gcCount         neue Collections seit dem vorigen Punkt
     * @param gcPauseMillis   dabei akkumulierte GC-Zeit (ohne rein nebenläufige Collectoren)
     * @param textureBytes    Textur-VRAM
     * @param bufferBytes     Puffer-VRAM
     */
    public record Sample(long nanos, SortedMap<String, Long> heapUsedByPool, long heapUsed,
            double allocationMbPerSecond, long gcCount, long gcPauseMillis, long textureBytes, long bufferBytes) {
    }

    private final VramTracker tracker;
    private final int capacity;
    private final ArrayDeque<Sample> series = new ArrayDeque<>();
    private final List<Consumer<Sample>> listeners = new CopyOnWriteArrayList<>();
    private final com.sun.management.ThreadMXBean threads =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
    private ScheduledExecutorService executor;
    private long lastNanos = System.nanoTime();
    private long lastAllocated;
    private long lastGcCount;
    private long lastGcMillis;

    /**
     * Erzeugt einen Monitor.
     *
     * @param tracker  VRAM-Buchführung
     * @param capacity maximale Länge der Zeitreihe
     */
    public MemoryMonitor(VramTracker tracker, int capacity) {
        this.tracker = Objects.requireNonNull(tracker, "tracker");
        if (capacity <= 0) {
            throw new IllegalArgumentException("capacity muss positiv sein");
        }
        this.capacity = capacity;
        lastAllocated = threads.getTotalThreadAllocatedBytes();
        long[] gc = gcTotals();
        lastGcCount = gc[0];
        lastGcMillis = gc[1];
    }

    /**
     * Meldet jeden neuen Messpunkt (auf dem Sampler-Thread).
     *
     * @param listener Empfänger
     */
    public void addListener(Consumer<Sample> listener) {
        listeners.add(Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Startet das periodische Sampling.
     *
     * @param periodMillis Abstand in Millisekunden, mindestens 10
     */
    public synchronized void start(long periodMillis) {
        if (periodMillis < 10 || executor != null) {
            throw new IllegalStateException("Periode >= 10 ms und nur ein Start erlaubt");
        }
        executor = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "kagayaki-memory-monitor");
            thread.setDaemon(true);
            return thread;
        });
        executor.scheduleAtFixedRate(this::sample, 0, periodMillis, TimeUnit.MILLISECONDS);
    }

    /**
     * Nimmt sofort einen Messpunkt auf.
     *
     * @return Messpunkt
     */
    public Sample sample() {
        Sample sample = measure();
        listeners.forEach(listener -> listener.accept(sample));
        return sample;
    }

    private synchronized Sample measure() {
        long now = System.nanoTime();
        SortedMap<String, Long> pools = new TreeMap<>();
        long used = 0;
        for (MemoryPoolMXBean pool : ManagementFactory.getMemoryPoolMXBeans()) {
            MemoryUsage usage = pool.getType() == MemoryType.HEAP ? pool.getUsage() : null;
            if (usage != null) {
                pools.put(pool.getName(), usage.getUsed());
                used += usage.getUsed();
            }
        }
        long allocated = threads.getTotalThreadAllocatedBytes();
        double seconds = Math.max(1, now - lastNanos) / 1e9;
        double rate = Math.max(0, allocated - lastAllocated) / 1e6 / seconds;
        long[] gc = gcTotals();
        Sample sample = new Sample(now, java.util.Collections.unmodifiableSortedMap(pools), used, rate,
                gc[0] - lastGcCount, gc[1] - lastGcMillis,
                tracker.bytes(VramTracker.Kind.TEXTURE), tracker.bytes(VramTracker.Kind.BUFFER));
        lastNanos = now;
        lastAllocated = allocated;
        lastGcCount = gc[0];
        lastGcMillis = gc[1];
        if (series.size() == capacity) {
            series.removeFirst();
        }
        series.addLast(sample);
        return sample;
    }

    private static long[] gcTotals() {
        long[] totals = new long[2];
        for (GarbageCollectorMXBean bean : ManagementFactory.getGarbageCollectorMXBeans()) {
            if (!bean.getName().contains("Concurrent")) {
                totals[0] += Math.max(0, bean.getCollectionCount());
                totals[1] += Math.max(0, bean.getCollectionTime());
            }
        }
        return totals;
    }

    /**
     * Liefert die Zeitreihe.
     *
     * @return Kopie, ältester Punkt zuerst
     */
    public synchronized List<Sample> series() {
        return new ArrayList<>(series);
    }

    @Override
    public synchronized void close() {
        if (executor != null) {
            executor.shutdownNow();
            executor = null;
        }
    }
}

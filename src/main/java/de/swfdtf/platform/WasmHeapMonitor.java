package de.swfdtf.platform;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Beobachtet das lineare Speicherwachstum des WASM-Builds und räumt Caches, bevor das Browserlimit erreicht wird
 * ({@code #5468}).
 *
 * <p>Der Adapter meldet nach jedem Wachstum {@link #onHeapSize(long)} (Bytes). Überschreitet die Größe
 * {@code highWater × Limit}, werden die registrierten {@link EvictableCache} in Registrierreihenfolge (billigste
 * zuerst) geleert, bis {@code lowWater × Limit} erreicht ist oder keine Cache-Daten mehr existieren. Jede
 * Räumung wird als Meldung abgesetzt. Nicht thread-sicher.</p>
 */
public final class WasmHeapMonitor {

    /** Räumbarer Cache. */
    public interface EvictableCache {

        /**
         * Name für die Meldung.
         *
         * @return Name
         */
        String name();

        /**
         * Aktuell belegte Bytes.
         *
         * @return Bytes
         */
        long sizeBytes();

        /**
         * Gibt höchstens {@code bytes} frei.
         *
         * @param bytes gewünschte Freigabe
         * @return tatsächlich freigegebene Bytes
         */
        long evict(long bytes);
    }

    /**
     * Ergebnis einer Auswertung.
     *
     * @param heapBytes   gemeldete Größe
     * @param freedBytes  geräumte Bytes
     * @param evicted     {@code true}, wenn geräumt wurde
     * @param stillAbove  {@code true}, wenn trotz Räumung über dem Hochwasserstand
     */
    public record Report(long heapBytes, long freedBytes, boolean evicted, boolean stillAbove) {
    }

    private final long limitBytes;
    private final double highWater;
    private final double lowWater;
    private final Consumer<String> messages;
    private final List<EvictableCache> caches = new ArrayList<>();

    /**
     * Erzeugt den Monitor.
     *
     * @param limitBytes Browserlimit des Heaps
     * @param highWater  Anteil, ab dem geräumt wird (0 bis 1)
     * @param lowWater   Anteil, auf den geräumt wird (kleiner highWater)
     * @param messages   Meldesenke
     */
    public WasmHeapMonitor(long limitBytes, double highWater, double lowWater, Consumer<String> messages) {
        if (limitBytes <= 0 || !(lowWater > 0) || !(lowWater < highWater) || highWater > 1) {
            throw new IllegalArgumentException("Ungueltige Schwellen");
        }
        this.limitBytes = limitBytes;
        this.highWater = highWater;
        this.lowWater = lowWater;
        this.messages = Objects.requireNonNull(messages, "messages");
    }

    /**
     * Registriert einen Cache.
     *
     * @param cache Cache
     */
    public void register(EvictableCache cache) {
        caches.add(Objects.requireNonNull(cache, "cache"));
    }

    /**
     * Wertet eine Heap-Größe aus.
     *
     * @param heapBytes aktuelle Heap-Größe
     * @return Ergebnis
     */
    public Report onHeapSize(long heapBytes) {
        long high = (long) (limitBytes * highWater);
        if (heapBytes <= high) {
            return new Report(heapBytes, 0, false, false);
        }
        long target = (long) (limitBytes * lowWater);
        long freed = 0;
        for (EvictableCache cache : caches) {
            long need = heapBytes - freed - target;
            if (need <= 0) {
                break;
            }
            long got = cache.evict(Math.min(need, cache.sizeBytes()));
            if (got > 0) {
                freed += got;
                messages.accept("WASM-Heap bei " + heapBytes / (1 << 20) + " MiB: Cache '" + cache.name()
                        + "' um " + got / (1 << 20) + " MiB geraeumt");
            }
        }
        boolean stillAbove = heapBytes - freed > high;
        if (stillAbove) {
            messages.accept("WASM-Heap bei " + (heapBytes - freed) / (1 << 20)
                    + " MiB weiterhin ueber Schwellwert (" + high / (1 << 20) + " MiB)");
        }
        return new Report(heapBytes, freed, freed > 0, stillAbove);
    }
}

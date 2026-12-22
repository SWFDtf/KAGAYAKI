package de.swfdtf.lsp;

import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;

/**
 * Überwacht Heap, Query-Cache und Anfragezeiten des Sprachservers ({@code #5264}).
 *
 * <p>Überschreitet der belegte Heap das Budget, verwirft {@link #enforceBudget()} kalte abgeleitete Ergebnisse der
 * {@link AnalysisDatabase}. Eingaben (Dateitexte) werden nie verworfen. Die Anfragezeit ist die längste bisher
 * gemessene Dauer; sie dient der Diagnose, nicht der Steuerung.</p>
 */
public final class ServerHealthMonitor {

    /**
     * Momentaufnahme des Zustands.
     *
     * @param heapUsedBytes      belegter Heap in Byte
     * @param heapBudgetBytes    konfiguriertes Heap-Budget in Byte
     * @param cacheEntries       Anzahl der abgeleiteten Ergebnisse im Cache
     * @param slowestRequestNanos längste gemessene Anfragezeit in Nanosekunden
     */
    public record Sample(long heapUsedBytes, long heapBudgetBytes, int cacheEntries, long slowestRequestNanos) {
    }

    private final AnalysisDatabase db;
    private final long heapBudgetBytes;
    private final MemoryMXBean memory = ManagementFactory.getMemoryMXBean();
    private long slowestRequestNanos;

    /**
     * Erzeugt den Monitor.
     *
     * @param db              Analysedatenbank, deren kalte Ergebnisse verdrängt werden
     * @param heapBudgetBytes Heap-Budget in Byte, mindestens 1
     */
    public ServerHealthMonitor(AnalysisDatabase db, long heapBudgetBytes) {
        if (heapBudgetBytes < 1) {
            throw new IllegalArgumentException("heapBudgetBytes muss positiv sein");
        }
        this.db = db;
        this.heapBudgetBytes = heapBudgetBytes;
    }

    /**
     * Merkt eine Anfragezeit.
     *
     * @param nanos Dauer in Nanosekunden
     */
    public synchronized void recordRequest(long nanos) {
        slowestRequestNanos = Math.max(slowestRequestNanos, nanos);
    }

    /**
     * Liefert eine Momentaufnahme.
     *
     * @return Zustand jetzt
     */
    public synchronized Sample sample() {
        return new Sample(memory.getHeapMemoryUsage().getUsed(), heapBudgetBytes, db.memoCount(),
                slowestRequestNanos);
    }

    /**
     * Prüft das Heap-Budget und verdrängt bei Überschreitung kalte Cache-Einträge.
     *
     * @return Anzahl der verdrängten Einträge; 0, wenn das Budget eingehalten wird
     */
    public int enforceBudget() {
        if (memory.getHeapMemoryUsage().getUsed() <= heapBudgetBytes) {
            return 0;
        }
        return db.evictColdMemos();
    }
}

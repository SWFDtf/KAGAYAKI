package de.swfdtf.lsp;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft das Speicherbudget und die Verdrängung kalter Cache-Einträge ({@code #5264}). */
class ServerHealthMonitorTest {

    private static final String FILE = "file:///health/a.vjava";
    private static final String OTHER = "file:///health/b.vjava";
    private static final String SOURCE = "label start:\n    return\n";

    @Test
    void enforceBudgetEvictsColdDerivedResultsButKeepsInputs() {
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(FILE, SOURCE);
        db.diagnostics(FILE);
        int cached = db.memoCount();
        assertTrue(cached > 0, "vor der Verdrängung müssen Ergebnisse im Cache liegen");

        db.setFileText(OTHER, SOURCE);
        ServerHealthMonitor monitor = new ServerHealthMonitor(db, 1);
        int evicted = monitor.enforceBudget();

        assertEquals(cached, evicted, "alle Ergebnisse der vorigen Revision sind kalt");
        assertEquals(0, db.memoCount());
        assertEquals(SOURCE, db.fileText(FILE), "Eingaben bleiben erhalten");
        assertNotNull(db.diagnostics(FILE), "verdrängte Ergebnisse werden neu berechnet");
    }

    @Test
    void enforceBudgetDoesNothingWhileBudgetHolds() {
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(FILE, SOURCE);
        db.diagnostics(FILE);
        ServerHealthMonitor monitor = new ServerHealthMonitor(db, Long.MAX_VALUE);

        assertEquals(0, monitor.enforceBudget());
        assertTrue(db.memoCount() > 0);
    }

    @Test
    void sampleReportsBudgetCacheAndSlowestRequest() {
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(FILE, SOURCE);
        db.diagnostics(FILE);
        ServerHealthMonitor monitor = new ServerHealthMonitor(db, 1_000_000L);
        monitor.recordRequest(5_000L);
        monitor.recordRequest(2_000L);

        ServerHealthMonitor.Sample sample = monitor.sample();

        assertEquals(1_000_000L, sample.heapBudgetBytes());
        assertEquals(db.memoCount(), sample.cacheEntries());
        assertEquals(5_000L, sample.slowestRequestNanos());
        assertTrue(sample.heapUsedBytes() > 0);
    }

    @Test
    void nonPositiveBudgetIsRejected() {
        AnalysisDatabase db = new AnalysisDatabase();
        assertThrows(IllegalArgumentException.class, () -> new ServerHealthMonitor(db, 0));
    }
}

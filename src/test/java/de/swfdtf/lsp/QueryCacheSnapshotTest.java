package de.swfdtf.lsp;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5330}: Diagnosen werden zwischen Sitzungen gespeichert. Die erste Diagnose nach einem
 * Neustart stammt aus dem Cache (ohne Neuberechnung) und erscheint in unter 500 ms (best-of-N). Eine Änderung in
 * irgendeiner Datei ungültigt den Cache.
 */
class QueryCacheSnapshotTest {

    private static final int DOCS = 200;
    private static final int RUNS = 5;
    private static final long BUDGET_NANOS = 500_000_000L;

    @Test
    void restartServesFirstDiagnosticFromCacheWithinBudget(@TempDir Path dir) throws IOException {
        Path file = dir.resolve(QueryCacheSnapshot.FILE_NAME);
        Map<String, String> docs = docs(DOCS);
        AnalysisDatabase db = load(docs);
        DiagnosticsProvider session1 = new DiagnosticsProvider(db, new ProjectIndex(db), asset -> true);
        session1.cache(QueryCacheSnapshot.open(file));
        Map<String, List<AnalysisDatabase.Diagnostic>> expected = new LinkedHashMap<>();
        for (String uri : docs.keySet()) {
            expected.put(uri, session1.compute(uri));
        }
        assertTrue(session1.saveCache(), "Cache muss sich speichern lassen");
        assertTrue(Files.isRegularFile(file));

        long best = Long.MAX_VALUE;
        String first = docs.keySet().iterator().next();
        for (int run = 0; run < RUNS; run++) {
            AnalysisDatabase restarted = load(docs);
            DiagnosticsProvider session2 = new DiagnosticsProvider(restarted, new ProjectIndex(restarted),
                    asset -> true);
            int mark = restarted.trace().size();
            long start = System.nanoTime();
            session2.cache(QueryCacheSnapshot.open(file));
            List<AnalysisDatabase.Diagnostic> result = session2.compute(first);
            best = Math.min(best, System.nanoTime() - start);
            assertEquals(expected.get(first), result, "Cache-Ergebnis muss dem frischen Ergebnis entsprechen");
            assertTrue(restarted.traceSince(mark).stream()
                            .noneMatch(e -> e.key().kind() == AnalysisDatabase.QueryKind.DIAGNOSTICS),
                    "Erste Diagnose nach Neustart darf nicht neu berechnet werden");
        }
        System.out.println("[QueryCacheSnapshotTest] Erste Diagnose nach Neustart, " + DOCS + " Dateien, best-of-"
                + RUNS + ": " + best / 1_000 + " µs");
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        Assumptions.assumeTrue(cores >= 8 && load >= 0 && load < cores * 0.75,
                "Zeitgrenze nur bei >= 8 Kernen und Load < 3/4 der Kerne prüfbar");
        assertTrue(best < BUDGET_NANOS, "Erste Diagnose nach Neustart dauert " + best / 1_000_000 + " ms");
    }

    @Test
    void changeInAnotherFileInvalidatesCachedDiagnostics(@TempDir Path dir) throws IOException {
        Path file = dir.resolve(QueryCacheSnapshot.FILE_NAME);
        Map<String, String> docs = docs(5);
        AnalysisDatabase db = load(docs);
        DiagnosticsProvider session1 = new DiagnosticsProvider(db, new ProjectIndex(db), asset -> true);
        session1.cache(QueryCacheSnapshot.open(file));
        for (String uri : docs.keySet()) {
            session1.compute(uri);
        }
        assertTrue(session1.saveCache());

        AnalysisDatabase restarted = load(docs);
        DiagnosticsProvider session2 = new DiagnosticsProvider(restarted, new ProjectIndex(restarted), asset -> true);
        session2.cache(QueryCacheSnapshot.open(file));
        List<String> uris = List.copyOf(docs.keySet());
        restarted.setFileText(uris.get(0), "label geaendert:\n    say \"neu\"\n");
        int mark = restarted.trace().size();
        String untouched = uris.get(1);
        session2.compute(untouched);
        assertTrue(restarted.traceSince(mark).stream()
                        .anyMatch(e -> e.key().kind() == AnalysisDatabase.QueryKind.DIAGNOSTICS),
                "Änderung in einer anderen Datei muss die gespeicherte Diagnose ungültig machen");
    }

    @Test
    void unchangedWorkspaceServesCachedDiagnosticsWithoutRecomputation(@TempDir Path dir) throws IOException {
        Path file = dir.resolve(QueryCacheSnapshot.FILE_NAME);
        Map<String, String> docs = docs(3);
        AnalysisDatabase db = load(docs);
        DiagnosticsProvider session1 = new DiagnosticsProvider(db, new ProjectIndex(db), asset -> true);
        session1.cache(QueryCacheSnapshot.open(file));
        String uri = docs.keySet().iterator().next();
        List<AnalysisDatabase.Diagnostic> expected = session1.compute(uri);
        assertTrue(session1.saveCache());

        AnalysisDatabase restarted = load(docs);
        DiagnosticsProvider session2 = new DiagnosticsProvider(restarted, new ProjectIndex(restarted), asset -> true);
        session2.cache(QueryCacheSnapshot.open(file));
        int mark = restarted.trace().size();
        assertEquals(expected, session2.compute(uri));
        assertFalse(restarted.traceSince(mark).stream()
                .anyMatch(e -> e.key().kind() == AnalysisDatabase.QueryKind.DIAGNOSTICS));
    }

    @Test
    void corruptCacheFileStartsEmpty(@TempDir Path dir) throws IOException {
        Path file = dir.resolve(QueryCacheSnapshot.FILE_NAME);
        Files.write(file, "kaputt".getBytes(StandardCharsets.UTF_8));
        QueryCacheSnapshot snapshot = QueryCacheSnapshot.open(file);
        byte[] anyPrint = new byte[32];
        assertTrue(snapshot.lookup("file:///x.vjava", anyPrint).isEmpty());
    }

    private static Map<String, String> docs(int count) {
        Map<String, String> out = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            out.put("file:///proj/doc" + i + ".vjava",
                    "label l" + i + ":\n    say \"hallo " + i + "\"\n    jump fehlt" + i + "\n");
        }
        return out;
    }

    private static AnalysisDatabase load(Map<String, String> docs) {
        AnalysisDatabase db = new AnalysisDatabase();
        docs.forEach(db::setFileText);
        return db;
    }
}

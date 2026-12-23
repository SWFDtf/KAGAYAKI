package de.swfdtf.lsp;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5383}: Der Statusbericht enthält alle geforderten Felder und besteht nur aus Klartext
 * ohne Steuerzeichen, damit er unverändert in Fehlerberichte kopiert werden kann.
 */
class ServerStatusReportTest {

    @Test
    void reportContainsAllRequiredFieldsAsPlainText() {
        ServerStatusReport.Snapshot snapshot = new ServerStatusReport.Snapshot("1.0.0", "RUNNING", 1, 2,
                List.of("/proj/demo"), 3, true, 7, 64L << 20, 512L << 20, List.of("Unbekannte Methode: foo"));

        String text = ServerStatusReport.format(snapshot);

        assertTrue(text.contains("Version: 1.0.0\n"));
        assertTrue(text.contains("Zustand: RUNNING\n"));
        assertTrue(text.contains("Projektmodelle: 1\n"));
        assertTrue(text.contains("Projektwurzeln: /proj/demo\n"));
        assertTrue(text.contains("Indexstatus: 3 Dateien, Persistenz aktiv\n"));
        assertTrue(text.contains("Cache-Einträge: 7\n"));
        assertTrue(text.contains("Heap belegt: 64 MiB von 512 MiB\n"));
        assertTrue(text.contains("Letzte Fehler: 1\n  - Unbekannte Methode: foo\n"));
        for (char c : text.toCharArray()) {
            assertTrue(c == '\n' || !Character.isISOControl(c), "Steuerzeichen im Bericht");
        }
    }

    @Test
    void emptyStateReportsNoProjectsAndNoErrors() {
        String text = ServerStatusReport.format(new ServerStatusReport.Snapshot("1.0.0", "UNINITIALIZED", 0, 0,
                List.of(), 0, false, 0, 0L, 0L, List.of()));

        assertTrue(text.contains("Projektwurzeln: keine\n"));
        assertTrue(text.contains("Indexstatus: 0 Dateien, Persistenz aus\n"));
        assertTrue(text.contains("Letzte Fehler: keine\n"));
        assertFalse(text.contains("  - "));
    }

    @Test
    void errorLogKeepsOnlyTheNewestEntriesAndCleansThem() {
        ServerStatusReport.ErrorLog log = new ServerStatusReport.ErrorLog();
        for (int i = 1; i <= ServerStatusReport.ERROR_LIMIT + 2; i++) {
            log.record("Fehler " + i);
        }
        log.record("zeile eins\nzeile   zwei");
        log.record(null);
        log.record("x".repeat(ServerStatusReport.MESSAGE_LIMIT + 50));

        List<String> recent = log.recent();

        assertEquals(ServerStatusReport.ERROR_LIMIT, recent.size());
        assertEquals("Fehler 6", recent.get(0));
        assertEquals("zeile eins zeile zwei", recent.get(recent.size() - 3));
        assertEquals("unbekannter Fehler", recent.get(recent.size() - 2));
        assertTrue(recent.get(recent.size() - 1).endsWith("..."));
        assertEquals(ServerStatusReport.MESSAGE_LIMIT + 3, recent.get(recent.size() - 1).length());
    }
}

package de.swfdtf.lsp;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@code #5382}: Diagnosetexte sind vollständige Sätze mit Schweregrad und Position, enthalten nur Buchstaben,
 * Ziffern und einfache Interpunktion, und die Dateizusammenfassung zählt nach Schweregrad.
 * Ein echter Screenreader-Lauf ist hier nicht möglich; das Kriterium ist daher nur teilweise belegt.
 */
class AccessibleDiagnosticsTest {

    @Test
    void describeProducesCompleteSentenceWithoutSymbols() {
        AnalysisDatabase.Diagnostic d = new AnalysisDatabase.Diagnostic(AnalysisDatabase.Severity.WARNING,
                "W1", "Wert ⚠ zu groß: 5_000 → kürzen", 2, 4);

        String sentence = AccessibleDiagnostics.describe(d);

        assertEquals("Warnung in Zeile 2, Spalte 4: Wert zu groß: 5 000 kürzen.", sentence);
        for (char c : sentence.toCharArray()) {
            assertTrue(Character.isLetterOrDigit(c) || Character.isWhitespace(c) || ".,:;!?()-'\"".indexOf(c) >= 0,
                    "Symbol im Text: " + c);
        }
    }

    @Test
    void fileSummaryCountsSeveritiesAndHandlesEmptyFile() {
        assertEquals("Datei a.vjava: keine Probleme.", AccessibleDiagnostics.fileSummary("a.vjava", List.of()));

        List<AnalysisDatabase.Diagnostic> items = List.of(
                new AnalysisDatabase.Diagnostic(AnalysisDatabase.Severity.ERROR, "E", "x", 1, 1),
                new AnalysisDatabase.Diagnostic(AnalysisDatabase.Severity.ERROR, "E", "y", 2, 1),
                new AnalysisDatabase.Diagnostic(AnalysisDatabase.Severity.WARNING, "W", "z", 3, 1));

        assertEquals("Datei a.vjava: 3 Probleme, davon 2 Fehler, 1 Warnung und 0 Hinweise.",
                AccessibleDiagnostics.fileSummary("a.vjava", items));
    }
}

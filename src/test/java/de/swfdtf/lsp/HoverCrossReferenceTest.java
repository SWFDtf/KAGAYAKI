package de.swfdtf.lsp;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5301}: Querverweise {@code [[label]]} im Hover sind navigierbare Links auf die
 * Deklarationszeile; unbekannte Ziele bleiben Text.
 */
class HoverCrossReferenceTest {

    @Test
    void crossReferencesInHoverBecomeLinksToDeclaringLine() {
        AnalysisDatabase db = new AnalysisDatabase();
        ProjectIndex index = new ProjectIndex(db);
        HoverProvider hover = new HoverProvider(index, new NavigationService(index));
        db.setFileText("file:///proj/lib.vjava", "label kapitel2:\n"
                + "    jump ende\n"
                + "/// Startet den Ablauf. Weiter bei [[kapitel2]].\n"
                + "/// @param n Anzahl der Schritte, siehe [[kapitel2]].\n"
                + "/// @returns Ergebnis, Fallback [[unbekannt]].\n"
                + "def starte(n: Int) -> Int = n\n");
        db.setFileText("file:///proj/main.vjava", "def main() -> Int = starte(1)\n");

        JsonObject h = hover.hover("file:///proj/main.vjava", 0, 21);
        assertNotNull(h, "Hover auf starte() muss ein Ergebnis liefern");
        String md = h.getAsJsonObject("contents").get("value").getAsString();
        assertTrue(md.contains("Weiter bei [kapitel2](file:///proj/lib.vjava#L1)."), md);
        assertTrue(md.contains("- `n` — Anzahl der Schritte, siehe [kapitel2](file:///proj/lib.vjava#L1)."), md);
        assertTrue(md.contains("Fallback unbekannt."), md);
        assertFalse(md.contains("[unbekannt]"), md);
    }
}

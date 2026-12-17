package de.swfdtf.lsp;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5232}: Hover über eine Funktion zeigt Signatur und {@code ///}-Dokumentation als Markdown.
 */
class HoverProviderTest {

    @Test
    void hoverOverFunctionShowsSignatureAndDocAsMarkdown() {
        AnalysisDatabase db = new AnalysisDatabase();
        ProjectIndex index = new ProjectIndex(db);
        NavigationService nav = new NavigationService(index);
        HoverProvider hover = new HoverProvider(index, nav);
        String lib = "/// Addiert zwei Zahlen.\n"
                + "/// Gibt die Summe zurück.\n"
                + "def addiere(a: Int, b: Int) -> Int = a + b\n";
        String caller = "def main() -> Int = addiere(1, 2)\n";
        db.setFileText("file:///proj/lib.vjava", lib);
        db.setFileText("file:///proj/main.vjava", caller);

        JsonObject h = hover.hover("file:///proj/main.vjava", 0, 22);
        assertNotNull(h, "Hover auf den Funktionsnamen muss ein Ergebnis liefern");
        JsonObject contents = h.getAsJsonObject("contents");
        assertEquals("markdown", contents.get("kind").getAsString());
        String md = contents.get("value").getAsString();
        assertTrue(md.startsWith("```vjava\ndef addiere(a: Int, b: Int) -> Int = a + b\n```\n"), md);
        assertTrue(md.contains("\nAddiert zwei Zahlen.\nGibt die Summe zurück.\n"), md);
        assertTrue(md.contains("*Definiert in* `lib.vjava:3`"), md);
    }

    @Test
    void hoverOverImageShowsAssetPath() {
        AnalysisDatabase db = new AnalysisDatabase();
        ProjectIndex index = new ProjectIndex(db);
        NavigationService nav = new NavigationService(index);
        HoverProvider hover = new HoverProvider(index, nav);
        db.setFileText("file:///proj/main.vjava",
                "image sofie happy = \"assets/images/sofie_happy.png\"\nlabel start:\n    show sofie happy\n");
        JsonObject h = hover.hover("file:///proj/main.vjava", 2, 9);
        assertNotNull(h);
        String md = h.getAsJsonObject("contents").get("value").getAsString();
        assertTrue(md.contains("**Asset:** `assets/images/sofie_happy.png`"), md);
    }
}

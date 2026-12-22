package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5272}: Die Auswahl eines fremden Symbols fügt genau eine Importzeile an sortierter
 * Stelle ein.
 */
class AutoImportCompletionTest {

    private static final String LIB_URI = "file:///ws/lib.vjava";
    private static final String MAIN_URI = "file:///ws/main.vjava";
    private static final String LIB = "module lib\nexport def heilen(x):\n    return x\n"
            + "def intern():\n    return 1\n";
    private static final String MAIN = "module a\nfrom aaa import x\nfrom zzz import y\nlabel start:\n"
            + "    $ hp = heil\n";

    private static AnalysisDatabase database(String mainText) {
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(LIB_URI, LIB);
        db.setFileText(MAIN_URI, mainText);
        return db;
    }

    private static JsonObject item(JsonArray items, String label) {
        for (var e : items) {
            if (e.getAsJsonObject().get("label").getAsString().equals(label)) {
                return e.getAsJsonObject();
            }
        }
        throw new AssertionError("Vorschlag fehlt: " + label + " in " + items);
    }

    /** Wendet die Zusatzedits eines Vorschlags auf den Text an. */
    private static String apply(String text, JsonObject item) {
        String result = text;
        for (var e : item.getAsJsonArray("additionalTextEdits")) {
            JsonObject edit = e.getAsJsonObject();
            JsonObject start = edit.getAsJsonObject("range").getAsJsonObject("start");
            int off = LspPositions.offset(result, start.get("line").getAsInt(), start.get("character").getAsInt());
            result = result.substring(0, off) + edit.get("newText").getAsString() + result.substring(off);
        }
        return result;
    }

    @Test
    void selectingForeignSymbolInsertsExactlyOneSortedImportLine() {
        AutoImportCompletion completion = new AutoImportCompletion(database(MAIN));
        JsonArray items = completion.items(MAIN_URI, 4, 15);
        JsonObject heilen = item(items, "heilen");
        assertEquals("from lib import heilen", heilen.get("detail").getAsString());
        assertEquals(1, heilen.getAsJsonArray("additionalTextEdits").size(), "genau ein Edit");

        String applied = apply(MAIN, heilen);
        String expected = "module a\nfrom aaa import x\nfrom lib import heilen\nfrom zzz import y\nlabel start:\n"
                + "    $ hp = heil\n";
        assertEquals(expected, applied);
        assertEquals(MAIN.split("\n", -1).length + 1, applied.split("\n", -1).length, "genau eine Zeile neu");
    }

    @Test
    void unexportedSymbolsAndLabelsAreNotOffered() {
        String withPrefixIn = MAIN.replace("heil\n", "in\n");
        assertEquals(0, new AutoImportCompletion(database(withPrefixIn)).items(MAIN_URI, 4, 13).size(),
                "intern ist nicht exportiert");
    }

    @Test
    void alreadyImportedSymbolIsSkipped() {
        String imported = MAIN.replace("from zzz import y", "from lib import heilen\nfrom zzz import y");
        AutoImportCompletion completion = new AutoImportCompletion(database(imported));
        assertEquals(0, completion.items(MAIN_URI, 5, 15).size());
    }

    @Test
    void importGoesIntoEmptyHeaderAtTop() {
        String bare = "label start:\n    $ hp = heil\n";
        AnalysisDatabase db = database(bare);
        JsonObject heilen = item(new AutoImportCompletion(db).items(MAIN_URI, 1, 15), "heilen");
        assertTrue(apply(bare, heilen).startsWith("from lib import heilen\nlabel start:"));
    }
}

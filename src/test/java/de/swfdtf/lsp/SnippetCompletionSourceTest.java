package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5271}: Das Snippet {@code menu} fügt ein vollständiges Gerüst mit zwei Optionen und
 * Tab-Stopps ein.
 */
class SnippetCompletionSourceTest {

    private static final String URI = "file:///ws/menu.vjava";

    @Test
    void menuSnippetInsertsSkeletonWithTwoOptionsAndTabStops() {
        String text = "module m\nlabel start:\n    me";
        JsonArray items = SnippetCompletionSource.items(text, 2, 6, true);
        JsonObject menu = find(items, "menu");
        assertEquals(SnippetCompletionSource.SNIPPET_FORMAT, menu.get("insertTextFormat").getAsInt());
        String body = menu.get("insertText").getAsString();
        assertTrue(body.contains("${1:"), "Tab-Stopp im Menütitel: " + body);

        // Client-Expansion: Platzhalter durch Defaults ersetzen, Zeilen auf die Einrückung des Snippets setzen.
        String expanded = body.replaceAll("\\$\\{\\d+:([^}]*)}", "$1").replace("$0", "").replace("\n", "\n    ");
        String doc = "module m\nlabel start:\n    " + expanded + "\n";
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(URI, doc);
        assertTrue(db.parse(URI).diagnostics().isEmpty(), "Snippet muss fehlerfrei parsen: " + db.parse(URI));
        Matcher options = Pattern.compile("(?m)^\\s+\"[^\"]*\" -> \\w+$").matcher(expanded);
        int count = 0;
        while (options.find()) {
            count++;
        }
        assertEquals(2, count, "genau zwei Optionen: " + expanded);
    }

    @Test
    void snippetsRequireClientSupport() {
        String text = "module m\nlabel start:\n    me";
        assertEquals(0, SnippetCompletionSource.items(text, 2, 6, false).size());
    }

    @Test
    void noSnippetsAfterShowOrJump() {
        assertEquals(0, SnippetCompletionSource.items("label start:\n    show ", 1, 9, true).size());
        assertEquals(0, SnippetCompletionSource.items("label start:\n    jump ", 1, 9, true).size());
    }

    private static JsonObject find(JsonArray items, String label) {
        for (var e : items) {
            JsonObject item = e.getAsJsonObject();
            if (item.get("label").getAsString().equals(label)) {
                return item;
            }
        }
        throw new AssertionError("Snippet fehlt: " + label);
    }
}

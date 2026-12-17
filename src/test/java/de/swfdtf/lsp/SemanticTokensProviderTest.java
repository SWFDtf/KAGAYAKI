package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5233}: Die Delta-Antwort nach einem Einzelzeichen-Edit enthält weniger als 1 % der
 * Gesamt-Token. Eingabe ist das echte Demo-Kapitel aus {@code demo/project}, mehrfach zu einer großen Datei verkettet.
 */
class SemanticTokensProviderTest {

    private static final String URI = "file:///proj/big.vjava";

    @Test
    void deltaAfterSingleCharEditIsBelowOnePercentOfTokens() throws IOException {
        String chapter = Files.readString(Path.of("demo/project/kapitel/01_vorgeschichte_und_spiegel.vjava"),
                StandardCharsets.UTF_8);
        String text = chapter.repeat(60);
        AnalysisDatabase db = new AnalysisDatabase();
        ProjectIndex index = new ProjectIndex(db);
        SemanticTokensProvider semantic = new SemanticTokensProvider(index);
        db.setFileText(URI, text);

        JsonObject full = semantic.full(URI);
        int[] before = ints(full.getAsJsonArray("data"));
        int totalTokens = before.length / 5;
        assertTrue(totalTokens > 9000, "Testdatei muss viele Token haben: " + totalTokens);

        int pos = text.length() / 2;
        while (!Character.isLetter(text.charAt(pos))) {
            pos++;
        }
        String edited = text.substring(0, pos) + "x" + text.substring(pos);
        db.setFileText(URI, edited);

        JsonObject delta = semantic.delta(URI, full.get("resultId").getAsString());
        JsonArray edits = delta.getAsJsonArray("edits");
        int changedTokens = 0;
        int[] result = before;
        for (var e : edits) {
            JsonObject edit = e.getAsJsonObject();
            int start = edit.get("start").getAsInt();
            int deleteCount = edit.get("deleteCount").getAsInt();
            int[] data = ints(edit.getAsJsonArray("data"));
            changedTokens += deleteCount / 5 + data.length / 5;
            int[] merged = new int[result.length - deleteCount + data.length];
            System.arraycopy(result, 0, merged, 0, start);
            System.arraycopy(data, 0, merged, start, data.length);
            System.arraycopy(result, start + deleteCount, merged, start + data.length,
                    result.length - start - deleteCount);
            result = merged;
        }
        int[] expected = ints(semantic.full(URI).getAsJsonArray("data"));
        assertTrue(Arrays.equals(expected, result), "Delta muss die vollständige Antwort rekonstruieren");
        System.out.println("[#5233] Delta-Token " + changedTokens + " von " + expected.length / 5 + " Gesamt-Token");
        assertTrue(changedTokens * 100 < expected.length / 5,
                "Delta enthält " + changedTokens + " Token, muss unter 1 % von " + expected.length / 5 + " liegen");
    }

    private static int[] ints(JsonArray arr) {
        int[] out = new int[arr.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = arr.get(i).getAsInt();
        }
        return out;
    }
}

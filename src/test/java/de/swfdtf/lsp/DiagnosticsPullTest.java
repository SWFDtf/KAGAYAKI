package de.swfdtf.lsp;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5229}: Eine unveränderte Datei liefert bei der Pull-Anfrage {@code unchanged}, ohne dass
 * Diagnosen neu berechnet werden (kein DIAGNOSTICS-Ereignis im Abfrage-Trace).
 */
class DiagnosticsPullTest {

    private static final String URI = "file:///proj/main.vjava";

    @TempDir
    Path root;

    @Test
    void unchangedFileReturnsUnchangedWithoutRecomputation() throws IOException {
        Files.createDirectories(root.resolve("assets"));
        AnalysisDatabase db = new AnalysisDatabase();
        ProjectIndex index = new ProjectIndex(db);
        DiagnosticsProvider provider = new DiagnosticsProvider(db, index,
                asset -> Files.exists(root.resolve(asset)));
        db.setFileText(URI, "image bg_fehlt = \"assets/images/fehlt.png\"\nlabel start:\n    say \"hallo\"\n");

        JsonObject first = provider.pull(URI, null);
        assertEquals("full", first.get("kind").getAsString());
        String resultId = first.get("resultId").getAsString();
        assertTrue(first.getAsJsonArray("items").toString().contains("ASSET_MISSING"),
                "fehlendes Asset muss als Diagnose erscheinen");

        int mark = db.trace().size();
        JsonObject second = provider.pull(URI, resultId);
        assertEquals("unchanged", second.get("kind").getAsString());
        assertEquals(resultId, second.get("resultId").getAsString());
        assertFalse(second.has("items"), "unchanged darf keine Diagnosen enthalten");
        List<AnalysisDatabase.QueryEvent> events = db.traceSince(mark);
        assertTrue(events.stream().noneMatch(e -> e.key().kind() == AnalysisDatabase.QueryKind.DIAGNOSTICS),
                "unveränderte Datei darf keine Diagnosen neu berechnen: " + events);
    }

    @Test
    void changedTextProducesFullReport() throws IOException {
        AnalysisDatabase db = new AnalysisDatabase();
        DiagnosticsProvider provider = new DiagnosticsProvider(db, new ProjectIndex(db), asset -> true);
        db.setFileText(URI, "label start:\n    say \"a\"\n");
        String id = provider.pull(URI, null).get("resultId").getAsString();
        db.setFileText(URI, "label start:\n    say \"b\"\n");
        JsonObject report = provider.pull(URI, id);
        assertEquals("full", report.get("kind").getAsString());
        assertFalse(report.get("resultId").getAsString().equals(id));
    }
}

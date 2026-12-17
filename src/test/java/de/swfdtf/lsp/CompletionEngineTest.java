package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5230}: Nach {@code show } erscheinen nur Charakter- und Bild-Assets; die Antwortzeit wird
 * über 1000 Dateien gemessen (best-of-N) und nur bei freier Maschine hart geprüft.
 */
class CompletionEngineTest {

    @Test
    void afterShowOnlyCharacterAndImageAssetsAppear() {
        AnalysisDatabase db = new AnalysisDatabase();
        ProjectIndex index = new ProjectIndex(db);
        CompletionEngine engine = new CompletionEngine(db, index);
        String uri = "file:///proj/main.vjava";
        db.setFileText(uri, ProjectFixtures.scriptFile(0) + "    show ");
        int line = 7;
        int ch = 9;
        JsonArray items = engine.complete(uri, line, ch);
        assertTrue(items.size() > 0);
        boolean sofie = false;
        for (JsonObject item : items.asList().stream().map(e -> e.getAsJsonObject()).toList()) {
            String detail = item.get("detail").getAsString();
            assertTrue(detail.equals("character") || detail.equals("image"),
                    "nach show darf nur Charakter oder Bild erscheinen, war: " + item);
            sofie |= item.get("label").getAsString().equals("sofie");
        }
        assertTrue(sofie, "der Charakter sofie muss vorgeschlagen werden");
        assertFalse(items.toString().contains("kap0"), "Labels dürfen nach show nicht erscheinen");
    }

    @Test
    void responseTimeOverThousandFiles() {
        AnalysisDatabase db = new AnalysisDatabase();
        ProjectIndex index = new ProjectIndex(db);
        CompletionEngine engine = new CompletionEngine(db, index);
        for (int i = 0; i < 1000; i++) {
            db.setFileText("file:///proj/f" + i + ".vjava", ProjectFixtures.scriptFile(i));
        }
        String uri = "file:///proj/f0.vjava";
        String text = ProjectFixtures.scriptFile(0) + "    show ";
        db.setFileText(uri, text);
        int line = 7;
        engine.complete(uri, line, 9);
        long best = Long.MAX_VALUE;
        for (int r = 0; r < 7; r++) {
            long t0 = System.nanoTime();
            JsonArray items = engine.complete(uri, line, 9);
            best = Math.min(best, System.nanoTime() - t0);
            assertTrue(items.size() > 0);
        }
        double ms = best / 1e6;
        System.out.println("[#5230] Completion best-of-7 ueber 1000 Dateien: " + ms + " ms");
        if (ProjectFixtures.timingEnforced()) {
            assertTrue(ms < 50.0, "Antwortzeit " + ms + " ms >= 50 ms");
        }
    }
}

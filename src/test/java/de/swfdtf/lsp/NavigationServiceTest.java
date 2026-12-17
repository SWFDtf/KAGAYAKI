package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5231}: Die Referenzsuche eines Labels findet alle {@code jump}- und {@code call}-Stellen
 * in 1000 Dateien; die Laufzeit wird best-of-N gemessen und nur bei freier Maschine hart geprüft.
 */
class NavigationServiceTest {

    @Test
    void referencesFindEveryJumpAndCallOverThousandFiles() {
        AnalysisDatabase db = new AnalysisDatabase();
        ProjectIndex index = new ProjectIndex(db);
        NavigationService nav = new NavigationService(index);
        for (int i = 0; i < 1000; i++) {
            db.setFileText("file:///proj/f" + i + ".vjava", ProjectFixtures.scriptFile(i));
        }
        db.setFileText("file:///proj/ziel.vjava", "label ziel:\n    say \"Ziel\"\n");
        String source = "file:///proj/f7.vjava";

        JsonArray refs = nav.references(source, 5, 10, true);
        assertEquals(2001, refs.size(), "1000 jump + 1000 call + 1 Deklaration");
        JsonArray sitesOnly = nav.references(source, 5, 10, false);
        assertEquals(2000, sitesOnly.size(), "1000 jump- und 1000 call-Stellen");

        long best = Long.MAX_VALUE;
        for (int r = 0; r < 7; r++) {
            long t0 = System.nanoTime();
            nav.references(source, 5, 10, true);
            best = Math.min(best, System.nanoTime() - t0);
        }
        double ms = best / 1e6;
        System.out.println("[#5231] References best-of-7 ueber 1000 Dateien: " + ms + " ms");
        if (ProjectFixtures.timingEnforced()) {
            assertTrue(ms < 200.0, "Referenzsuche " + ms + " ms >= 200 ms");
        }
    }

    @Test
    void definitionOfJumpTargetIsTheLabelDeclaration() {
        AnalysisDatabase db = new AnalysisDatabase();
        NavigationService nav = new NavigationService(new ProjectIndex(db));
        db.setFileText("file:///proj/a.vjava", "label start:\n    jump ende\n");
        db.setFileText("file:///proj/b.vjava", "label ende:\n    say \"fertig\"\n");
        JsonArray defs = nav.definition("file:///proj/a.vjava", 1, 10);
        assertEquals(1, defs.size());
        assertEquals("file:///proj/b.vjava", defs.get(0).getAsJsonObject().get("uri").getAsString());
        assertEquals(0, defs.get(0).getAsJsonObject().getAsJsonObject("range").getAsJsonObject("start")
                .get("line").getAsInt());
    }
}

package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5253}: Der Befehl „Ab hier abspielen“ aus der Code-Lens startet die Laufzeit am Label.
 */
class CodeLensPlayFromLabelTest {

    private static final String URI = "file:///proj/main.vjava";

    @Test
    void lensesOfferPlayFromLabelAndRunTestAndReferenceCount() {
        AnalysisDatabase db = new AnalysisDatabase();
        ProjectIndex index = new ProjectIndex(db);
        CodeLensProvider lenses = new CodeLensProvider(index);
        db.setFileText(URI, "label kap1:\n"
                + "    return\n"
                + "label test_ende:\n"
                + "    jump kap1\n");

        JsonArray all = lenses.lenses(URI);
        assertTrue(hasLens(all, "Ab hier abspielen", CodeLensProvider.PLAY_FROM_LABEL, "kap1"), all.toString());
        assertTrue(hasLens(all, "Ab hier abspielen", CodeLensProvider.PLAY_FROM_LABEL, "test_ende"), all.toString());
        assertTrue(hasLens(all, "1 Verweis", CodeLensProvider.SHOW_REFERENCES, "kap1"), all.toString());
        assertTrue(hasLens(all, "Test ausführen", CodeLensProvider.RUN_TEST, "test_ende"), all.toString());
        assertFalse(hasLens(all, "Test ausführen", CodeLensProvider.RUN_TEST, "kap1"), all.toString());
    }

    @Test
    void playFromLabelCommandPutsRuntimeAtTheLabel(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("main.vjava"), "label start:\n"
                + "    return\n"
                + "label kapitel_zwei:\n"
                + "    return\n");
        ScriptRuntime runtime = new ScriptRuntime(ProjectScanner.scan(dir));
        AnalysisDatabase db = new AnalysisDatabase();
        ProjectIndex index = new ProjectIndex(db);
        CodeLensProvider lenses = new CodeLensProvider(index);
        lenses.playFromLabel((uri, label) -> {
            runtime.jumpToLabel(label);
            return label.equals(runtime.getCurrentLabel());
        });

        JsonArray args = new JsonArray();
        args.add(URI);
        args.add("kapitel_zwei");
        boolean ok = lenses.execute(CodeLensProvider.PLAY_FROM_LABEL, args).getAsBoolean();

        assertTrue(ok, "Sprung auf das Label muss gelingen");
        assertEquals("kapitel_zwei", runtime.getCurrentLabel());
    }

    @Test
    void playFromLabelWithoutHostFailsExplicitly() {
        CodeLensProvider lenses = new CodeLensProvider(new ProjectIndex(new AnalysisDatabase()));
        JsonArray args = new JsonArray();
        args.add(URI);
        args.add("kap1");
        assertThrows(IllegalStateException.class, () -> lenses.execute(CodeLensProvider.PLAY_FROM_LABEL, args));
        assertThrows(IllegalArgumentException.class,
                () -> lenses.execute("kagayaki.unknown", new JsonArray()));
    }

    private static boolean hasLens(JsonArray lenses, String title, String command, String label) {
        for (int i = 0; i < lenses.size(); i++) {
            JsonObject cmd = lenses.get(i).getAsJsonObject().getAsJsonObject("command");
            if (title.equals(cmd.get("title").getAsString()) && command.equals(cmd.get("command").getAsString())
                    && label.equals(cmd.getAsJsonArray("arguments").get(1).getAsString())) {
                return true;
            }
        }
        return false;
    }
}

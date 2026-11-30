package de.swfdtf.demo;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.demo.features.SnowWhiteActTwoBootstrap;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.state.SaveManager;
import de.swfdtf.state.SaveSlotData;
import de.swfdtf.tools.VJavaLinter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #3025}: Ein v1.0.0-Clear-Save wird geladen und schaltet Akt 2 ohne Variablenverlust und
 * ohne Linter-Fehler frei.
 */
class SnowWhiteMigrationTest {

    @Test
    void v1ClearSaveUnlocksActTwoWithoutVariableLossOrLintErrors(@TempDir Path tempDir) throws Exception {
        SaveManager saves = new SaveManager(installFixture(tempDir, "snow_white_v1_0_0_clear_save.json", "v1_clear"));
        SaveSlotData v1 = saves.loadSlot("v1_clear");
        assertEquals("1.0.0", v1.metadata().gameVersion());
        assertTrue(SnowWhiteActTwoBootstrap.isClearSave(v1));

        SnowWhiteActTwoBootstrap bootstrap = new SnowWhiteActTwoBootstrap(
                SnowWhiteActTwoBootstrap.locateActTwoProject(Path.of("")));
        VJavaLinter.LintReport lint = bootstrap.lintActTwo();
        assertFalse(lint.hasErrors(), "Akt-2-Skripte mit Lint-Fehlern: " + lint.issues());
        assertTrue(lint.isClean(), "Akt-2-Skripte sollen 0 Fehler und 0 Warnungen haben: " + lint.issues());

        SnowWhiteActTwoBootstrap.Migration migration = bootstrap.unlock(saves, "v1_clear", "akt2");
        SaveSlotData akt2 = saves.loadSlot("akt2");
        assertEquals(v1.variables().keySet(), migration.preserved());
        for (Map.Entry<String, Object> e : v1.variables().entrySet()) {
            assertEquals(e.getValue(), akt2.variables().get(e.getKey()), "Variable verloren/verändert: " + e.getKey());
        }
        assertEquals(Boolean.TRUE, akt2.variables().get("akt2_freigeschaltet"));
        assertEquals("1.0.0", akt2.variables().get("v1_import_version"));
        assertEquals(SnowWhiteActTwoBootstrap.ACT_TWO_ENTRY_LABEL, akt2.scriptPosition().currentLabel());
        assertEquals(SnowWhiteActTwoBootstrap.ACT_TWO_VERSION, akt2.metadata().gameVersion());
        assertTrue(migration.added().containsAll(Set.of("minen_tiefe", "kristalle", "epilog_ende")));

        Set<String> visited = new LinkedHashSet<>();
        Map<String, Object> end = playActTwo(bootstrap.actTwoProjectDir(), akt2.variables(), visited);
        assertTrue(visited.containsAll(Set.of("akt2_start", "akt2_zwergenmine", "akt2_spiegel_bosskampf",
                "akt2_epilog_matrix")), visited.toString());
        assertTrue(end.keySet().containsAll(v1.variables().keySet()), "Variablen nach Akt 2 verloren");
        assertEquals("herz_der_berge", end.get("epilog_ende"), "Epilog-Matrix muss v1-Vertrauen berücksichtigen");
        assertEquals("BESTRAFT", end.get("stiefmutter_status"));
    }

    @Test
    void nonClearV1SaveIsRejected(@TempDir Path tempDir) throws IOException {
        SaveManager saves = new SaveManager(installFixture(tempDir, "snow_white_v1_0_0_save.json", "snow_white_v1"));
        SaveSlotData chapterFour = saves.loadSlot("snow_white_v1");
        assertFalse(SnowWhiteActTwoBootstrap.isClearSave(chapterFour));
        SnowWhiteActTwoBootstrap bootstrap = new SnowWhiteActTwoBootstrap(
                SnowWhiteActTwoBootstrap.locateActTwoProject(Path.of("")));
        assertThrows(IllegalStateException.class, () -> bootstrap.migrate(chapterFour));
        assertThrows(IllegalStateException.class, () -> bootstrap.unlock(saves, "snow_white_v1", "akt2"));
        assertFalse(saves.slotExists("akt2"));
    }

    private static Map<String, Object> playActTwo(Path project, Map<String, Object> variables, Set<String> visited) {
        EngineAPI engine = new EngineAPI(EngineConfig.builder().projectDir(project).headless(true).build());
        engine.getLogger().setConsoleOutputEnabled(false);
        ScriptRuntime runtime = new ScriptRuntime(ProjectScanner.scan(project), engine);
        runtime.getStateStore().restoreMap(variables);
        runtime.start();
        for (int step = 0; step < 500 && runtime.getStatus() != ScriptRuntime.Status.ENDED; step++) {
            visited.add(runtime.getCurrentLabel());
            if (runtime.getStatus() == ScriptRuntime.Status.WAITING_MENU) {
                runtime.choose(runtime.getActiveMenu().options().get(0).index());
            } else {
                runtime.advance();
            }
        }
        assertEquals(ScriptRuntime.Status.ENDED, runtime.getStatus());
        return runtime.getStateStore().snapshotMap();
    }

    private static Path installFixture(Path tempDir, String fixture, String slotId) throws IOException {
        Path source = Path.of("src", "test", "resources", fixture);
        if (!Files.exists(source)) {
            source = Path.of("demo", "src", "test", "resources", fixture);
        }
        Path savesDir = tempDir.resolve("saves");
        Files.createDirectories(savesDir);
        ByteArrayOutputStream gzip = new ByteArrayOutputStream();
        try (GZIPOutputStream out = new GZIPOutputStream(gzip)) {
            out.write(Files.readAllBytes(source));
        }
        Files.write(savesDir.resolve(slotId + ".ksav"), gzip.toByteArray());
        return savesDir;
    }
}

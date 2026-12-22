package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.platform.QuitCoordinator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft den Speichern-Dialog beim Beenden des Studios ({@code #5455}) und den Studio-Import ({@code #5454}).
 */
class StudioQuitDialogTest {

    private static final String SCRIPT = "label start:\n    \"Hallo\"\n";

    private static StudioWindowController boot(Path projectDir, EngineAPI[] apiOut) {
        EngineConfig cfg = new EngineConfig(
                EngineMode.STUDIO_DUAL_WINDOW, "2D", projectDir, 1920, 1080, true, 120, false, true);
        EngineAPI api = new EngineAPI(cfg);
        apiOut[0] = api;
        StudioWindowController controller = new StudioWindowController();
        controller.init(api, 0L, 0L);
        return controller;
    }

    private static Path project(Path dir) throws Exception {
        Path projectDir = ProjectTemplateGenerator.generate(
                dir.resolve("proj"), "Quit", null, "2D", ProjectTemplateGenerator.TemplateType.MINIMAL);
        Files.writeString(projectDir.resolve("probe.vjava"), SCRIPT, StandardCharsets.UTF_8);
        return projectDir;
    }

    @Test
    void quitWithUnsavedEditorChangesShowsSaveDialogInsteadOfQuitting(@TempDir Path dir) throws Exception {
        Path projectDir = project(dir);
        EngineAPI[] api = new EngineAPI[1];
        StudioWindowController studio = boot(projectDir, api);
        studio.openFileInEditor(projectDir.resolve("probe.vjava"), 1);
        assertFalse(studio.hasUnsavedChanges(), "frisch geöffnet ist nichts geändert");

        studio.codeEditorForTest().setText(SCRIPT + "    \"Neu\"\n");
        assertTrue(studio.hasUnsavedChanges());

        assertFalse(studio.confirmQuit(), "Cmd+Q beendet nicht sofort");
        assertTrue(studio.isQuitDialogVisible(), "Speichern-Dialog sichtbar");
        assertFalse(api[0].isQuitRequested());
    }

    @Test
    void saveAnswerWritesTheFileAndQuits(@TempDir Path dir) throws Exception {
        Path projectDir = project(dir);
        EngineAPI[] api = new EngineAPI[1];
        StudioWindowController studio = boot(projectDir, api);
        Path file = projectDir.resolve("probe.vjava");
        studio.openFileInEditor(file, 1);
        studio.codeEditorForTest().setText(SCRIPT + "    \"Neu\"\n");
        studio.confirmQuit();

        studio.answerQuitDialog(QuitCoordinator.Answer.SAVE);

        assertTrue(Files.readString(file, StandardCharsets.UTF_8).contains("\"Neu\""));
        assertTrue(api[0].isQuitRequested());
        assertFalse(studio.isQuitDialogVisible());
    }

    @Test
    void cancelKeepsStudioRunningAndFileUntouched(@TempDir Path dir) throws Exception {
        Path projectDir = project(dir);
        EngineAPI[] api = new EngineAPI[1];
        StudioWindowController studio = boot(projectDir, api);
        Path file = projectDir.resolve("probe.vjava");
        studio.openFileInEditor(file, 1);
        studio.codeEditorForTest().setText("geändert");
        studio.confirmQuit();

        studio.answerQuitDialog(QuitCoordinator.Answer.CANCEL);

        assertFalse(api[0].isQuitRequested());
        assertEquals(SCRIPT, Files.readString(file, StandardCharsets.UTF_8));
        assertTrue(studio.hasUnsavedChanges());
    }

    @Test
    void quitWithoutChangesIsImmediate(@TempDir Path dir) throws Exception {
        Path projectDir = project(dir);
        EngineAPI[] api = new EngineAPI[1];
        StudioWindowController studio = boot(projectDir, api);
        studio.openFileInEditor(projectDir.resolve("probe.vjava"), 1);
        assertTrue(studio.confirmQuit());
        assertTrue(api[0].isQuitRequested());
        assertFalse(studio.isQuitDialogVisible());
    }

    @Test
    void importCopiesOnlyVJavaFilesIntoTheProject(@TempDir Path dir) throws Exception {
        Path projectDir = project(dir);
        EngineAPI[] api = new EngineAPI[1];
        StudioWindowController studio = boot(projectDir, api);
        Path outside = Files.createDirectories(dir.resolve("extern"));
        Path script = Files.writeString(outside.resolve("fremd.vjava"), SCRIPT, StandardCharsets.UTF_8);
        Path text = Files.writeString(outside.resolve("notiz.txt"), "x", StandardCharsets.UTF_8);

        Path imported = studio.importScript(script);

        assertNotNull(imported);
        assertEquals(projectDir.toAbsolutePath().normalize().resolve("fremd.vjava"),
                imported.toAbsolutePath().normalize());
        assertEquals(SCRIPT, Files.readString(imported, StandardCharsets.UTF_8));
        assertNull(studio.importScript(text));
        assertFalse(Files.exists(projectDir.resolve("notiz.txt")));
    }
}

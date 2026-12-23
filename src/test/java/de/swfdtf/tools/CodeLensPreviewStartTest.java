package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.ui.EditorCodeLens;
import de.swfdtf.ui.SmartCodeTextArea;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** „Ab hier testen“ startet die Live-Vorschau (Fenster B) am gewählten Label ({@code #1260}). */
class CodeLensPreviewStartTest {

    @Test
    void clickingTheLensRunsTheLiveSessionFromThatLabel(@TempDir Path dir) throws Exception {
        Path project = ProjectTemplateGenerator.generate(
                dir.resolve("proj"), "Lens", null, "2D", ProjectTemplateGenerator.TemplateType.MINIMAL);
        Path main = project.resolve("main.vjava");
        Files.writeString(main, Files.readString(main) + "\nlabel zweite_szene:\n    \"Zweiter Einstieg\"\n");
        EngineAPI api = new EngineAPI(new EngineConfig(
                EngineMode.STUDIO_DUAL_WINDOW, "2D", project, 1920, 1080, true, 120, false, true));
        ScriptSession session = new ScriptSession(ProjectScanner.scan(project), api,
                new SceneController(new SceneGraph(), null, api.getLogger(), project, false),
                project.resolve("saves"));
        api.registerService(ScriptSession.class, session);
        StudioWindowController controller = new StudioWindowController();
        controller.init(api, 0L, 0L);
        try {
            SmartCodeTextArea editor = new SmartCodeTextArea();
            editor.layout(new Rect2f(0, 0, 800, 600));
            editor.setText(Files.readString(main));
            editor.setCodeLenses(text -> EditorCodeLens.compute(text, List.of()),
                    controller::jumpToLabelInPreview);

            Rect2f action = editor.testActionBounds("zweite_szene");
            editor.dispatchMouseDown(action.x() + 2, action.y() + 2, GLFW.GLFW_MOUSE_BUTTON_LEFT);

            assertEquals("zweite_szene", session.getRuntime().getCurrentLabel());
        } finally {
            controller.dispose();
        }
    }
}

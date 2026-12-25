package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineVersion;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.tools.ProjectTemplateGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Angaben im Ueber-Menue und in Vorlagen stammen aus Projekt und Build. */
class AboutMetadataTest {

    private static ScriptSession session(Path dir, String script) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), script);
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        return new ScriptSession(ProjectScanner.scan(dir), api);
    }

    private static String graphics(ScriptSession session) {
        return new AboutScreen(session, null).getRenderModeValue().getText();
    }

    private static List<String> texts(UiNode node, List<String> out) {
        if (node instanceof TextWidget text) {
            out.add(text.getText());
        }
        node.getChildren().forEach(child -> texts(child, out));
        return out;
    }

    @Test
    void sceneStatementInsideMenuCountsAs3dBeforeStartDespite2dPreference(@TempDir Path dir) throws IOException {
        ScriptSession session = session(dir, """
                label start:
                    menu:
                        "Hof":
                            scene3d courtyard
                    return
                """);
        session.getPreferencesState().setRenderMode("2D");
        assertEquals("Graphics: 3D", graphics(session));
    }

    @Test
    void plainProjectStays2dEvenWith3dPreference(@TempDir Path dir) throws IOException {
        ScriptSession session = session(dir, "label start:\n    \"Hallo\"\n    return\n");
        session.getPreferencesState().setRenderMode("3D");
        assertEquals("Graphics: 2D", graphics(session));
    }

    @Test
    void demo3dIsShownAs3dAndDemo2dAs2d(@TempDir Path dir) throws IOException {
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        assertTrue(ProjectScanner.scan(Path.of("3d-dem")).usesStage3d());
        assertFalse(ProjectScanner.scan(Path.of("2d-dem")).usesStage3d());
        assertEquals(EngineAPI.RENDER_BACKEND_NAME, api.getRenderBackendName());
        api.setProperty(EngineAPI.RENDER_BACKEND_PROPERTY, "UIKit (iOS)");
        assertEquals("UIKit (iOS)", api.getRenderBackendName());
    }

    @Test
    void engineVersionComesFromTheBuild() {
        assertEquals("KAGAYAKI " + EngineVersion.VERSION, EngineAPI.ENGINE_VERSION);
        assertTrue(EngineVersion.VERSION.matches("\\d+\\.\\d+\\.\\d+.*"), EngineVersion.VERSION);
    }

    @Test
    void templateShowsRunningVersionWithoutBakingItIn(@TempDir Path dir) throws IOException {
        Path root = ProjectTemplateGenerator.generate(dir.resolve("p"), "Probe", "2D",
                ProjectTemplateGenerator.TemplateType.MINIMAL);
        String screens = Files.readString(root.resolve("ui/screens.vjava"));
        assertTrue(screens.contains("v[engine.version]"), screens);
        assertFalse(screens.contains(EngineVersion.VERSION), screens);

        assertFalse(Files.readString(root.resolve("project.vjava.json")).contains(EngineVersion.VERSION));

        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(root).headless(true).build());
        ScriptSession session = new ScriptSession(ProjectScanner.scan(root), api);
        Screen hud = ScreenAstBuilder.build(session.getRuntime().getProjectAst().screens().get("hud_badge"),
                session.getRuntime(), action -> { });
        assertTrue(texts(hud.getRoot(), new ArrayList<>()).contains(EngineVersion.formatBanner()));
    }
}

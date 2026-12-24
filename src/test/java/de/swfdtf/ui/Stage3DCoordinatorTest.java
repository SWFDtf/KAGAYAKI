package de.swfdtf.ui;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.core.InputManager;
import de.swfdtf.graphics.stage3d.Stage3DSimulation;
import de.swfdtf.parser.ScriptRuntime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Stage3DCoordinatorTest {

    private static final String SCRIPT = """
            object3d tuer:
                box 1 2 0.2
                on_click jump auf

            label start:
                scene3d default
                spawn3d t tuer at 0 0 1
                explore3d

            label auf:
                "offen"
            """;

    @TempDir
    Path root;

    private EngineApplication app;
    private GameRuntimeCoordinator game;
    private InputManager input;

    @BeforeEach
    void boot() throws IOException {
        Files.writeString(root.resolve("script.vjava"), SCRIPT);
        EngineConfig config = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME).projectDir(root)
                .headless(true).build();
        app = new EngineApplication(config, null, new GameRuntimeCoordinator(true));
        app.initialize();
        game = (GameRuntimeCoordinator) app.getGameHost();
        input = app.getApi().getInput();
        frames(2);
        game.getSession().start("start");
        game.getScreenManager().hideScreenImmediate(MainMenuScreen.SCREEN_NAME);
        frames(2);
    }

    @AfterEach
    void close() {
        app.close();
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            input.beginFrame();
            game.update(1.0 / 60, input);
            input.endFrame();
        }
    }

    private void key(int code, int action) {
        input.beginFrame();
        input.onKey(code, 0, action, 0);
        game.update(1.0 / 60, input);
        input.endFrame();
    }

    private float playerZ() {
        return game.getSession().getRuntime().getStage3d().instance(Stage3DSimulation.PLAYER).position().z;
    }

    @Test
    void walkingKeysBelongToTheStageAndMenusStopIt() {
        ScriptRuntime runtime = game.getSession().getRuntime();
        assertEquals(ScriptRuntime.Status.EXPLORING, runtime.getStatus());
        key(GLFW.GLFW_KEY_S, GLFW.GLFW_PRESS);
        frames(20);
        key(GLFW.GLFW_KEY_S, GLFW.GLFW_RELEASE);
        frames(2);
        assertTrue(playerZ() > 5.5f, "S laeuft rueckwaerts");
        assertFalse(game.getSession().getSaveManager().slotExists("quick"), "und speichert nicht");

        key(GLFW.GLFW_KEY_ESCAPE, GLFW.GLFW_PRESS);
        key(GLFW.GLFW_KEY_ESCAPE, GLFW.GLFW_RELEASE);
        float z = playerZ();
        key(GLFW.GLFW_KEY_W, GLFW.GLFW_PRESS);
        frames(20);
        assertEquals(z, playerZ(), "Hauptmenue offen: die Figur steht");
    }

    @Test
    void interactKeyAndMouseClickReachTheObject() {
        key(GLFW.GLFW_KEY_W, GLFW.GLFW_PRESS);
        frames(130);
        key(GLFW.GLFW_KEY_W, GLFW.GLFW_RELEASE);
        frames(2);
        key(GLFW.GLFW_KEY_E, GLFW.GLFW_PRESS);
        frames(2);
        assertEquals("auf", game.getSession().getRuntime().getCurrentLabel());
    }

    @Test
    void mouseClickPicksTheObject() {
        input.beginFrame();
        input.onCursorPos(960, 540);
        input.onMouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_PRESS, 0);
        game.update(1.0 / 60, input);
        input.endFrame();
        input.beginFrame();
        input.onMouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_RELEASE, 0);
        game.update(1.0 / 60, input);
        input.endFrame();
        frames(2);
        assertEquals("auf", game.getSession().getRuntime().getCurrentLabel());
    }
}

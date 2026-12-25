package de.swfdtf.ui;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.core.InputManager;
import de.swfdtf.graphics.stage3d.Stage3D;
import de.swfdtf.graphics.stage3d.Stage3DSimulation;
import de.swfdtf.math.Vec2f;
import de.swfdtf.state.PreferencesState;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code overlay_screen}, Dialogmodus des Projekts, Sprint/Sprung per Taste und Blasen ueber 3D-Objekten. */
class Stage3DGameFeaturesTest {

    private static final String SCRIPT = """
            config:
                overlay_screen = "hud"

            screen hud:
                text "HUD"

            object3d schild:
                billboard 1 2

            label start:
                scene3d default
                spawn3d held schild at 1.5 0 0
                explore3d
            """;

    @TempDir
    Path root;

    private EngineApplication app;
    private GameRuntimeCoordinator game;
    private InputManager input;

    private void boot() throws IOException {
        Files.writeString(root.resolve("script.vjava"), SCRIPT);
        Files.writeString(root.resolve("project.vjava.json"), "{\"title\":\"t\",\"dialogueMode\":\"BUBBLE\"}");
        EngineConfig config = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME).projectDir(root)
                .headless(true).build();
        app = new EngineApplication(config, null, new GameRuntimeCoordinator(true));
        app.initialize();
        game = (GameRuntimeCoordinator) app.getGameHost();
        input = app.getApi().getInput();
        frames(2);
    }

    private void play() {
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

    private void key(int code, int action, int mods) {
        input.beginFrame();
        input.onKey(code, 0, action, mods);
        game.update(1.0 / 60, input);
        input.endFrame();
    }

    private boolean hudVisible() {
        return game.getScreenManager().getScreen("hud").isVisible();
    }

    private Stage3D.Instance player() {
        return game.getSession().getRuntime().getStage3d().instance(Stage3DSimulation.PLAYER);
    }

    @Test
    void overlayScreenStandsWhilePlayingAlsoAfterLoadingInAFreshGame() throws IOException {
        boot();
        assertFalse(hudVisible(), "nicht im Hauptmenue");
        play();
        assertTrue(hudVisible());
        game.getSession().saveToSlot("s", "t", 0, 0, null);
        app.close();
        boot();
        assertFalse(hudVisible());
        game.getSession().loadFromSlot("s");
        game.getScreenManager().hideScreenImmediate(MainMenuScreen.SCREEN_NAME);
        frames(2);
        assertTrue(hudVisible(), "ohne dass ein Label lief");
    }

    @Test
    void projectDialogueModeAppliesUntilThePlayerSavedAChoice() throws IOException {
        boot();
        PreferencesState prefs = game.getSession().getPreferencesState();
        assertEquals("BUBBLE", prefs.getDialogueMode());
        prefs.setDialogueMode("NVL");
        prefs.save(game.getSession().getSaveManager().getSavesDir());
        app.close();
        boot();
        assertEquals("NVL", game.getSession().getPreferencesState().getDialogueMode());
    }

    @Test
    void shiftSprintsAndSpaceJumps() throws IOException {
        boot();
        play();
        key(GLFW.GLFW_KEY_W, GLFW.GLFW_PRESS, 0);
        frames(2);
        float z = player().position().z;
        frames(30);
        float walked = z - player().position().z;
        key(GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_PRESS, GLFW.GLFW_MOD_SHIFT);
        frames(2);
        z = player().position().z;
        frames(30);
        assertEquals(walked * 1.7f, z - player().position().z, 0.05f);
        key(GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_RELEASE, 0);
        key(GLFW.GLFW_KEY_W, GLFW.GLFW_RELEASE, 0);
        key(GLFW.GLFW_KEY_SPACE, GLFW.GLFW_PRESS, 0);
        key(GLFW.GLFW_KEY_SPACE, GLFW.GLFW_RELEASE, 0);
        frames(10);
        assertTrue(player().position().y > 0.3f, "gesprungen: " + player().position().y);
    }

    @Test
    void bubbleAnchorFollowsTheStageObject() throws IOException {
        boot();
        play();
        BubbleDialogueScreen bubbles = (BubbleDialogueScreen) game.getScreenManager()
                .getScreen(BubbleDialogueScreen.SCREEN_NAME);
        float[] head = game.getSession().getRuntime().getStage3d().screenTop("held", 1920, 1080);
        Vec2f anchor = bubbles.resolveSpeakerAnchor("held");
        assertEquals(head[0], anchor.x(), 0.5f);
        assertEquals(head[1], anchor.y(), 0.5f);
        assertEquals(760, bubbles.resolveSpeakerAnchor("niemand").y(), 0.5f);
    }
}

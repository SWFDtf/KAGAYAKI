package de.swfdtf.ui;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.core.InputManager;
import de.swfdtf.parser.GameDrawList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code @Draw} mit Eingaben, benannte Zeichner in Screens und 2D-{@code @OnClick} im Coordinator. */
class GameDrawCoordinatorTest {

    private static final String SCRIPT = """
            @Java import {Hud}

            screen minispiel():
                draw "brett" xpos=100 ypos=100 xsize=400 ysize=300

            label start:
                "eins"
                "zwei"
                "drei"
            """;

    private static final String HUD = """
            import de.swfdtf.game.*;

            public class Hud {
                Game game;
                public boolean take;
                public int clicks;
                public int confirms;
                public int cancels;
                public int doors;
                public double width;
                public double localX;

                @Draw public void hud(GameCanvas c) {
                    c.rect(0, 0, 200, 100, "#f00");
                    if (!take) { return; }
                    c.rect(140, 790, 300, 250, "#00f8");
                    if ((c.mouseX() < 200 && c.mouseY() < 100 || c.mouseX() < 440 && c.mouseY() > 790)
                            && c.clicked()) { clicks++; }
                    if (c.pressed("confirm")) { confirms++; }
                    if (c.pressed("cancel")) { cancels++; }
                }

                @Draw("brett") public void brett(GameCanvas c) {
                    width = c.width();
                    c.rect(0, 0, c.width(), c.height(), "#0f0");
                    if (c.clicked()) { localX = c.mouseX(); }
                }

                @OnClick("tuer") public void tuer() { doors++; }
            }
            """;

    @TempDir
    Path root;

    private EngineApplication app;
    private GameRuntimeCoordinator game;
    private InputManager input;

    @BeforeEach
    void boot() throws IOException {
        Files.writeString(root.resolve("script.vjava"), SCRIPT);
        Files.writeString(root.resolve("Hud.java"), HUD);
        EngineConfig config = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME).projectDir(root)
                .headless(true).build();
        app = new EngineApplication(config, null, new GameRuntimeCoordinator(true));
        app.initialize();
        game = (GameRuntimeCoordinator) app.getGameHost();
        input = app.getApi().getInput();
        input.setVirtualGamepadSlot(0, true);
        frames(2);
        game.getSession().start("start");
        game.getScreenManager().hideScreenImmediate(MainMenuScreen.SCREEN_NAME);
        frames(200);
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

    private void key(int code) {
        for (int action : new int[] {GLFW.GLFW_PRESS, GLFW.GLFW_RELEASE}) {
            input.beginFrame();
            input.onKey(code, 0, action, 0);
            game.update(1.0 / 60, input);
            input.endFrame();
        }
        frames(2);
    }

    private void click(double x, double y) {
        for (int action : new int[] {GLFW.GLFW_PRESS, GLFW.GLFW_RELEASE}) {
            input.beginFrame();
            input.onCursorPos(x, y);
            input.onMouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT, action, 0);
            game.update(1.0 / 60, input);
            input.endFrame();
        }
        frames(2);
    }

    private Object hud(String field) {
        return game.getSession().getRuntime().textValue("Hud." + field);
    }

    private String line() {
        var dialogue = game.getSession().getRuntime().getActiveDialogue();
        return dialogue.interpolatedText();
    }

    @Test
    void consumedInputDoesNotAdvanceDialogue() throws IOException {
        Files.writeString(root.resolve("Hud.java"), HUD.replace("boolean take;", "boolean take = true;"));
        game.onReload();
        frames(200);
        assertEquals("eins", line());
        click(50, 50);
        assertEquals(1, hud("clicks"));
        key(GLFW.GLFW_KEY_SPACE);
        assertEquals(1, hud("confirms"));
        key(GLFW.GLFW_KEY_ENTER);
        assertEquals(2, hud("confirms"));
        key(GLFW.GLFW_KEY_ESCAPE);
        assertEquals(1, hud("cancels"));
        assertTrue(!game.getScreenManager().isModalActive(), "Escape darf kein Menue oeffnen");
        assertEquals("eins", line());
        // Dialogkasten: ueber der gezeichneten Flaeche gehoert der Klick dem Zeichner, daneben dem Dialog.
        click(200, 900);
        assertEquals(2, hud("clicks"));
        assertEquals("eins", line());
        padA();
        assertEquals(3, hud("confirms"));
        assertEquals("eins", line());
        click(1000, 900);
        assertEquals("zwei", line());
    }

    private void padA() {
        boolean[] down = new boolean[15];
        down[GLFW.GLFW_GAMEPAD_BUTTON_A] = true;
        for (boolean[] buttons : new boolean[][] {down, new boolean[15]}) {
            input.beginFrame();
            input.updateGamepadState(0, true, buttons, new float[] {0, 0, 0, 0, -1, -1});
            game.update(1.0 / 60, input);
            input.endFrame();
        }
        frames(2);
    }

    @Test
    void unconsumedInputStillAdvances() {
        key(GLFW.GLFW_KEY_SPACE);
        assertEquals("zwei", line());
    }

    @Test
    void namedDrawerGetsLocalCoordinates() {
        game.getScreenManager().showScreen("minispiel");
        frames(3);
        assertEquals(400.0, hud("width"));
        click(150, 160);
        assertEquals(50.0, hud("localX"));
        GameDrawWidget widget = find(game.getScreenManager().getScreen("minispiel").getRoot());
        assertTrue(widget.frame().commands().get(0) instanceof GameDrawList.Rect);
    }

    @Test
    void clickOnSpriteRunsOnClick() {
        game.getSession().getRuntime().getSceneController().spawnSprite("tuer", "tuer", 900f, 500f);
        click(30, 500);
        assertEquals(0, hud("doors"));
        var sprite = game.getSession().getRuntime().getSceneController().getActiveSprite("tuer");
        var bounds = sprite.getTransform().resolveBounds(sprite.getWidth(), sprite.getHeight(), 1920, 1080);
        click(bounds.x() + bounds.width() / 2, bounds.y() + 10);
        assertEquals(1, hud("doors"));
    }

    private static GameDrawWidget find(UiNode node) {
        if (node instanceof GameDrawWidget widget) {
            return widget;
        }
        for (UiNode child : node.getChildren()) {
            GameDrawWidget found = find(child);
            if (found != null) {
                return found;
            }
        }
        return null;
    }
}

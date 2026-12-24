package de.swfdtf.ui;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.core.InputManager;
import de.swfdtf.parser.ScriptRuntime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Spiel nur mit dem Gamepad: Weiter, Auswahl, Menüs, Verlauf, Speichern/Laden, Tastensymbole. */
@Timeout(value = 60, unit = TimeUnit.SECONDS)
class GamepadPlaythroughTest {

    private static final String SCRIPT = """
            label start:
                "eins"
                "zwei"
                menu:
                    "links":
                        "L"
                    "rechts":
                        "R"
                "ende"
            """;

    @TempDir
    Path root;

    private EngineApplication app;
    private GameRuntimeCoordinator game;
    private ScreenManager screens;
    private InputManager input;

    @BeforeEach
    void bootDefault() throws IOException {
        boot(root, SCRIPT);
    }

    private void boot(Path project, String script) throws IOException {
        Files.createDirectories(project);
        Files.writeString(project.resolve("script.vjava"), script);
        EngineConfig config = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME).projectDir(project)
                .headless(true).build();
        app = new EngineApplication(config, null, new GameRuntimeCoordinator(true));
        app.initialize();
        game = (GameRuntimeCoordinator) app.getGameHost();
        screens = game.getScreenManager();
        input = app.getApi().getInput();
        frames(2);
    }

    @AfterEach
    void close() {
        app.close();
    }

    @Test
    void playsFromMainMenuThroughChoiceWithOneActionPerPress() {
        press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        if (status() != ScriptRuntime.Status.WAITING_DIALOGUE) {
            press(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN);
            press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        }
        assertEquals("eins", line(), "Start aus dem Hauptmenü");
        finishTyping();
        press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        assertEquals("zwei", line(), "A = weiter");
        finishTyping();
        press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        assertEquals(ScriptRuntime.Status.WAITING_MENU, status(), "ein Druck öffnet das Menü, wählt aber nicht");
        press(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN);
        press(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN);
        press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        assertEquals("R", line(), "zweite Option gewählt");
        finishTyping();
        press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        assertEquals("ende", line(), "alte Auswahl-Buttons fangen A nicht ab");
    }

    @Test
    void menuHistoryAndSaveLoadAreReachable() {
        start();
        press(GLFW.GLFW_GAMEPAD_BUTTON_Y);
        assertTrue(visible(HistoryLogScreen.SCREEN_NAME), "Y = Verlauf");
        press(GLFW.GLFW_GAMEPAD_BUTTON_B);
        assertFalse(visible(HistoryLogScreen.SCREEN_NAME), "B schließt");
        press(GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER);
        finishTyping();
        press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        assertEquals("zwei", line());
        press(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER);
        assertEquals("eins", line(), "Schnellspeichern (RB) und -laden (LB)");
        press(GLFW.GLFW_GAMEPAD_BUTTON_START);
        assertTrue(visible(MainMenuScreen.SCREEN_NAME), "Start = Menü");
    }

    @Test
    void inputPromptCanBeSubmittedWithThePad() throws IOException {
        app.close();
        boot(root.resolve("eingabe"),
                "label start:\n    \"eins\"\n    input name \"Wer?\" default \"Ada\"\n    \"hallo [name]\"\n");
        start();
        finishTyping();
        press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        assertEquals(ScriptRuntime.Status.WAITING_INPUT, status());
        for (int i = 0; i < 3 && status() == ScriptRuntime.Status.WAITING_INPUT; i++) {
            press(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN);
            press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        }
        assertEquals("hallo Ada", line());
    }

    @Test
    void viewSavesIntoARealSlotAndTheMainMenuLoadsIt() {
        start();
        press(GLFW.GLFW_GAMEPAD_BUTTON_BACK);
        assertTrue(visible(SaveLoadScreen.SCREEN_NAME), "View = Speichern");
        SaveLoadScreen saveLoad = (SaveLoadScreen) screens.getScreen(SaveLoadScreen.SCREEN_NAME);
        pressUntilFocused(saveLoad.getVisibleCards().get(0).getActionButton());
        press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        press(GLFW.GLFW_GAMEPAD_BUTTON_B);
        assertFalse(visible(SaveLoadScreen.SCREEN_NAME));
        finishTyping();
        press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        assertEquals("zwei", line());
        press(GLFW.GLFW_GAMEPAD_BUTTON_START);
        MainMenuScreen menu = (MainMenuScreen) screens.getScreen(MainMenuScreen.SCREEN_NAME);
        pressUntilFocused(menu.getLoadButton());
        press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        assertTrue(visible(SaveLoadScreen.SCREEN_NAME), "Laden aus dem Hauptmenü");
        pressUntilFocused(saveLoad.getVisibleCards().get(0).getActionButton());
        press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        frames(5);
        assertEquals("eins", line(), "Spielstand geladen");
    }

    private void pressUntilFocused(UiNode target) {
        int[] directions = {GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN, GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT};
        for (int direction : directions) {
            for (int i = 0; i < 30 && screens.getFocusedNode() != target; i++) {
                press(direction);
            }
        }
        assertEquals(target, screens.getFocusedNode(), "per Steuerkreuz erreichbar");
    }

    @Test
    void historyScrollsWithTheStick() {
        start();
        for (int i = 0; i < 40; i++) {
            game.getSession().getHistoryLog().append(0, "l" + i, "e", null, "Zeile " + i, null);
        }
        press(GLFW.GLFW_GAMEPAD_BUTTON_Y);
        Viewport view = find(screens.getScreen(HistoryLogScreen.SCREEN_NAME).getRoot(), Viewport.class);
        float before = view.getScrollY();
        for (int i = 0; i < 20; i++) {
            frame(new boolean[15], axes(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y, -1.0f));
        }
        assertTrue(view.getScrollY() < before, before + " -> " + view.getScrollY());
    }

    @Test
    void dpadOnQuickMenuThenBReturnsToAdvance() {
        start();
        finishTyping();
        press(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN);
        press(GLFW.GLFW_GAMEPAD_BUTTON_B);
        press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        assertEquals("zwei", line());
    }

    @Test
    void hintShowsPadGlyphsAndHidesForKeyboard() {
        start();
        press(GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_THUMB);
        assertTrue(visible(GamepadHintScreen.SCREEN_NAME));
        TextWidget hint = find(screens.getScreen(GamepadHintScreen.SCREEN_NAME).getRoot(), TextWidget.class);
        assertTrue(hint.getText().contains("[A]") && hint.getText().contains("[Y]"), hint.getText());
        input.beginFrame();
        input.onKey(GLFW.GLFW_KEY_Q, 0, GLFW.GLFW_PRESS, 0);
        game.update(0.016, input);
        input.endFrame();
        frames(1);
        assertFalse(visible(GamepadHintScreen.SCREEN_NAME));
    }

    private void start() {
        press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        if (status() != ScriptRuntime.Status.WAITING_DIALOGUE) {
            press(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN);
            press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        }
        assertEquals("eins", line());
    }

    private void finishTyping() {
        frames(200);
    }

    private ScriptRuntime.Status status() {
        return game.getSession().getRuntime().getStatus();
    }

    private String line() {
        ScriptRuntime.DialoguePrompt say = game.getSession().getRuntime().getActiveDialogue();
        return say == null ? null : say.interpolatedText();
    }

    private boolean visible(String name) {
        return screens.getScreen(name).isVisible();
    }

    private static <T extends UiNode> T find(UiNode node, Class<T> type) {
        if (type.isInstance(node)) {
            return type.cast(node);
        }
        for (UiNode child : node.getChildren()) {
            T found = find(child, type);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private void press(int button) {
        boolean[] down = new boolean[15];
        down[button] = true;
        frame(down, new float[6]);
        frame(new boolean[15], new float[6]);
        frames(1);
    }

    private static float[] axes(int axis, float value) {
        float[] out = new float[6];
        out[GLFW.GLFW_GAMEPAD_AXIS_LEFT_TRIGGER] = -1.0f;
        out[GLFW.GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER] = -1.0f;
        out[axis] = value;
        return out;
    }

    private void frame(boolean[] buttons, float[] axes) {
        input.beginFrame();
        float[] state = axes.clone();
        state[GLFW.GLFW_GAMEPAD_AXIS_LEFT_TRIGGER] = -1.0f;
        state[GLFW.GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER] = -1.0f;
        input.updateGamepadState(0, true, buttons, state);
        game.update(0.016, input);
        input.endFrame();
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            input.beginFrame();
            game.update(0.016, input);
            input.endFrame();
        }
    }
}

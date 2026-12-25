package de.swfdtf.ui;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.core.InputManager;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.stage3d.Stage3DInput;
import de.swfdtf.graphics.stage3d.Stage3DSimulation;
import de.swfdtf.parser.ScriptRuntime;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Laufen mit HUD: Mausfang, Fadenkreuz, A/X, Menuemodus und Pfeile ueber den Coordinator. */
class Stage3DWalkInputTest {

    private static final String SCRIPT = """
            config:
                overlay_screen = "hud"
            %s
            screen hud:
                modal false
                zorder 150
                key K_M action "show_screen:karte"
                frame xpos 20 ypos 20 width 400:
                    vbox:
                        textbutton "Karte" action "show_screen:karte"
                        textbutton "Erfolge" action "show_screen:karte"

            screen karte:
                modal true
                zorder 260
                frame xpos 600 ypos 300 width 400:
                    textbutton "Zu" action "hide_screen:karte"

            object3d tuer:
                box 1 2 0.2
                on_click jump auf

            label start:
                scene3d default
                spawn3d t tuer at 0 0 1
                explore3d

            label vorwort:
                scene3d default
                spawn3d t tuer at 0 0 1
                "eins"
                "zwei"
                "drei"
                explore3d

            label ende:
                scene3d default
                explore3d

            label auf:
                "offen"
                menu:
                    "weiter":
                        jump zurueck

            label zurueck:
                explore3d
            """;

    @TempDir
    Path root;

    private EngineApplication app;
    private GameRuntimeCoordinator game;
    private InputManager input;
    private ScriptRuntime runtime;
    private ScreenManager screens;
    private final boolean[] buttons = new boolean[15];
    private final float[] axes = new float[6];
    private boolean padConnected;

    private void boot(String config) throws IOException {
        Files.writeString(root.resolve("script.vjava"), SCRIPT.formatted(config));
        EngineConfig engine = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME).projectDir(root)
                .headless(true).build();
        app = new EngineApplication(engine, null, new GameRuntimeCoordinator(true));
        app.initialize();
        game = (GameRuntimeCoordinator) app.getGameHost();
        input = app.getApi().getInput();
        input.setCursorCaptureSupported(true);
        frames(2);
        game.getSession().start("start");
        game.getScreenManager().hideScreenImmediate(MainMenuScreen.SCREEN_NAME);
        runtime = game.getSession().getRuntime();
        screens = game.getScreenManager();
        frames(3);
    }

    @AfterEach
    void close() {
        app.close();
    }

    private void frames(int count) {
        for (int i = 0; i < count; i++) {
            input.beginFrame();
            if (padConnected) {
                input.updateGamepadState(0, true, buttons, axes);
            }
            game.update(1.0 / 60, input);
            input.endFrame();
        }
    }

    private void press(int button) {
        padConnected = true;
        buttons[button] = true;
        frames(1);
        buttons[button] = false;
        frames(3);
    }

    private void stick(int axis, float value, int count) {
        padConnected = true;
        axes[axis] = value;
        frames(count);
        axes[axis] = 0;
        frames(2);
    }

    private void key(int code) {
        input.onKey(code, 0, GLFW.GLFW_PRESS, 0);
        frames(1);
        input.onKey(code, 0, GLFW.GLFW_RELEASE, 0);
        frames(3);
    }

    private void click() {
        input.onMouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_PRESS, 0);
        frames(1);
        input.onMouseButton(GLFW.GLFW_MOUSE_BUTTON_LEFT, GLFW.GLFW_RELEASE, 0);
        frames(3);
    }

    private float playerZ() {
        return runtime.getStage3d().instance(Stage3DSimulation.PLAYER).position().z;
    }

    private String focusedText() {
        return screens.getFocusedNode() instanceof TextButton button ? button.getText() : "";
    }

    private boolean crosshair() {
        frames(1);
        return app.getSceneGraph().removeByTag(SceneGraph.LAYER_INSPECTOR, "stage3d_crosshair") > 0;
    }

    // An die Tuer heran, ohne zu interagieren.
    private void walkToDoor() {
        stick(GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y, -1, 130);
    }

    private void playDoorWith(int button) throws IOException {
        boot("");
        walkToDoor();
        assertNull(screens.getFocusedNode(), "der Stick waehlt keinen HUD-Knopf");
        press(button);
        assertFalse(screens.isModalActive(), "kein HUD-Knopf ausgeloest");
        assertEquals("auf", runtime.getCurrentLabel(), "interagiert");
        for (int i = 0; i < 6 && runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE; i++) {
            frames(60);
            press(button);
        }
        assertEquals(ScriptRuntime.Status.WAITING_MENU, runtime.getStatus(), "weitergeblaettert");
        assertFalse(input.isCursorCaptured(), "Auswahl gibt die Maus frei");
        stick(GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y, 1, 2);
        press(button);
        assertEquals(ScriptRuntime.Status.EXPLORING, runtime.getStatus(), "Auswahl bestaetigt");
        assertEquals("zurueck", runtime.getCurrentLabel(), "nicht gleich wieder interagiert");
    }

    @Test
    void gamepadATalksAdvancesAndChooses() throws IOException {
        playDoorWith(GLFW.GLFW_GAMEPAD_BUTTON_A);
    }

    @Test
    void gamepadXTalksAdvancesAndChooses() throws IOException {
        playDoorWith(GLFW.GLFW_GAMEPAD_BUTTON_X);
    }

    @Test
    void dpadWalksAndLeavesTheHudAlone() throws IOException {
        boot("");
        padConnected = true;
        buttons[GLFW.GLFW_GAMEPAD_BUTTON_DPAD_UP] = true;
        float before = playerZ();
        frames(30);
        assertTrue(playerZ() < before - 0.5f);
        assertNull(screens.getFocusedNode());
    }

    @Test
    void arrowKeysWalkWithoutMovingFocus() throws IOException {
        boot("");
        float before = playerZ();
        input.onKey(GLFW.GLFW_KEY_UP, 0, GLFW.GLFW_PRESS, 0);
        frames(30);
        input.onKey(GLFW.GLFW_KEY_UP, 0, GLFW.GLFW_RELEASE, 0);
        assertTrue(playerZ() < before - 0.5f);
        key(GLFW.GLFW_KEY_DOWN);
        assertNull(screens.getFocusedNode());
        key(GLFW.GLFW_KEY_M);
        assertTrue(screens.isModalActive(), "Tastenbelegungen des HUD bleiben");
    }

    @Test
    void leftStickClickOpensTheMenuModeAndBothWaysLeadBack() throws IOException {
        boot("");
        press(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_THUMB);
        assertEquals("Karte", focusedText(), "Menuemodus zeigt die Auswahl");
        assertFalse(input.isCursorCaptured());
        assertFalse(crosshair());
        float before = playerZ();
        stick(GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y, 1, 2);
        assertEquals("Erfolge", focusedText());
        assertEquals(before, playerZ(), 1e-4f, "Laufen gesperrt");
        press(GLFW.GLFW_GAMEPAD_BUTTON_B);
        assertNull(screens.getFocusedNode());
        walkToDoor();
        assertTrue(playerZ() < before - 0.5f, "laeuft wieder");

        press(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_THUMB);
        press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        assertTrue(screens.isModalActive(), "A waehlt den Knopf");
        press(GLFW.GLFW_GAMEPAD_BUTTON_B);
        assertFalse(screens.isModalActive(), "B schliesst die Karte");
        press(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_THUMB);
        assertNull(screens.getFocusedNode(), "L3 geht zurueck zum Laufen");
        assertTrue(input.isCursorCaptured());
    }

    @Test
    void menuModeReachesHudAndQuickBarDuringDialogue() throws IOException {
        boot("");
        walkToDoor();
        press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        press(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_THUMB);
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int button : new int[] {GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT, GLFW.GLFW_GAMEPAD_BUTTON_DPAD_UP,
            GLFW.GLFW_GAMEPAD_BUTTON_DPAD_LEFT, GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN}) {
            for (int i = 0; i < 6; i++) {
                seen.add(focusedText());
                press(button);
            }
        }
        assertTrue(seen.contains("Karte") && seen.contains("History"), seen.toString());
    }

    @Test
    void duringADialogueTheStickChoosesNothing() throws IOException {
        boot("");
        walkToDoor();
        press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        stick(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X, 1, 3);
        assertNull(screens.getFocusedNode(), "die Schnellleiste bleibt unberuehrt");
        assertFalse(screens.isModalActive());
    }

    @Test
    void aLineBeforeTheFirstExploreLeavesTheHudAlone() throws IOException {
        boot("");
        game.getSession().start("vorwort");
        frames(120);
        assertFalse(input.isCursorCaptured());
        for (int button : new int[] {GLFW.GLFW_GAMEPAD_BUTTON_A, GLFW.GLFW_GAMEPAD_BUTTON_X}) {
            String before = runtime.getActiveDialogue().interpolatedText();
            stick(GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y, 1, 3);
            assertNull(screens.getFocusedNode());
            press(button);
            frames(60);
            assertFalse(screens.isModalActive());
            assertFalse(before.equals(runtime.getActiveDialogue().interpolatedText()), "weitergeblaettert");
        }
        press(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_THUMB);
        assertNotNull(screens.getFocusedNode(), "L3 auch vor dem Erkunden");
    }

    @Test
    void aStoryAfterAClickKeepsTheMouseFree() throws IOException {
        boot("");
        walkToDoor();
        press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        assertFalse(input.isCursorCaptured());
        assertFalse(crosshair());
        game.getSession().start("vorwort");
        frames(5);
        assertFalse(input.isCursorCaptured());
    }

    @Test
    void aLoadedDialogueAlsoIgnoresTheStick() throws IOException {
        boot("");
        walkToDoor();
        press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        frames(60);
        game.getSession().quickSave();
        game.getSession().start("start");
        frames(5);
        game.getSession().quickLoad();
        frames(60);
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        stick(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X, 1, 3);
        assertNull(screens.getFocusedNode());
        press(GLFW.GLFW_GAMEPAD_BUTTON_A);
        frames(60);
        assertEquals(ScriptRuntime.Status.WAITING_MENU, runtime.getStatus(), "A blaettert weiter");
    }

    @Test
    void twoUpdatesInOneFrameToggleAndLookOnlyOnce() throws IOException {
        boot("");
        padConnected = true;
        buttons[GLFW.GLFW_GAMEPAD_BUTTON_LEFT_THUMB] = true;
        input.beginFrame();
        input.updateGamepadState(0, true, buttons, axes);
        game.update(1.0 / 60, input);
        game.update(1.0 / 60, input);
        input.endFrame();
        assertEquals("Karte", focusedText());
        buttons[GLFW.GLFW_GAMEPAD_BUTTON_LEFT_THUMB] = false;
        frames(1);
        press(GLFW.GLFW_GAMEPAD_BUTTON_B);

        float yaw = runtime.getStage3d().cameraYaw();
        input.onCursorPos(100, 100);
        input.onCursorPos(200, 100);
        input.beginFrame();
        game.update(1.0 / 60, input);
        game.update(1.0 / 60, input);
        input.endFrame();
        frames(3);
        assertEquals(yaw - 12, runtime.getStage3d().cameraYaw(), 1e-3f);
    }

    @Test
    void theCapturedMouseLooksAroundAndItsClickHitsWhatTheCrosshairShows() throws IOException {
        boot("");
        assertTrue(input.isCursorCaptured());
        assertTrue(crosshair());
        assertEquals(960, input.getLogicalMouseX(), 1e-6);
        float yaw = runtime.getStage3d().cameraYaw();
        input.onCursorPos(400, 300);
        input.onCursorPos(500, 300);
        frames(3);
        assertEquals(yaw - 12, runtime.getStage3d().cameraYaw(), 1e-3f, "umsehen ohne Klicken");
        input.onCursorPos(400, 300);
        frames(3);

        click();
        assertEquals("start", runtime.getCurrentLabel(), "zu weit weg: kein Klick, kein Hinlaufen");
        float z = playerZ();
        frames(30);
        assertEquals(z, playerZ(), 1e-4f);
        walkToDoor();
        click();
        assertEquals("auf", runtime.getCurrentLabel());
        assertFalse(input.isCursorCaptured(), "Dialogzeile: nicht am Laufen, Maus frei");
        for (int i = 0; i < 6 && runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE; i++) {
            frames(60);
            input.onCursorPos(960, 940);
            click();
        }
        assertEquals(ScriptRuntime.Status.WAITING_MENU, runtime.getStatus(), "Klick blaettert weiter");
        assertFalse(input.isCursorCaptured());
        assertFalse(crosshair());
    }

    @Test
    void mapAndLostFocusFreeTheMouse() throws IOException {
        boot("");
        key(GLFW.GLFW_KEY_M);
        assertFalse(input.isCursorCaptured());
        screens.hideScreenImmediate("karte");
        frames(2);
        assertTrue(input.isCursorCaptured());
        input.onWindowFocus(false);
        assertFalse(input.isCursorCaptured());
        frames(2);
        assertFalse(input.isCursorCaptured());
        input.onWindowFocus(true);
        frames(2);
        assertTrue(input.isCursorCaptured());
        key(GLFW.GLFW_KEY_ESCAPE);
        assertFalse(input.isCursorCaptured(), "Spielmenue");
    }

    @Test
    void theProjectCanSwitchTheMouseLockOff() throws IOException {
        boot("    world3d.mouselock = off");
        assertFalse(input.isCursorCaptured());
        assertFalse(crosshair());
    }

    @Test
    void hintsNameTheButtonOfTheDeviceInUse() throws IOException {
        boot("");
        ActionGlyphResolver glyphs = new ActionGlyphResolver(GamepadHintScreen.padActions());
        assertEquals("[E] an", glyphs.expand("{action:interact} an", false));
        glyphs.noteGamepad();
        assertEquals("[A] an", glyphs.expand("{action:interact} an", false));
        assertNotNull(glyphs.resolve("MenuMode").orElse(null));
    }

    private void finger(long id, Stage3DInput.Phase phase, float x, float y) {
        game.stageTouch(id, phase, x, y);
    }

    private static UiNode button(UiNode node, String text) {
        if (node instanceof TextButton found && text.equals(found.getText())) {
            return found;
        }
        for (UiNode child : node.getChildren()) {
            UiNode found = button(child, text);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    @Test
    void twoFingersWalkAndLookAtTheSameTime() throws IOException {
        boot("");
        assertTrue(game.stageTakesTouch(200, 800));
        UiNode hud = button(screens.getScreen("hud").getRoot(), "Karte");
        assertFalse(game.stageTakesTouch(hud.getBounds().x() + 5, hud.getBounds().y() + 5), "HUD-Knopf bleibt UI");
        float before = playerZ();
        float yaw = runtime.getStage3d().cameraYaw();
        finger(1, Stage3DInput.Phase.DOWN, 200, 800);
        finger(2, Stage3DInput.Phase.DOWN, 1500, 500);
        frames(1);
        finger(1, Stage3DInput.Phase.MOVE, 200, 650);
        finger(2, Stage3DInput.Phase.MOVE, 1600, 500);
        frames(30);
        assertTrue(playerZ() < before - 0.5f, "Stick laeuft weiter, solange der Finger liegt");
        assertTrue(runtime.getStage3d().cameraYaw() != yaw, "der zweite Finger dreht den Blick");
        game.releaseStageTouches();
        float stopped = playerZ();
        frames(30);
        assertEquals(stopped, playerZ(), 1e-4f, "nach Abbruch steht die Figur");
        assertEquals(ScriptRuntime.Status.EXPLORING, runtime.getStatus(), "Abbruch ist kein Antippen");
    }

    @Test
    void interactButtonWorksWhileTheStickIsHeld() throws IOException {
        boot("");
        walkToDoor();
        finger(1, Stage3DInput.Phase.DOWN, 200, 800);
        frames(2);
        game.stageInteract();
        frames(3);
        assertEquals("auf", runtime.getCurrentLabel());
        assertFalse(game.stageWalking(), "im Gespraech keine Laufknoepfe");
    }

    @Test
    void openMenuLeavesTheFingersToTheInterface() throws IOException {
        boot("");
        key(GLFW.GLFW_KEY_M);
        assertFalse(game.stageWalking());
        assertFalse(game.stageTakesTouch(200, 800));
    }
}

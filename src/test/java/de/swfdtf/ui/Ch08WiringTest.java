package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.InputManager;
import de.swfdtf.core.InputTiming;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.state.CodexGlossaryManager;
import de.swfdtf.state.PersistentState;
import de.swfdtf.state.PreferencesState;
import de.swfdtf.tools.ProjectTemplateGenerator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Einbindung der Kapitel-8-Bausteine in Spiel und Studio. */
class Ch08WiringTest {

    @AfterEach
    void resetTiming() {
        InputTiming.apply(0, 0, 0, 0);
    }

    @Test
    void holdDeleteTakesExactlyTheConfiguredTimeAndAbortsOnRelease() {
        InputTiming.apply(0, 0, 0, 1500);
        AtomicInteger deleted = new AtomicInteger();
        HoldDeleteButton button = new HoldDeleteButton("Delete", deleted::incrementAndGet);
        button.setBounds(new de.swfdtf.math.Rect2f(0, 0, 100, 34));
        button.dispatchMouseDown(10, 10, 0);
        frames(button, 14);
        button.dispatchMouseUp(10, 10, 0);
        frames(button, 20);
        assertEquals(0, deleted.get(), "losgelassen nach 1,4 s");

        button.dispatchMouseDown(10, 10, 0);
        frames(button, 14);
        assertEquals(0, deleted.get(), "1400 ms reichen nicht");
        frames(button, 1);
        assertEquals(1, deleted.get(), "bei 1500 ms");
    }

    @Test
    void holdDeleteReleasesWhenTheKeyIsNoLongerDown() {
        AtomicInteger deleted = new AtomicInteger();
        HoldDeleteButton button = new HoldDeleteButton("Delete", deleted::incrementAndGet);
        button.setFocused(true);
        button.dispatchKeyPressed(GLFW.GLFW_KEY_ENTER, 0);
        button.releaseUnlessKeyDown(new InputManager());
        frames(button, 20);
        assertEquals(0, deleted.get());
        assertEquals(0.0, button.progress());
    }

    @Test
    void codexRightStickScrollsSmoothlyAndLeftStickStepsThroughRows() {
        CodexGlossaryManager manager = new CodexGlossaryManager(new PersistentState());
        for (int i = 0; i < 60; i++) {
            manager.register(new CodexGlossaryManager.CodexEntry("e" + i, "Eintrag " + i, "Orte", "s", "t"));
            manager.unlock("e" + i);
        }
        ScreenManager screens = new ScreenManager();
        CodexScreen codex = new CodexScreen(manager, screens);
        screens.showScreen(codex);
        screens.update(0.016, pad(0.0f, 0.0f));
        screens.update(0.5, pad(0.0f, 0.0f));

        screens.update(0.1, pad(0.0f, 0.5f));
        float half = codex.getListViewport().getScrollY();
        screens.update(0.1, pad(0.0f, 1.0f));
        assertEquals(2.0f * half, codex.getListViewport().getScrollY() - half, 1.0f, "proportional");
        assertTrue(half > 0.0f);

        List<UiNode> focused = new ArrayList<>();
        for (int push = 0; push < 6; push++) {
            screens.update(0.016, pad(1.0f, 0.0f));
            screens.update(0.016, pad(0.0f, 0.0f));
            focused.add(screens.getFocusedNode());
        }
        assertEquals(6, new HashSet<>(focused).size(), "je Kippen genau ein neues Ziel");
    }

    @Test
    void actionTagsInAScriptTextboxFollowTheDeviceInTheNextFrame(@TempDir Path dir) throws IOException {
        Path root = ProjectTemplateGenerator.generate(dir.resolve("p"), "Glyphs", "2D",
                ProjectTemplateGenerator.TemplateType.STARTER);
        Files.writeString(root.resolve("script.vjava"), """
                label start:
                    "Press {action:interact}"
                """);
        ScriptSession session = new ScriptSession(ProjectScanner.scan(root),
                new EngineAPI(EngineConfig.builder().projectDir(root).headless(true).build()));
        ScreenManager screens = new ScreenManager();
        ActionGlyphResolver resolver = new ActionGlyphResolver(GamepadHintScreen.padActions());
        resolver.setGamepadName("DualSense Wireless Controller");
        screens.setActionGlyphResolver(resolver);
        AdvDialogueScreen dialogue = new AdvDialogueScreen(session, screens);
        screens.showScreen(dialogue);
        session.start();
        screens.update(0.016, new InputManager());
        assertEquals("Press [E]", dialogue.getDialogueTextWidget().getText());

        InputManager pressed = pad(0.0f, 0.0f);
        boolean[] buttons = new boolean[GLFW.GLFW_GAMEPAD_BUTTON_LAST + 1];
        buttons[GLFW.GLFW_GAMEPAD_BUTTON_A] = true;
        float[] axes = new float[GLFW.GLFW_GAMEPAD_AXIS_LAST + 1];
        pressed.updateGamepadState(0, true, buttons, axes);
        screens.update(0.016, pressed);
        assertEquals("Press [Cross]", dialogue.getDialogueTextWidget().getText());
    }

    @Test
    void calibrationWizardStoresTheMeasuredDeadzoneAndOuterThreshold(@TempDir Path dir) throws IOException {
        InputManager input = new InputManager();
        input.setVirtualGamepadSlot(0, true);
        PreferencesState prefs = new PreferencesState();
        AtomicInteger saved = new AtomicInteger();
        CalibrationWizardScreen wizard = new CalibrationWizardScreen(input, prefs, saved::incrementAndGet,
                () -> { });
        wizard.onShow();
        sticks(input, 0.09f, -0.02f);
        for (int i = 0; i < 20; i++) {
            wizard.update(0.1);
        }
        assertEquals(CalibrationWizardScreen.Step.SWEEP, wizard.step());
        for (int deg = 0; deg < 360; deg += 5) {
            float x = (float) (0.9 * Math.cos(Math.toRadians(deg)));
            float y = (float) (0.9 * Math.sin(Math.toRadians(deg)));
            sticks(input, x, y);
            wizard.update(0.016);
        }
        assertEquals(CalibrationWizardScreen.Step.TUNE, wizard.step());
        wizard.nextButton().click();
        assertEquals(1, saved.get());
        assertEquals(0.12f, prefs.getAxialDeadzone(), 1.0e-4f);
        assertEquals(0.882f, prefs.getStickOuterThreshold(), 1.0e-4f);

        prefs.save(dir);
        PreferencesState loaded = PreferencesState.load(dir);
        assertEquals(prefs.getStickOuterThreshold(), loaded.getStickOuterThreshold());
        assertEquals(prefs.getAxialDeadzone(), loaded.getAxialDeadzone());

        input.setStickOuterThreshold(loaded.getStickOuterThreshold());
        sticks(input, 0.89f, 0.0f);
        assertEquals(1.0f, input.getGamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X));
    }

    @Test
    void everyActionPillButtonWorksWithMouseDwellAndScanAndThePillCanBeDragged(@TempDir Path dir)
            throws IOException {
        Path root = ProjectTemplateGenerator.generate(dir.resolve("p"), "Pill", "2D",
                ProjectTemplateGenerator.TemplateType.STARTER);
        ScriptSession session = new ScriptSession(ProjectScanner.scan(root),
                new EngineAPI(EngineConfig.builder().projectDir(root).headless(true).build()));
        ScreenManager screens = new ScreenManager();
        screens.registerScreen(new AdvDialogueScreen(session, screens));
        ActionPillScreen pill = new ActionPillScreen(session, screens);
        screens.showScreen(pill);
        for (String mode : List.of(ActionPillScreen.PILL, ActionPillScreen.ONE_HAND)) {
            pill.apply(mode);
            session.start();
            screens.update(0.016, null);
            AdvDialogueScreen dialogue = (AdvDialogueScreen) screens.getScreen(AdvDialogueScreen.SCREEN_NAME);
            for (TextButton button : pill.buttons()) {
                Rect2f b = button.getBounds();
                assertTrue(b.width() >= 44.0f && b.height() >= 44.0f, "groß genug für den Finger");
                // Maus, Finger und Verweil-Klick treffen den Knopf, Switch-Scan braucht ihn fokussierbar.
                button.setEnabled(true);
                assertTrue(screens.interactiveAt(b.centerX(), b.centerY()) == button, button.getText());
            }
            TextButton auto = pill.buttons().get(1);
            Rect2f at = auto.getBounds();
            boolean start = dialogue.isAutoActive();
            screens.dispatchMouseDown(at.centerX(), at.centerY(), 0);
            screens.dispatchMouseUp(at.centerX(), at.centerY(), 0);
            assertEquals(!start, dialogue.isAutoActive(), "Maus und Finger");
            GazeDwellInputAdapter gaze = new GazeDwellInputAdapter(screens, 0.5);
            for (int i = 0; i < 10; i++) {
                gaze.sample(at.centerX(), at.centerY(), 0.1);
            }
            assertEquals(start, dialogue.isAutoActive(), "Verweil-Klick");
            auto.setFocused(true);
            auto.dispatchKeyPressed(GLFW.GLFW_KEY_ENTER, 0);
            auto.setFocused(false);
            assertEquals(!start, dialogue.isAutoActive(), "Switch-Scan");
        }
        Rect2f before = pill.bar().getBounds();
        Rect2f grip = pill.handle().getBounds();
        screens.dispatchMouseDown(grip.centerX(), grip.centerY(), 0);
        screens.dispatchMouseMove(grip.centerX() - 300.0f, grip.centerY() - 200.0f);
        screens.dispatchMouseUp(grip.centerX() - 300.0f, grip.centerY() - 200.0f, 0);
        screens.update(0.016, null);
        assertEquals(before.x() - 300.0f, pill.bar().getBounds().x(), 1.0f);
        assertEquals(before.y() - 200.0f, pill.bar().getBounds().y(), 1.0f);
    }

    // Beide Sticks in dieselbe Stellung.
    private static void sticks(InputManager input, float x, float y) {
        float[] axes = {x, y, x, y, -1.0f, -1.0f};
        input.updateGamepadState(0, true, new boolean[GLFW.GLFW_GAMEPAD_BUTTON_LAST + 1], axes);
    }

    private static InputManager pad(float leftY, float rightY) {
        InputManager input = new InputManager();
        input.setVirtualGamepadSlot(0, true);
        float[] axes = new float[GLFW.GLFW_GAMEPAD_AXIS_LAST + 1];
        axes[GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y] = leftY;
        axes[GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y] = rightY;
        axes[GLFW.GLFW_GAMEPAD_AXIS_LEFT_TRIGGER] = -1.0f;
        axes[GLFW.GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER] = -1.0f;
        input.updateGamepadState(0, true, new boolean[GLFW.GLFW_GAMEPAD_BUTTON_LAST + 1], axes);
        return input;
    }

    // Ein Frame = 100 ms, mehr zählt der Knopf nicht je Frame.
    private static void frames(UiNode node, int count) {
        for (int i = 0; i < count; i++) {
            node.update(0.1);
        }
    }
}

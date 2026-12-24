package de.swfdtf.ui;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.InputManager;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Dialog- und Menüzyklus mit genau einem Tastencode ({@code #1881}). */
class SwitchScanningNavigatorTest {

    private static final int KEY = GLFW.GLFW_KEY_SPACE;

    private final ScreenManager screens = new ScreenManager();
    private final InputManager input = new InputManager();
    private final SwitchScanningNavigator navigator = new SwitchScanningNavigator(screens, KEY, 0.2);

    private void frame() {
        screens.update(0.05, input);
        navigator.update(0.05, input);
    }

    private void press() {
        input.onKey(KEY, 0, GLFW.GLFW_PRESS, 0);
        frame();
        input.onKey(KEY, 0, GLFW.GLFW_RELEASE, 0);
        frame();
    }

    private void waitFor(BooleanSupplier condition, String what) {
        for (int i = 0; i < 2000 && !condition.getAsBoolean(); i++) {
            frame();
        }
        assertTrue(condition.getAsBoolean(), what);
    }

    /** Wählt das Ziel: erst die Gruppe, dann (bei mehreren Einträgen) das Element. */
    private void activate(String label) {
        waitFor(() -> navigator.highlightedLabel().isEmpty() && navigator.highlightedGroup().contains(label),
                "Gruppe " + label);
        boolean single = navigator.highlightedGroup().size() == 1;
        press();
        if (!single) {
            waitFor(() -> navigator.highlightedLabel().equals(label), "Element " + label);
            press();
        }
        frame();
    }

    @Test
    void fullDialogueAndMenuCycleWithOneKey(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("main.vjava"), """
                define l = Character("Lena")

                label start:
                    l "Eins."
                    menu:
                        "Links":
                            l "Links gewählt."
                        "Rechts":
                            l "Rechts gewählt."
                    return
                """);
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir),
                new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build()));
        AdvDialogueScreen adv = new AdvDialogueScreen(session, screens);
        ChoiceMenuScreen choice = new ChoiceMenuScreen(session);
        PreferencesScreen preferences = new PreferencesScreen(session, screens);
        screens.registerScreen(preferences);
        session.start("start");
        screens.showScreen(adv);
        frame();
        ScriptRuntime runtime = session.getRuntime();

        // Menü öffnen und wieder schließen.
        screens.showScreen(preferences);
        frame();
        activate("Zurück");
        waitFor(() -> !preferences.isVisible(), "Menü geschlossen");
        assertFalse(preferences.isVisible());

        // Dialog bis zur Auswahl, Auswahl treffen, Dialog beenden.
        for (int i = 0; i < 4 && runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE; i++) {
            activate("Weiter");
        }
        assertEquals(ScriptRuntime.Status.WAITING_MENU, runtime.getStatus());
        screens.hideScreenImmediate(AdvDialogueScreen.SCREEN_NAME);
        screens.showScreen(choice);
        choice.syncFromRuntime(true);
        frame();
        activate("Rechts");
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
        assertEquals("Rechts gewählt.", runtime.getActiveDialogue().interpolatedText());
    }

    @Test
    void reservedKeyReachesNoScreenBinding() {
        int[] hits = {0};
        Screen screen = new Screen("s");
        screen.addKeyBinding(KEY, () -> hits[0]++);
        screens.showScreen(screen);
        press();
        assertEquals(0, hits[0]);
    }
}

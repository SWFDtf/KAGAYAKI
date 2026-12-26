package de.swfdtf.ui;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.InputManager;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Menü- und Dialogzyklus im laufenden Spiel allein mit der Weiter-Taste ({@code #1881}). */
class SwitchScanningGameTest {

    private EngineApplication app;
    private ScreenManager screens;

    private void frame() {
        app.stepOnce(0.05);
    }

    private void press() {
        InputManager input = app.getApi().getInput();
        input.onKey(GLFW.GLFW_KEY_SPACE, 0, GLFW.GLFW_PRESS, 0);
        frame();
        input.onKey(GLFW.GLFW_KEY_SPACE, 0, GLFW.GLFW_RELEASE, 0);
        frame();
    }

    private String shown() {
        Screen hint = screens.getScreen("switch_scan_hint");
        return hint == null ? "" : ((TextWidget) hint.getRoot()).getSourceText();
    }

    private void waitFor(BooleanSupplier condition, String what) {
        for (int i = 0; i < 3000 && !condition.getAsBoolean(); i++) {
            frame();
        }
        assertTrue(condition.getAsBoolean(), what + ", zuletzt angezeigt: " + shown());
    }

    /** Wählt nur nach der Anzeige: erst die Gruppe, dann das Element. */
    private void activate(String label) {
        waitFor(() -> (" · " + shown() + " · ").contains(" · " + label + " · "), label);
        boolean group = !shown().equals(label);
        press();
        if (group) {
            waitFor(() -> shown().equals(label), "Element " + label);
            press();
        }
        frame();
    }

    private boolean visible(String screen) {
        return screens.getScreen(screen).isVisible();
    }

    @Test
    void menusAndDialogueArePlayableWithOneKey(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("main.vjava"), """
                define l = Character("Lena")

                label start:
                    l "Eins."
                    menu:
                        "Links":
                            l "Links gewählt."
                        "Rechts":
                            l "Rechts gewählt."
                    l "Ende."
                    return
                """);
        EngineConfig config = EngineConfig.builder().projectDir(dir).headless(true).build();
        try (EngineApplication running = new EngineApplication(config, null, new GameRuntimeCoordinator(true))) {
            app = running;
            app.initialize();
            screens = app.getApi().requireService(ScreenManager.class);
            ScriptSession session = app.getApi().requireService(ScriptSession.class);
            session.getPreferencesState().setSwitchScanSeconds(0.2);
            frame();
            MainMenuScreen menu = (MainMenuScreen) screens.getScreen(MainMenuScreen.SCREEN_NAME);

            activate(menu.getPreferencesButton().getText());
            assertTrue(visible(PreferencesScreen.SCREEN_NAME));
            activate("Zurück");
            waitFor(() -> !visible(PreferencesScreen.SCREEN_NAME), "Einstellungen zu");

            activate(menu.getStartButton().getText());
            ScriptRuntime runtime = session.getRuntime();
            assertEquals("Eins.", runtime.getActiveDialogue().interpolatedText());
            // Der erste Druck wählt nur die Gruppe; der Dialog läuft nicht nebenher weiter.
            waitFor(() -> (" · " + shown()).contains(" · Weiter"), "Weiter angeboten");
            activate("Weiter");
            for (int i = 0; i < 3 && runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE; i++) {
                activate("Weiter");
            }
            assertEquals(ScriptRuntime.Status.WAITING_MENU, runtime.getStatus());
            frame();
            activate("Rechts");
            assertEquals("Rechts gewählt.", runtime.getActiveDialogue().interpolatedText());
            for (int i = 0; i < 6 && runtime.getStatus() == ScriptRuntime.Status.WAITING_DIALOGUE; i++) {
                activate("Weiter");
            }
            assertEquals(ScriptRuntime.Status.ENDED, runtime.getStatus());
        }
    }
}

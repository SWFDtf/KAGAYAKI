package de.swfdtf.ui;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Nur die untere Leiste ist von Haus aus sichtbar; beide Leisten sind per vJava-Variable schaltbar. */
class QuickMenuBarsTest {

    @TempDir
    Path root;

    private void assertBars(String setup, boolean bottom, boolean textbox) throws IOException {
        Files.writeString(root.resolve("script.vjava"), "label start:\n" + setup + "    \"eins\"\n");
        EngineConfig config = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME).projectDir(root)
                .headless(true).startLabel("start").build();
        EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(true));
        try {
            app.initialize();
            GameRuntimeCoordinator game = (GameRuntimeCoordinator) app.getGameHost();
            ScreenManager screens = game.getScreenManager();
            screens.hideScreenImmediate(MainMenuScreen.SCREEN_NAME);
            for (int i = 0; i < 5; i++) {
                app.getApi().getInput().beginFrame();
                game.update(0.016, app.getApi().getInput());
                app.getApi().getInput().endFrame();
            }
            assertEquals(bottom, screens.getScreen(QuickMenuScreen.SCREEN_NAME).isVisible(), "untere Leiste");
            AdvDialogueScreen adv = (AdvDialogueScreen) screens.getScreen(AdvDialogueScreen.SCREEN_NAME);
            assertEquals(textbox, adv.getQuickMenuRow().isVisible(), "Leiste im Dialogkasten");
        } finally {
            app.close();
        }
    }

    @Test
    void byDefaultOnlyTheBottomBarShows() throws IOException {
        assertBars("", true, false);
    }

    @Test
    void scriptCanSwitchBothBars() throws IOException {
        assertBars("    $ quick_menu = false\n    $ textbox_quick_menu = true\n", false, true);
    }
}

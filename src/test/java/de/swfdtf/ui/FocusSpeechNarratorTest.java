package de.swfdtf.ui;

import de.swfdtf.audio.TextToSpeechService;
import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** TTS-Audition {@code #1366}. */
@Timeout(value = 60, unit = TimeUnit.SECONDS)
class FocusSpeechNarratorTest {

    @Test
    void tabbingThroughTheMainMenuSpeaksConsistentTextForEveryButton(@TempDir Path root) throws Exception {
        Files.writeString(root.resolve("script.vjava"), "label start:\n    \"eins\"\n");
        EngineConfig config = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME).projectDir(root)
                .headless(true).build();
        try (EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(true))) {
            app.initialize();
            GameRuntimeCoordinator game = (GameRuntimeCoordinator) app.getGameHost();
            ScreenManager screens = game.getScreenManager();
            TextToSpeechService tts = game.getTtsService();
            tts.setOsCommandExecutionEnabled(false);
            tts.setEnabled(true);
            screens.update(0.016, null);
            int buttons = countButtons(screens.getScreen(MainMenuScreen.SCREEN_NAME).getRoot());
            assertTrue(buttons >= 5);

            List<String> first = tab(screens, tts, buttons);
            assertEquals(buttons, new HashSet<>(first).size(), first.toString());
            assertTrue(first.stream().allMatch(t -> t.startsWith("Schaltfläche: ") && t.length() > 14),
                    first.toString());
            assertEquals(first, tab(screens, tts, buttons), "zweiter Durchlauf liefert dieselben Texte");

            FocusSpeechNarrator narrator = new FocusSpeechNarrator(screens, tts::speak);
            narrator.audition("Eileen", "Hallo!");
            assertEquals(List.of("Eileen: Hallo!"), narrator.history());
        }
    }

    private static List<String> tab(ScreenManager screens, TextToSpeechService tts, int times) {
        tts.clearSpokenHistory();
        for (int i = 0; i < times; i++) {
            screens.dispatchKeyPressed(GLFW.GLFW_KEY_TAB, 0);
        }
        assertTrue(tts.awaitIdle(10_000));
        return tts.getSpokenHistory();
    }

    private static int countButtons(UiNode node) {
        if (!node.isVisible() || !node.isEnabled()) {
            return 0;
        }
        int count = node instanceof TextButton ? 1 : 0;
        for (UiNode child : node.getChildren()) {
            count += countButtons(child);
        }
        return count;
    }
}

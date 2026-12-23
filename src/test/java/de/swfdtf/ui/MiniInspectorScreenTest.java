package de.swfdtf.ui;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Mini-Inspector {@code #1354}. */
class MiniInspectorScreenTest {

    private static void click(ScreenManager screens, TextButton button) {
        Rect2f b = button.getBounds();
        screens.dispatchMouseDown(b.x() + 5, b.y() + 5, GLFW.GLFW_MOUSE_BUTTON_LEFT);
        screens.dispatchMouseUp(b.x() + 5, b.y() + 5, GLFW.GLFW_MOUSE_BUTTON_LEFT);
    }

    @Test
    void overlayOffersPlayPauseWatchAndHotReload() {
        ScreenManager screens = new ScreenManager();
        AtomicBoolean paused = new AtomicBoolean();
        AtomicInteger reloads = new AtomicInteger();
        Map<String, Object> variables = new HashMap<>(Map.of("punkte", 3));
        MiniInspectorScreen inspector = new MiniInspectorScreen(paused::get, paused::set,
                () -> variables, reloads::incrementAndGet);
        screens.showScreen(inspector);
        screens.update(0.016, null);

        assertEquals("punkte = 3", inspector.watchText());
        click(screens, inspector.playPauseButton());
        assertTrue(paused.get());
        assertEquals("Play", inspector.playPauseButton().getText());
        click(screens, inspector.playPauseButton());
        assertFalse(paused.get());
        click(screens, inspector.reloadButton());
        assertEquals(1, reloads.get());
        variables.put("punkte", 4);
        screens.update(0.016, null);
        assertEquals("punkte = 4", inspector.watchText());
    }

    @Test
    void minimizingTheStudioShowsAWorkingOverlayInTheGameRuntime(@TempDir Path root) throws Exception {
        Files.writeString(root.resolve("script.vjava"), "label start:\n    \"eins\"\n    \"zwei\"\n");
        EngineConfig config = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME).projectDir(root)
                .headless(true).build();
        try (EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(false))) {
            app.initialize();
            GameRuntimeCoordinator game = (GameRuntimeCoordinator) app.getGameHost();
            ScreenManager screens = game.getScreenManager();
            game.setStudioMinimized(true);
            screens.update(0.016, null);
            MiniInspectorScreen inspector = (MiniInspectorScreen) screens.getScreen(MiniInspectorScreen.SCREEN_NAME);
            assertTrue(inspector.isVisible());
            assertFalse(screens.getScreen(SafeAreaMaskScreen.SCREEN_NAME).isVisible(), "Maske nur auf Wunsch");
            assertFalse(inspector.playPauseButton().isFocusable(), "ohne Pause kein Fokus-Klau");

            click(screens, inspector.playPauseButton());
            assertTrue(game.isSimulationPaused());
            click(screens, inspector.playPauseButton());
            assertFalse(game.isSimulationPaused());

            game.getSession().getStateStore().set("punkte", 7);
            screens.update(0.016, null);
            assertTrue(inspector.watchText().contains("punkte = 7"), inspector.watchText());

            Object before = game.getSession();
            click(screens, inspector.reloadButton());
            assertNotSame(before, game.getSession(), "Hot-Reload baut die Sitzung neu auf");

            click(screens, inspector.playPauseButton());
            game.setStudioMinimized(false);
            assertFalse(game.isSimulationPaused(), "Wiederherstellen hebt die Pause auf");
        }
    }
}

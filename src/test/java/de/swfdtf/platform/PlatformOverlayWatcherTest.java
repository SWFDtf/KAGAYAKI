package de.swfdtf.platform;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.graphics.MovieSprite;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.VideoPlayer;
import de.swfdtf.ui.AdvDialogueScreen;
import de.swfdtf.ui.GameRuntimeCoordinator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Integrationstest für {@code #5497}: Mock-{@code steam_api64} (native Bibliothek) meldet das Overlay, die echte
 * Engine mit {@link GameRuntimeCoordinator} hält Auto-Modus und Video an.
 */
class PlatformOverlayWatcherTest {

    @Test
    void openSteamOverlayPausesAutoModeAndVideo(@TempDir Path dir) throws Exception {
        assumeTrue(NativeMockLibrary.available(), "kein C-Compiler / FFM");
        Path lib = NativeMockLibrary.compile(dir, "steam_api_mock", SteamMockSource.C);
        Path project = Files.createDirectories(dir.resolve("project"));
        ProjectDescriptor.save(project, new ProjectDescriptor());
        StringBuilder script = new StringBuilder("label start:\n");
        for (int i = 1; i <= 9; i++) {
            script.append("    \"Zeile ").append(i).append("\"\n");
        }
        Files.writeString(project.resolve("main.vjava"), script, StandardCharsets.UTF_8);
        EngineConfig config = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME)
                .projectDir(project).headless(true).build();

        GameRuntimeCoordinator game = new GameRuntimeCoordinator(false);
        try (EngineApplication app = new EngineApplication(config, null, game);
             SteamStorefrontProvider steam = SteamStorefrontProvider.load(lib.toString())) {
            app.initialize();
            assertTrue(PlatformOverlayWatcher.attachSteam(app, steam));
            game.getSession().start("start");
            run(app, 0.5);
            AdvDialogueScreen adv = game.getAdvScreen();
            adv.setAutoActive(true);
            MovieSprite movie = new MovieSprite("cutscene", new VideoPlayer(false));
            movie.play(new VideoPlayer.ProceduralTestFrameSource(64, 36, 30.0));
            app.getSceneGraph().addNode(SceneGraph.LAYER_MASTER, movie);

            String first = line(game);
            run(app, 8.0);
            String beforeOverlay = line(game);
            assertNotEquals(first, beforeOverlay, "Kontrolle: Auto-Modus schaltet ohne Overlay weiter");

            NativeMockLibrary.callVoid(lib, "Mock_FireOverlay", 1);
            run(app, 0.1);
            String atOpen = line(game);
            run(app, 12.0);
            assertEquals(atOpen, line(game), "Auto-Modus ist bei offenem Overlay angehalten");
            assertTrue(adv.isAutoActive(), "Auto bleibt eingeschaltet");
            assertTrue(movie.getVideoPlayer().isPaused());

            NativeMockLibrary.callVoid(lib, "Mock_FireOverlay", 0);
            run(app, 0.1);
            assertTrue(movie.getVideoPlayer().isPlaying());
            run(app, 8.0);
            assertNotEquals(atOpen, line(game), "Auto-Modus läuft nach dem Schließen weiter");
        }
    }

    private static String line(GameRuntimeCoordinator game) {
        return String.valueOf(game.getSession().getRuntime().getActiveDialogue().interpolatedText());
    }

    private static void run(EngineApplication app, double seconds) {
        for (int i = 0; i < Math.round(seconds * 60); i++) {
            app.stepOnce(1.0 / 60.0);
        }
    }
}

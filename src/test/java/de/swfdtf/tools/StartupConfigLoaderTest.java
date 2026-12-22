package de.swfdtf.tools;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.core.StartupConfig;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt: {@code startup}-Block in {@code main.vjava} ändert Titel, Hintergrund und Mindestdauer ({@code #5621d}). */
class StartupConfigLoaderTest {

    private static final String BLOCK = """
            startup:
                title = "Schneewittchen"
                subtitle = "Ein Märchen"
                logo = "assets/logo.png"
                background = "#203040"
                min_duration = 2.5
                progress_bar = false
                skip_key = enter

            """;

    private static final String LABEL = """
            label start:
                pause 0.1
            """;

    @Test
    void startupBlockInMainScriptChangesTitleBackgroundAndMinimumDuration(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), BLOCK + LABEL);
        StartupConfig defaults = StartupConfigLoader.defaultsFor(false, "Projekt");

        StartupConfig loaded = StartupConfigLoader.load(defaults, dir, null);

        assertEquals("Projekt", defaults.title());
        assertEquals("Schneewittchen", loaded.title());
        assertEquals("#203040", loaded.background());
        assertEquals(2.5, loaded.minDurationSeconds());
        assertEquals(StartupConfig.DEFAULT_MIN_DURATION_SECONDS, defaults.minDurationSeconds());
        assertFalse(loaded.progressBar());
        assertEquals("Ein Märchen", loaded.subtitle());
        assertEquals("assets/logo.png", loaded.logo());

        // Die geladenen Werte erreichen auch den gezeichneten Frame.
        StartupScreen screen = new StartupScreen(loaded, () -> false, false);
        StartupScreen.StartupFrame frame = screen.frame(1080.0f);
        assertEquals("Schneewittchen", frame.title());
        assertEquals("#203040", frame.backgroundColorHex());
        assertFalse(frame.showProgress());
    }

    @Test
    void missingMainScriptKeepsDefaults(@TempDir Path dir) throws IOException {
        StartupConfig defaults = StartupConfigLoader.defaultsFor(true, null);
        assertEquals(defaults, StartupConfigLoader.load(defaults, dir, null));
        assertEquals("KAGAYAKI", defaults.title());
    }

    @Test
    void startupBlockParsesIntoConfigValuesWithoutAffectingOtherBlocks() {
        String source = "config:\n    title = \"X\"\n\n" + BLOCK + LABEL;
        var ast = VJavaParser.parse(Path.of("main.vjava"), source);
        assertEquals("X", ast.configValues().get("title"));
        assertEquals("Schneewittchen", ast.configValues().get("startup.title"));
        assertEquals("2.5", ast.configValues().get("startup.min_duration"));
        assertEquals(1, ast.labels().size());
    }

    @Test
    void installSetsOverlayFromScriptAndRespectsEnabledFlag(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), BLOCK + LABEL);
        EngineConfig config = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME).projectDir(dir)
                .headless(false).build();
        try (EngineApplication app = new EngineApplication(config)) {
            var screen = StartupConfigLoader.install(app, config);
            assertTrue(screen.isPresent());
            assertEquals(2.5, screen.get().config().minDurationSeconds());
            assertEquals(screen.get(), app.getStartupOverlay());
        }

        Files.writeString(dir.resolve("main.vjava"), "startup:\n    enabled = false\n\n" + LABEL);
        try (EngineApplication app = new EngineApplication(config)) {
            assertTrue(StartupConfigLoader.install(app, config).isEmpty());
        }

        EngineConfig headless = config.toBuilder().headless(true).build();
        try (EngineApplication app = new EngineApplication(headless)) {
            assertTrue(StartupConfigLoader.install(app, headless).isEmpty());
        }
    }

    @Test
    void brokenStartupBlockFallsBackToDefaults(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), "startup:\n    min_duration = viel\n\n" + LABEL);
        EngineConfig config = EngineConfig.builder().engineMode(EngineMode.STANDALONE_GAME).projectDir(dir)
                .headless(false).build();
        try (EngineApplication app = new EngineApplication(config)) {
            var screen = StartupConfigLoader.install(app, config);
            assertTrue(screen.isPresent());
            assertEquals(StartupConfig.DEFAULT_MIN_DURATION_SECONDS, screen.get().config().minDurationSeconds());
        }
    }
}

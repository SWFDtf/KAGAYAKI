package de.swfdtf.gpu;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.ui.Fixed;
import de.swfdtf.ui.Frame;
import de.swfdtf.ui.GameRuntimeCoordinator;
import de.swfdtf.ui.MainMenuScreen;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.ScreenManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** GL-Beleg zu den Höhen-Schatten ({@code #1994}). */
class Ch05A12ElevationGpuTest {

    private static final int W = 1920;

    @Test
    void higherLevelsCastWiderAndSofterShadows(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    return\n");
        EngineConfig config = EngineConfig.builder().projectDir(dir).engineMode(EngineMode.STANDALONE_GAME)
                .headless(false).smokeTest(false).build();
        try (EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(true))) {
            app.initialize();
            ScreenManager screens = app.getApi().requireService(ScreenManager.class);
            screens.hideScreenImmediate(MainMenuScreen.SCREEN_NAME);
            Fixed root = new Fixed();
            root.setBackgroundColorHex("#ffffff");
            for (int level = 1; level <= 5; level++) {
                Frame card = new Frame();
                card.setBackgroundColorHex("#ffffff");
                card.setElevation(level);
                root.addChildAt(card, 100.0f + (level - 1) * 340.0f, 440.0f, 200.0f, 200.0f);
            }
            Screen screen = new Screen("schatten", 5000, false);
            screen.setRoot(root);
            screens.showScreen(screen);
            app.stepOnce(1.0 / 60);
            app.stepOnce(1.0 / 60);
            byte[] rgba = ((RenderPipeline2D) app.getActivePipeline()).getOffscreenFramebuffer().readPixelsRgba();

            int lastWidth = 0;
            int lastSteepest = 256;
            int firstSteepest = 0;
            for (int level = 1; level <= 5; level++) {
                int edge = 100 + (level - 1) * 340;
                int width = 0;
                int steepest = 0;
                for (int d = 1; d <= 60; d++) {
                    int here = red(rgba, edge - d);
                    width += here < 253 ? 1 : 0;
                    steepest = Math.max(steepest, Math.abs(red(rgba, edge - d - 2) - here));
                }
                assertTrue(width > lastWidth, "Stufe " + level + " breiter: " + width + " > " + lastWidth);
                firstSteepest = level == 1 ? steepest : firstSteepest;
                assertTrue(steepest <= lastSteepest,
                        "Stufe " + level + " weicher: " + steepest + " <= " + lastSteepest);
                lastWidth = width;
                lastSteepest = steepest;
            }
            assertTrue(lastSteepest < firstSteepest, lastSteepest + " < " + firstSteepest);
        }
    }

    private static int red(byte[] rgba, int x) {
        return rgba[(540 * W + x) * 4] & 255;
    }
}

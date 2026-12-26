package de.swfdtf.gpu;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.tools.StudioWindowController;
import de.swfdtf.ui.AdvDialogueScreen;
import de.swfdtf.ui.GameRuntimeCoordinator;
import de.swfdtf.ui.MainMenuScreen;
import de.swfdtf.ui.PhotoModeHudScreen;
import de.swfdtf.ui.ScreenManager;
import de.swfdtf.ui.StudioThemePipetteTool;
import de.swfdtf.ui.TelemetryCornerHud;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextInput;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.UiNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** GL-Belege zu Kapitel 5, Teil A10 ({@code #1963}, {@code #1965}, {@code #1973}). */
class Ch05A10HudGpuTest {

    private static final int W = 1920;

    private static EngineApplication game(Path dir, EngineMode mode) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), """
                define l = Character("Lena")

                label start:
                    l "Eins."
                    return
                """);
        EngineConfig config = EngineConfig.builder().projectDir(dir).engineMode(mode).headless(false).smokeTest(false)
                .build();
        EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(true));
        app.initialize();
        frames(app, 3);
        return app;
    }

    private static void frames(EngineApplication app, int count) {
        for (int i = 0; i < count; i++) {
            app.stepOnce(1.0 / 60);
        }
    }

    private static void press(EngineApplication app, int key) {
        app.getApi().getInput().onKey(key, 0, GLFW.GLFW_PRESS, 0);
        frames(app, 1);
        app.getApi().getInput().onKey(key, 0, GLFW.GLFW_RELEASE, 0);
        frames(app, 1);
    }

    private static void play(EngineApplication app) {
        app.getApi().requireService(ScreenManager.class).hideScreenImmediate(MainMenuScreen.SCREEN_NAME);
        app.getApi().requireService(ScriptSession.class).start("start");
        frames(app, 30);
    }

    private static int[] pixel(ByteBuffer rgba, int x, int y) {
        int at = (y * W + x) * 4;
        return new int[] {rgba.get(at) & 255, rgba.get(at + 1) & 255, rgba.get(at + 2) & 255};
    }

    @Test
    void photoSnapshotKeepsFrameAndStickerButNoUi(@TempDir Path dir) throws IOException {
        try (EngineApplication app = game(dir, EngineMode.STANDALONE_GAME)) {
            play(app);
            ScreenManager screens = app.getApi().requireService(ScreenManager.class);
            assertTrue(screens.getScreen(AdvDialogueScreen.SCREEN_NAME).isVisible(), "Oberfläche ist da");
            press(app, GLFW.GLFW_KEY_F8);
            PhotoModeHudScreen photo = app.getApi().requireService(PhotoModeHudScreen.class);
            assertTrue(photo.isVisible());
            photo.setBorder(PhotoModeHudScreen.Border.PASSEPARTOUT);
            photo.addSticker(500, 300);
            press(app, GLFW.GLFW_KEY_ENTER);

            Path file = dir.resolve("saves/photos/photo_1.png");
            assertTrue(Files.exists(file), "Schnappschuss gespeichert");
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer w = stack.mallocInt(1);
                IntBuffer h = stack.mallocInt(1);
                ByteBuffer image = STBImage.stbi_load(file.toString(), w, h, stack.mallocInt(1), 4);
                assertNotNull(image);
                assertEquals(W, w.get(0));
                assertEquals(1080, h.get(0));
                int[] scene = pixel(image, 960, 540);
                assertArrayEquals(new int[] {255, 255, 255}, pixel(image, 10, 540), "Rahmen");
                assertArrayEquals(new int[] {255, 255, 255}, pixel(image, 960, 1070), "Rahmen unten");
                assertArrayEquals(new int[] {0x38, 0x8b, 0xfd}, pixel(image, 425, 265), "Sticker");
                // Textbox, Foto-Leiste und Gitterlinien fehlen: überall die Szene.
                for (int[] at : new int[][] {{960, 900}, {400, 1020}, {1000, 1020}, {640, 540}, {960, 360}}) {
                    assertArrayEquals(scene, pixel(image, at[0], at[1]), "UI bei " + at[0] + "," + at[1]);
                }
                STBImage.stbi_image_free(image);
            }
        }
    }

    @Test
    void studioPipetteShowsWcagStatusForTheClickedPixel(@TempDir Path dir) throws IOException {
        try (EngineApplication app = game(dir, EngineMode.STUDIO_DUAL_WINDOW)) {
            StudioWindowController studio = app.getApi().requireService(StudioWindowController.class);
            ScreenManager screens = app.getApi().requireService(ScreenManager.class);
            play(app);
            UiNode panel = studio.uiStylePanel().node();
            TextButton pick = (TextButton) panel.getChildren().stream()
                    .filter(n -> n instanceof TextButton b && b.getText().startsWith("Pipette")).findFirst()
                    .orElseThrow();
            TextInput color = (TextInput) panel.getChildren().get(panel.getChildren().indexOf(pick) - 1);
            TextWidget status = (TextWidget) panel.getChildren().get(panel.getChildren().indexOf(pick) + 1);
            StudioThemePipetteTool tool = app.getApi().requireService(StudioThemePipetteTool.class);

            for (String[] expected : new String[][] {{"#ffffff", "AA Pass · AAA Pass"},
                {"#333333", "AA Fail · AAA Fail"}, {"#808080", "AA Pass · AAA Fail"}}) {
                color.setText(expected[0]);
                pick.click();
                assertTrue(tool.isVisible());
                screens.dispatchMouseDown(1700, 100, 0);
                frames(app, 1);
                assertFalse(tool.isVisible());
                assertTrue(status.getSourceText().endsWith(expected[1]),
                        expected[0] + " → " + status.getSourceText());
            }
        }
    }

    @Test
    void telemetryHudDrawsWithoutAllocating(@TempDir Path dir) throws IOException {
        try (EngineApplication app = game(dir, EngineMode.STANDALONE_GAME)) {
            press(app, GLFW.GLFW_KEY_F10);
            ScreenManager screens = app.getApi().requireService(ScreenManager.class);
            TelemetryCornerHud hud = (TelemetryCornerHud) screens.getScreen(TelemetryCornerHud.SCREEN_NAME);
            assertTrue(hud.isVisible());
            RenderPipeline2D pipeline = (RenderPipeline2D) app.getActivePipeline();
            pipeline.beginFrame(W, 1080);
            for (int i = 0; i < 20_000; i++) {
                hud.draw(pipeline);
            }
            com.sun.management.ThreadMXBean threads =
                    (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
            long id = Thread.currentThread().threadId();
            long bytes = threads.getThreadAllocatedBytes(id);
            for (int i = 0; i < 1_000; i++) {
                hud.draw(pipeline);
            }
            long allocated = threads.getThreadAllocatedBytes(id) - bytes;
            List<Long> nanos = new ArrayList<>();
            for (int i = 0; i < 200; i++) {
                long start = System.nanoTime();
                hud.draw(pipeline);
                nanos.add(System.nanoTime() - start);
            }
            nanos.sort(null);
            System.out.println("TelemetryCornerHud: " + allocated + " B / 1000 Frames, CPU-Median "
                    + nanos.get(100) / 1e6 + " ms (Software-GL)");
            // Die Messung selbst fordert einmalig ein paar Bytes an.
            assertTrue(allocated < 1_000, allocated + " B in 1000 Frames");
            byte[] shot = pipeline.getOffscreenFramebuffer().readPixelsRgba();
            int light = 0;
            for (int y = 12; y < 104; y++) {
                for (int x = W - 212; x < W - 12; x++) {
                    light += (shot[(y * W + x) * 4] & 255) > 200 ? 1 : 0;
                }
            }
            assertTrue(light > 200, "Ziffern sichtbar: " + light);
            pipeline.endFrame();
        }
    }
}

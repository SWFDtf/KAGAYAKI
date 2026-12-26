package de.swfdtf.gpu;

import com.google.gson.JsonParser;
import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.ui.CrashRecoveryPromptScreen;
import de.swfdtf.ui.GameRuntimeCoordinator;
import de.swfdtf.ui.InGameBugReportModal;
import de.swfdtf.ui.MainMenuScreen;
import de.swfdtf.ui.ScreenManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipFile;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** GL-Belege zu Kapitel 5, Teil A11 ({@code #1981}, {@code #1985}, {@code #1986}). */
class Ch05A11MenusGpuTest {

    private static final int W = 1920;

    private static EngineApplication game(Path dir, EngineMode mode, String extra) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), extra + """

                define l = Character("Lena")

                label start:
                    $ flag = 7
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

    private static void play(EngineApplication app) {
        app.getApi().requireService(ScreenManager.class).hideScreenImmediate(MainMenuScreen.SCREEN_NAME);
        app.getApi().requireService(ScriptSession.class).start("start");
        frames(app, 30);
    }

    private static byte[] shot(EngineApplication app) {
        return ((RenderPipeline2D) app.getActivePipeline()).getOffscreenFramebuffer().readPixelsRgba();
    }

    private static int[] pixel(byte[] rgba, int x, int y) {
        int at = (y * W + x) * 4;
        return new int[] {rgba[at] & 255, rgba[at + 1] & 255, rgba[at + 2] & 255};
    }

    @Test
    void bugReportZipHoldsStateAndTheBlackedOutScreenshot(@TempDir Path dir) throws IOException {
        try (EngineApplication app = game(dir, EngineMode.STANDALONE_GAME, "")) {
            play(app);
            byte[] before = shot(app);
            app.getApi().getInput().onKey(GLFW.GLFW_KEY_F12, 0, GLFW.GLFW_PRESS, 0);
            frames(app, 1);
            app.getApi().getInput().onKey(GLFW.GLFW_KEY_F12, 0, GLFW.GLFW_RELEASE, 0);
            frames(app, 3);
            ScreenManager screens = app.getApi().requireService(ScreenManager.class);
            InGameBugReportModal modal =
                    (InGameBugReportModal) screens.getScreen(InGameBugReportModal.SCREEN_NAME);
            assertTrue(modal.isVisible());
            modal.comment().setText("Text hängt");
            // Pinsel: ein Strich über die Vorschau (Bild bei 120/120, Maßstab 0,625), quer durch die Textbox.
            screens.dispatchMouseDown(120 + 200 * 0.625f, 120 + 900 * 0.625f, 0);
            screens.dispatchMouseMove(120 + 800 * 0.625f, 120 + 900 * 0.625f);
            screens.dispatchMouseUp(120 + 800 * 0.625f, 120 + 900 * 0.625f, 0);
            Path file = modal.saveReport();

            try (ZipFile zip = new ZipFile(file.toFile()); MemoryStack stack = MemoryStack.stackPush()) {
                var report = JsonParser.parseString(new String(zip.getInputStream(zip.getEntry("report.json"))
                        .readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
                assertEquals("Lena: Eins.", report.get("dialogue").getAsString());
                assertEquals("Text hängt", report.get("comment").getAsString());
                var state = JsonParser.parseString(new String(zip.getInputStream(zip.getEntry("state.json"))
                        .readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
                assertEquals(7, state.get("flag").getAsInt());
                byte[] png = zip.getInputStream(zip.getEntry("screenshot.png")).readAllBytes();
                ByteBuffer raw = org.lwjgl.system.MemoryUtil.memAlloc(png.length).put(png).flip();
                IntBuffer w = stack.mallocInt(1);
                IntBuffer h = stack.mallocInt(1);
                ByteBuffer image = STBImage.stbi_load_from_memory(raw, w, h, stack.mallocInt(1), 4);
                org.lwjgl.system.MemoryUtil.memFree(raw);
                assertNotNull(image);
                assertEquals(W, w.get(0));
                assertEquals(1080, h.get(0));
                byte[] decoded = new byte[W * 1080 * 4];
                image.duplicate().get(decoded);
                STBImage.stbi_image_free(image);
                for (int x = 200; x <= 800; x += 50) {
                    assertArrayEquals(new int[] {0, 0, 0}, pixel(decoded, x, 900), "geschwärzt bei " + x);
                }
                assertArrayEquals(pixel(before, 1500, 900), pixel(decoded, 1500, 900), "daneben das Spielbild");
                assertArrayEquals(pixel(before, 960, 300), pixel(decoded, 960, 300));
            }
        }
    }

    @Test
    void recoveryPromptDrawsItselfWithABrokenSkin(@TempDir Path dir) throws IOException {
        Files.createDirectories(dir.resolve("assets/fonts"));
        Files.writeString(dir.resolve("assets/fonts/default.ttf"), "kein Font");
        Files.createDirectories(dir.resolve("saves"));
        Files.writeString(dir.resolve("saves/" + CrashRecoveryPromptScreen.MARKER), "");
        try (EngineApplication app = game(dir, EngineMode.STANDALONE_GAME, """
                screen kaputt():
                    flexbox:
                        direction seitwaerts
                        text "x"
                """)) {
            byte[] image = shot(app);
            assertArrayEquals(new int[] {0x10, 0x14, 0x18}, pixel(image, 100, 100), "eigener Hintergrund");
            assertArrayEquals(new int[] {0x37, 0x41, 0x51}, pixel(image, 1250, 620), "Knopf");
            int light = 0;
            for (int y = 440; y < 480; y++) {
                for (int x = 684; x < 980; x++) {
                    light += pixel(image, x, y)[0] > 180 ? 1 : 0;
                }
            }
            assertTrue(light > 100, "Beschriftung in Bitmap-Schrift: " + light);
        }
    }

    @Test
    void studioPreviewBlursTheGameImage(@TempDir Path dir) throws IOException {
        try (EngineApplication app = game(dir, EngineMode.STUDIO_DUAL_WINDOW, "")) {
            play(app);
            byte[] sharp = shot(app);
            app.getApi().setProperty("studio.previewFilter", "BLUR");
            frames(app, 2);
            byte[] blurred = shot(app);
            assertTrue(edges(blurred) < edges(sharp) / 2, edges(sharp) + " → " + edges(blurred));
            app.getApi().setProperty("studio.previewFilter", "MONOCHROME");
            frames(app, 2);
            assertEquals("GRAYSCALE", ((RenderPipeline2D) app.getActivePipeline()).getColorBlindnessFilter()
                    .getMode().name());
        }
    }

    // Summe der Helligkeitssprünge zwischen Nachbarn im unteren Drittel (Textbox).
    private static long edges(byte[] image) {
        long sum = 0;
        for (int y = 760; y < 1060; y++) {
            for (int x = 1; x < W; x++) {
                sum += Math.abs(pixel(image, x, y)[1] - pixel(image, x - 1, y)[1]);
            }
        }
        return sum;
    }
}

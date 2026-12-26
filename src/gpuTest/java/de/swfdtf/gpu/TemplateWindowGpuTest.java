package de.swfdtf.gpu;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.graphics.GlfwWindow;
import de.swfdtf.graphics.RenderMode;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.tools.PngImageCodec;
import de.swfdtf.tools.ProjectTemplateGenerator;
import de.swfdtf.ui.GameRuntimeCoordinator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Erzeugte Vorlagen im echten Fenster: Hintergründe füllen das Bild, 3D-Vorlagen sind nicht schwarz. */
class TemplateWindowGpuTest {

    private static final int[] CLEAR = {13, 14, 21};
    private static final int[] SOLID = {192, 32, 32};
    private static final float[][] CORNERS = {{0.002f, 0.004f}, {0.998f, 0.004f}, {0.002f, 0.996f}, {0.998f, 0.996f}};

    /** Fensterbild (Zeile 0 oben) samt Bildbereich innerhalb der schwarzen Balken. */
    private record Shot(int width, ByteBuffer pixels, int height, Rect2f view) {
        /** Farbe an einer Stelle des Bildbereichs, Angaben als Anteil von Breite und Höhe. */
        int[] at(float u, float v) {
            int x = (int) (view.x() + u * (view.width() - 1));
            int y = (int) (view.y() + v * (view.height() - 1));
            int offset = ((height - 1 - y) * width + x) * 4;
            return new int[] {pixels.get(offset) & 255, pixels.get(offset + 1) & 255, pixels.get(offset + 2) & 255};
        }

        /** Anteil der Messpunkte, an denen etwas anderes als die Löschfarbe zu sehen ist. */
        double drawn() {
            int hits = 0;
            for (int y = 0; y < 20; y++) {
                for (int x = 0; x < 20; x++) {
                    if (!near(CLEAR, at((x + 0.5f) / 20, (y + 0.5f) / 20))) {
                        hits++;
                    }
                }
            }
            return hits / 400.0;
        }
    }

    @ParameterizedTest
    @EnumSource(value = ProjectTemplateGenerator.TemplateType.class,
            names = {"MINIMAL", "STARTER", "FULL_DEMO", "ACTION_ADVENTURE_2D", "SANDBOX_2D_LAB"})
    void backgroundFillsEveryCornerInWideAndSquareWindow(ProjectTemplateGenerator.TemplateType type,
            @TempDir Path project) throws Exception {
        ProjectTemplateGenerator.generate(project, "Probe", "2D", type);
        // Einfarbig in der Größe der Vorlagenbilder: so zählt nur, wohin der Hintergrund gezeichnet wird.
        try (Stream<Path> files = Files.list(project.resolve("assets/images/bg"))) {
            files.toList().forEach(file -> solid(file, 640, 360));
        }
        try (EngineApplication app = start(project)) {
            GameplayDriver.start(app).getPreferencesState().setMasterVolume(0.0f);
            for (int[] size : new int[][] {{1280, 720}, {900, 900}, {1600, 600}}) {
                Shot shot = shoot(app, size[0], size[1]);
                for (float[] corner : CORNERS) {
                    int[] actual = shot.at(corner[0], corner[1]);
                    assertTrue(near(SOLID, actual), type + " " + Arrays.toString(size) + " Ecke "
                            + Arrays.toString(corner) + ": " + Arrays.toString(actual));
                }
            }
        }
    }

    @ParameterizedTest
    @EnumSource(value = ProjectTemplateGenerator.TemplateType.class,
            names = {"HYBRID_3D_EXPLORATION", "HYBRID_3D_MYSTERY"})
    void threeDTemplatesShowStageAndSwitchToTheBackdrop(ProjectTemplateGenerator.TemplateType type,
            @TempDir Path project) throws Exception {
        ProjectTemplateGenerator.generate(project, "Probe", "2D", type);
        try (EngineApplication app = start(project)) {
            ScriptSession session = GameplayDriver.start(app);
            session.getPreferencesState().setMasterVolume(0.0f);
            assertEquals(RenderMode.MODE_3D, app.getActivePipeline().getMode());
            Shot stage = shoot(app, 1280, 720);
            assertTrue(stage.drawn() > 0.95, "3D-Bühne füllt das Bild: " + stage.drawn());

            session.advance();
            assertEquals(ScriptRuntime.Status.WAITING_MENU, session.getRuntime().getStatus());
            session.choose(1);
            Shot flat = shoot(app, 1280, 720);
            assertFalse(session.getRuntime().getStage3d().active(), "2D-Ansicht blendet die Bühne aus");
            byte[] png = Files.readAllBytes(project.resolve("assets/images/bg/bg_hall_2d.png"));
            PngImageCodec.Image image = PngImageCodec.decode(png);
            int[] actual = flat.at(0.9f, 0.2f);
            assertTrue(near(source(image, 0.9f, 0.2f), actual), "2D-Hintergrund: " + Arrays.toString(actual));
        }
    }

    @Test
    void switchingTheModeKeepsPipelineAndStage(@TempDir Path project) throws Exception {
        ProjectTemplateGenerator.generate(project, "Probe", "2D",
                ProjectTemplateGenerator.TemplateType.HYBRID_3D_EXPLORATION);
        try (EngineApplication app = start(project)) {
            GameplayDriver.start(app).getPreferencesState().setMasterVolume(0.0f);
            Object pipeline = app.getActivePipeline();
            for (RenderMode mode : new RenderMode[] {RenderMode.MODE_2D, RenderMode.MODE_3D}) {
                app.switchRenderPipeline(mode);
                assertSame(pipeline, app.getActivePipeline());
                assertEquals(mode, app.getActivePipeline().getMode());
                assertTrue(shoot(app, 1280, 720).drawn() > 0.95, "Bühne nach Wechsel auf " + mode);
            }
        }
    }

    private static EngineApplication start(Path project) {
        EngineApplication app = new EngineApplication(EngineConfig.builder()
                .engineMode(EngineMode.STANDALONE_GAME)
                .projectDir(project)
                .headless(false)
                .smokeTest(false)
                .build(), null, new GameRuntimeCoordinator(false));
        app.initialize();
        return app;
    }

    private static Shot shoot(EngineApplication app, int windowWidth, int windowHeight) throws IOException {
        GlfwWindow window = app.getWindowManager().getGameWindow();
        GLFW.glfwSetWindowSize(window.getHandle(), windowWidth, windowHeight);
        for (int frame = 0; frame < 120; frame++) {
            app.stepOnce(1.0 / 60.0);
        }
        int width = window.getFramebufferWidth();
        int height = window.getFramebufferHeight();
        RenderPipeline2D pipeline = (RenderPipeline2D) app.getActivePipeline();
        pipeline.beginFrame(width, height);
        pipeline.renderSceneGraph(app.getSceneGraph());
        app.getGameHost().renderUi(2.0);
        pipeline.endFrame();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        ByteBuffer pixels = BufferUtils.createByteBuffer(width * height * 4);
        GL11.glReadPixels(0, 0, width, height, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
        assertEquals(GL11.GL_NO_ERROR, GL11.glGetError());
        return new Shot(width, pixels, height, pipeline.getLastLetterboxViewport());
    }

    private static void solid(Path file, int width, int height) {
        byte[] rgba = new byte[width * height * 4];
        for (int i = 0; i < rgba.length; i += 4) {
            rgba[i] = (byte) SOLID[0];
            rgba[i + 1] = (byte) SOLID[1];
            rgba[i + 2] = (byte) SOLID[2];
            rgba[i + 3] = -1;
        }
        TextureManager.writePng(file, width, height, rgba);
    }

    private static int[] source(PngImageCodec.Image image, float u, float v) {
        int x = (int) (u * (image.width() - 1));
        int y = (int) (v * (image.height() - 1));
        int offset = (y * image.width() + x) * 4;
        byte[] rgba = image.rgba();
        return new int[] {rgba[offset] & 255, rgba[offset + 1] & 255, rgba[offset + 2] & 255};
    }

    private static boolean near(int[] expected, int[] actual) {
        return Math.abs(expected[0] - actual[0]) <= 4 && Math.abs(expected[1] - actual[1]) <= 4
                && Math.abs(expected[2] - actual[2]) <= 4;
    }
}

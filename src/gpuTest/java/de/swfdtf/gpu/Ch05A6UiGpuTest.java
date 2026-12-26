package de.swfdtf.gpu;

import de.swfdtf.core.EngineApplication;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.core.EngineMode;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.GlUiDrawBackend;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SvgIconCache;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.graphics.UiDrawListCompiler;
import de.swfdtf.graphics.UiDrawListCompiler.Item;
import de.swfdtf.graphics.UiDrawListCompiler.Kind;
import de.swfdtf.graphics.UiDrawListCompiler.Scissor;
import de.swfdtf.ui.GameRuntimeCoordinator;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.UiNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** GPU-Belege zu DrawList-Backend ({@code #1831}), SVG-Icons ({@code #1885}) und Overdraw-Heatmap ({@code #1887}). */
class Ch05A6UiGpuTest {

    private static int texture(int r, int g, int b) {
        int id = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, id);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        ByteBuffer pixel = BufferUtils.createByteBuffer(4).put(new byte[] {(byte) r, (byte) g, (byte) b, -1}).flip();
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, 1, 1, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixel);
        return id;
    }

    /** 500 Elemente aus zwei Atlanten, ein Teil beschnitten: höchstens 8 Multi-Draws, jedes Element erscheint. */
    @Test
    void fiveHundredItemsDrawWithAtMostEightGlCalls() {
        try (GlTestContext gl = GlTestContext.create(250, 200)) {
            int[] textures = {texture(255, 255, 255), texture(0, 255, 0)};
            Scissor clip = new Scissor(0, 0, 250, 100);
            List<Item> items = new ArrayList<>();
            for (int i = 0; i < 500; i++) {
                int y = i / 25 * 10;
                items.add(Item.rect(Kind.values()[i % 3], y < 100 ? 1 : 0, y < 100 ? clip : null, i % 2,
                        i % 25 * 10, y, 8, 8, 1, 1, 1, 1));
            }
            Collections.shuffle(items, new Random(3));
            UiDrawListCompiler compiler = new UiDrawListCompiler();
            UiDrawListCompiler.DrawList list = compiler.compile(items);
            assertTrue(list.drawCalls() <= 8, "Draw-Calls " + list.drawCalls());
            try (GlUiDrawBackend backend = new GlUiDrawBackend(atlas -> textures[atlas])) {
                GL11.glViewport(0, 0, 250, 200);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                backend.upload(list, 250, 200);
                compiler.submit(list, backend);
                gl.assertNoGlError();
                ByteBuffer pixel = BufferUtils.createByteBuffer(4);
                for (int i = 0; i < 500; i++) {
                    GL11.glReadPixels(i % 25 * 10 + 4, i / 25 * 10 + 4, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE,
                            pixel);
                    assertEquals(i % 2 == 0 ? 255 : 0, pixel.get(0) & 255, "Element " + i);
                    assertEquals(255, pixel.get(1) & 255, "Element " + i);
                }
            }
        }
    }

    /** Kreis bei 250 % UI-Zoom durch die echte Pipeline: jede Bildschirmzelle trifft die analytische Deckung. */
    @Test
    void svgIconStaysSharpAt250PercentZoom(@TempDir Path project) throws IOException {
        Files.writeString(project.resolve("dot.svg"), "<svg viewBox=\"0 0 24 24\">"
                + "<path d=\"M2 12 A10 10 0 0 1 22 12 A10 10 0 0 1 2 12 Z\"/></svg>");
        try (GlTestContext gl = GlTestContext.create(300, 300);
                SvgIconCache cache = new SvgIconCache(project)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.setPixelDensity(2.5f);
            pipeline.init(120, 120);
            var region = cache.region("dot.svg", 48, 2.5f, 0xFFFFFF);
            assertEquals(120, region.width());
            pipeline.setClearColor(0, 0, 0, 1);
            pipeline.beginFrame(300, 300);
            pipeline.drawTexturedQuad(cache.textureId(), 20, 20, 48, 48, region.uvRect(), 1.0f);
            byte[] shot = pipeline.getOffscreenFramebuffer().readPixelsRgba();
            double worst = 0;
            for (int y = 0; y < 120; y++) {
                for (int x = 0; x < 120; x++) {
                    double distance = Math.hypot(x + 0.5 - 60, y + 0.5 - 60);
                    double expected = Math.clamp(50.5 - distance, 0.0, 1.0);
                    double actual = (shot[((y + 50) * 300 + x + 50) * 4] & 255) / 255.0;
                    worst = Math.max(worst, Math.abs(expected - actual));
                }
            }
            // Eine hochskalierte 48-px-Bitmap weicht an der Kante um mehr als 0,4 ab.
            assertTrue(worst < 0.2, "größte Abweichung " + worst);
            gl.assertNoGlError();
            pipeline.dispose();
        }
    }

    /** F3 im laufenden Spiel: verdeckte Panels färben sich je Überzeichnung von Blau bis Rot. */
    @Test
    void debugKeyShowsOverdrawHeatmapInRunningGame(@TempDir Path temp) throws Exception {
        EngineConfig config = EngineConfig.builder()
                .engineMode(EngineMode.STUDIO_DUAL_WINDOW)
                .projectDir(GameplayDriver.copyDemo(temp.resolve("demo")))
                .headless(false)
                .smokeTest(false)
                .build();
        try (EngineApplication app = new EngineApplication(config, null, new GameRuntimeCoordinator(false))) {
            app.initialize();
            UiNode panels = new UiNode() {
                @Override
                protected void renderSelf(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures,
                                          double time) {
                    for (int layer = 0; layer < 7; layer++) {
                        // Panel 0 ist 600 breit, jedes weitere liegt links darauf und ist 100 schmaler.
                        pipeline.drawRect(600, 300, 700 - 100 * layer, 200, 0.5f, 0.5f, 0.5f, 1);
                    }
                }
            };
            Screen screen = new Screen("overdraw_test", 500, false).setRoot(panels);
            ((GameRuntimeCoordinator) app.getGameHost()).getScreenManager().showScreen(screen);
            app.stepOnce(1.0 / 60.0);
            assertArrayEquals(new int[] {128, 128, 128}, pixel(app, 1250, 400));

            app.getApi().getInput().onKey(GLFW.GLFW_KEY_F3, 0, GLFW.GLFW_PRESS, 0);
            app.stepOnce(1.0 / 60.0);
            app.getApi().getInput().onKey(GLFW.GLFW_KEY_F3, 0, GLFW.GLFW_RELEASE, 0);
            app.stepOnce(1.0 / 60.0);
            assertArrayEquals(new int[] {0, 0, 255}, pixel(app, 1250, 400), "1x blau");
            int[] three = pixel(app, 1050, 400);
            assertTrue(three[1] == 255 && three[0] < 100, "3x grünlich " + Arrays.toString(three));
            assertArrayEquals(new int[] {255, 0, 0}, pixel(app, 750, 400), "6x rot");
            assertArrayEquals(new int[] {255, 0, 0}, pixel(app, 650, 400), "7x bleibt rot");
            assertEquals(GL11.GL_NO_ERROR, GL11.glGetError());

            app.getApi().getInput().onKey(GLFW.GLFW_KEY_F3, 0, GLFW.GLFW_PRESS, 0);
            app.stepOnce(1.0 / 60.0);
            app.stepOnce(1.0 / 60.0);
            assertArrayEquals(new int[] {128, 128, 128}, pixel(app, 1250, 400), "wieder aus");
        }
    }

    private static int[] pixel(EngineApplication app, int x, int y) {
        RenderPipeline2D pipeline = (RenderPipeline2D) app.getActivePipeline();
        byte[] rgba = pipeline.getOffscreenFramebuffer().readPixelsRgba();
        int i = (y * pipeline.getOffscreenFramebuffer().getWidth() + x) * 4;
        return new int[] {rgba[i] & 255, rgba[i + 1] & 255, rgba[i + 2] & 255};
    }
}

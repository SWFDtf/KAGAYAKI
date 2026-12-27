package de.swfdtf.gpu;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.NineSliceDrawable;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.tools.StudioWindowController;
import de.swfdtf.ui.DetachedWindowManager;
import de.swfdtf.ui.DockLayoutEngine;
import de.swfdtf.ui.Fixed;
import de.swfdtf.ui.Frame;
import de.swfdtf.ui.GlfwNativeWindowBackend;
import de.swfdtf.ui.MultiMonitorWindowManager;
import de.swfdtf.ui.NativeWindowBackend;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.ScreenManager;
import de.swfdtf.ui.TabWellNode;
import de.swfdtf.ui.TutorialSpotlightOverlay;
import de.swfdtf.ui.UiNode;
import de.swfdtf.ui.VBox;
import de.swfdtf.ui.WindowBox;
import de.swfdtf.ui.WireframeAccessibilitySkin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryStack;

import java.lang.reflect.Proxy;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** GL-Belege zu Kapitel 5, Teil A9 ({@code #1920}, {@code #1955}, {@code #1956}, {@code #1960}). */
class Ch05A9UiGpuTest {

    private static final int W = 320;
    private static final int H = 240;

    /** RGB eines Pixels, y von oben. */
    private static int[] pixel(byte[] rgba, int x, int y) {
        int at = (y * W + x) * 4;
        return new int[] {rgba[at] & 255, rgba[at + 1] & 255, rgba[at + 2] & 255};
    }

    private static byte[] render(RenderPipeline2D pipeline, ScreenManager screens) {
        pipeline.setClearColor(0, 0, 0, 1);
        pipeline.beginFrame(W, H);
        screens.render(pipeline, null, null, 0.0);
        byte[] shot = pipeline.getOffscreenFramebuffer().readPixelsRgba();
        pipeline.endFrame();
        return shot;
    }

    private static int coloured(byte[] rgba) {
        int count = 0;
        for (int i = 0; i < rgba.length; i += 4) {
            if (Math.abs((rgba[i] & 255) - (rgba[i + 1] & 255)) > 8
                    || Math.abs((rgba[i + 1] & 255) - (rgba[i + 2] & 255)) > 8) {
                count++;
            }
        }
        return count;
    }

    private static int redGreenTexture() {
        float[] data = new float[16 * 16 * 4];
        for (int i = 0; i < 16 * 16; i++) {
            data[i * 4 + (i % 2)] = 1f;
            data[i * 4 + 3] = 1f;
        }
        return GlPassSupport.texture(GL11.GL_RGBA8, 16, 16, GL11.GL_RGBA, data);
    }

    private static Screen screen(String name, UiNode root) {
        Screen screen = new Screen(name);
        screen.setRoot(root);
        return screen;
    }

    @Test
    void wireframeSkinReplacesNineSliceTextureByOutlines() {
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(W, H);
            Frame frame = new Frame();
            frame.setNineSlice(new NineSliceDrawable(redGreenTexture(), 16, 16, 4, 4, 4, 4));
            Fixed root = new Fixed();
            root.addChildAt(frame, 40, 40, 200, 120);
            ScreenManager screens = new ScreenManager();
            screens.setLogicalSize(W, H);
            screens.showScreen(screen("s", root));
            assertTrue(coloured(render(pipeline, screens)) > 5000, "Textur sichtbar");
            try {
                WireframeAccessibilitySkin.setActive(true);
                byte[] skin = render(pipeline, screens);
                assertEquals(0, coloured(skin), "keine Texturreste");
                assertTrue(pixel(skin, 41, 100)[0] > 150, "2-px-Kontur");
                assertEquals(0, pixel(skin, 140, 100)[0], "einfarbige Fläche");
            } finally {
                WireframeAccessibilitySkin.setActive(false);
            }
            gl.assertNoGlError();
            pipeline.dispose();
        }
    }

    @Test
    void spotlightCutoutMovesInTheSameFrameAndUiScaleMovesPixels() {
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(W, H);
            Frame target = new Frame();
            target.setBackgroundColorHex("#ffffff");
            Fixed root = new Fixed();
            root.addChildAt(target, 20, 20, 60, 40);
            ScreenManager screens = new ScreenManager();
            screens.setLogicalSize(W, H);
            Screen menu = screen("menu", root);
            screens.showScreen(menu);
            screens.showScreen(new TutorialSpotlightOverlay(target, "").asScreen());
            assertEquals(255, pixel(render(pipeline, screens), 50, 40)[0], "Ziel nicht abgedunkelt");

            root.addChildAt(target, 220, 160, 60, 40);
            menu.layout(W, H);
            byte[] moved = render(pipeline, screens);
            assertEquals(255, pixel(moved, 250, 180)[0], "Ausschnitt folgt im selben Frame");
            assertTrue(pixel(moved, 50, 40)[0] < 40, "alter Platz dunkel");

            screens.hideScreenImmediate("tutorial_spotlight");
            root.addChildAt(target, 20, 20, 60, 40);
            screens.setUiScale(1.5f);
            menu.layout(W, H);
            byte[] scaled = render(pipeline, screens);
            assertEquals(255, pixel(scaled, 110, 80)[0], "30..120 x 30..90");
            assertEquals(0, pixel(scaled, 25, 25)[0]);
            gl.assertNoGlError();
            pipeline.dispose();
        }
    }

    @Test
    void realWindowShowsThePanelAndClosingDocksItBack() {
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            GlfwNativeWindowBackend glfw = new GlfwNativeWindowBackend();
            // Liest die Mitte des Panel-Fensters unmittelbar vor dem Tausch der Puffer.
            int[] shown = new int[3];
            NativeWindowBackend backend = (NativeWindowBackend) Proxy.newProxyInstance(
                    getClass().getClassLoader(), new Class<?>[] {NativeWindowBackend.class}, (proxy, method, args) -> {
                        if ("swapBuffers".equals(method.getName())) {
                            int[] size = glfw.framebufferSize((long) args[0]);
                            try (MemoryStack stack = MemoryStack.stackPush()) {
                                ByteBuffer rgba = stack.malloc(4);
                                GL11.glReadPixels(size[0] / 2, size[1] / 2, 1, 1, GL11.GL_RGBA,
                                        GL11.GL_UNSIGNED_BYTE, rgba);
                                for (int i = 0; i < 3; i++) {
                                    shown[i] = rgba.get(i) & 255;
                                }
                            }
                        }
                        return method.invoke(glfw, args);
                    });
            MultiMonitorWindowManager windows = new MultiMonitorWindowManager(backend, gl.window());
            WindowBox box = new WindowBox("Log");
            box.setBackgroundColorHex("#ff0000");
            VBox home = new VBox();
            Frame first = new Frame();
            Frame last = new Frame();
            home.addChild(first);
            home.addChild(box);
            home.addChild(last);
            DetachedWindowManager manager = new DetachedWindowManager(backend, windows,
                    new DockLayoutEngine(new TabWellNode("w", List.of("main", "log"), 0)));
            manager.register("log", box);
            assertTrue(manager.dragOut("log", 5000, 5000, 0, 0, W, H));
            long window = windows.undockedWindows().get(0).window();
            GLFW.glfwPollEvents();
            manager.update(0.016);
            manager.render(null, null, 0.0);
            assertEquals(gl.window(), GLFW.glfwGetCurrentContext(), "Hauptkontext wieder aktuell");
            gl.assertNoGlError();

            System.out.println("#1920 Fensterpixel " + shown[0] + "," + shown[1] + "," + shown[2]);
            assertTrue(shown[0] > 150 && shown[1] < 80, "Panel im eigenen Fenster");

            GLFW.glfwSetWindowShouldClose(window, true);
            assertEquals(List.of("log"), manager.poll());
            assertTrue(windows.undockedWindows().isEmpty());
            assertSame(home, box.getParent());
            assertEquals(List.of(first, box, last), home.getChildren());
            gl.assertNoGlError();
        }
    }

    @Test
    void studioDetachesInspectorIntoARealWindowAndTakesItBack(@TempDir Path root) throws Exception {
        Files.writeString(root.resolve("script.vjava"), "label start:\n    \"eins\"\n");
        try (GlTestContext gl = GlTestContext.create(1280, 720)) {
            StudioWindowController studio = new StudioWindowController();
            studio.init(new EngineAPI(EngineConfig.builder().projectDir(root).headless(false).build()),
                    gl.window(), 0L);
            try {
                studio.showWorkspace();
                studio.update(0.016);
                studio.render(1280, 720);
                assertTrue(studio.detachedPanels().dragOut("inspector", 5000, 5000, 0, 0, 1280, 720));
                for (int i = 0; i < 3; i++) {
                    GLFW.glfwPollEvents();
                    studio.update(0.016);
                    studio.render(1280, 720);
                }
                assertEquals(gl.window(), GLFW.glfwGetCurrentContext());
                gl.assertNoGlError();
            } finally {
                studio.dispose();
            }
        }
    }
}

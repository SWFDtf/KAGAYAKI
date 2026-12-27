package de.swfdtf.gpu;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.GamepadVirtualCursor;
import de.swfdtf.ui.GlfwImeBridge;
import de.swfdtf.ui.RichCodeTextArea;
import de.swfdtf.ui.SplitPaneWidget;
import de.swfdtf.ui.TextWidget;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziele {@code #1843}, {@code #1844}, {@code #1850} auf echter GPU/GLFW: Divider-Pixel, Rendern des Code-Feldes mit
 * CJK-Text ohne GL-Fehler, und das an GLFW gemeldete Preedit-Cursor-Rechteck (Rückleseprobe über
 * {@code glfwGetPreeditCursorRectangle}).
 */
class StudioInputWidgetsGpuTest {

    private static int pixel(float x, float yFromTop) {
        ByteBuffer rgba = BufferUtils.createByteBuffer(4);
        GL11.glReadPixels((int) x, 400 - 1 - (int) yFromTop, 1, 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, rgba);
        return (rgba.get(0) & 255) << 16 | (rgba.get(1) & 255) << 8 | rgba.get(2) & 255;
    }

    @Test
    void widgetsRenderOnGpu() {
        try (GlTestContext gl = GlTestContext.create(128, 128)) {
            RenderPipeline2D pipeline = new RenderPipeline2D();
            pipeline.init(480, 400);
            try (FontManager fonts = new FontManager()) {
                SplitPaneWidget split = new SplitPaneWidget(SplitPaneWidget.Orientation.HORIZONTAL, 0.5);
                split.setPanes(new TextWidget("links"), new TextWidget("rechts"));
                split.layout(new Rect2f(0, 0, 480, 200));
                RichCodeTextArea area = new RichCodeTextArea();
                area.layout(new Rect2f(0, 200, 480, 200));
                area.setText("jump 日本語 é\nzweite Zeile");
                area.setFocused(true);
                area.setSelection(2, 8);
                area.setPreedit("にほん", 2);
                GamepadVirtualCursor cursor = new GamepadVirtualCursor();
                cursor.setPosition(100, 100);

                pipeline.beginFrame(480, 400);
                split.render(pipeline, fonts, null, 0.0);
                Rect2f divider = split.dividerBounds();
                assertEquals(0x2E334A, pixel(divider.x() + divider.width() / 2, 100), "Divider in Rahmenfarbe");
                area.render(pipeline, fonts, null, 0.0);
                cursor.render(pipeline);
                // Auswahl-Hintergrund (ACCENT_IDLE, 45 %) im Code-Feld sichtbar.
                Rect2f c = area.imeRect();
                assertTrue(pixel(c.x() - 20, c.y() + 2) != 0, "Auswahlfläche gezeichnet");
                pipeline.endFrame();

                // Die gezeichnete Grundlinie ist die Unterkante des an die IME gemeldeten Rechtecks.
                area.setPreedit("", 0);
                area.setText("HHHH");
                area.setFocused(false);
                area.setLineNumbers(false);
                pipeline.beginFrame(480, 400);
                area.render(pipeline, fonts, null, 0.0);
                Rect2f ime = area.imeRect();
                int lowest = -1;
                for (int y = (int) ime.y(); y < ime.y() + RichCodeTextArea.LINE_HEIGHT; y++) {
                    for (int x = (int) ime.x(); x < ime.x() + 30; x++) {
                        int p = pixel(x, y);
                        if ((p & 0xFF) > 0x80) {
                            lowest = y;
                        }
                    }
                }
                assertEquals(ime.bottom(), lowest + 1, 1.0f, "Buchstaben stehen auf der gemeldeten Grundlinie");
                pipeline.endFrame();
                gl.assertNoGlError();
            } finally {
                pipeline.dispose();
            }
        }
    }

    @Test
    void preeditRectangleReachesGlfwUnchanged() {
        try (GlTestContext gl = GlTestContext.create(640, 360)) {
            long window = gl.window();
            IntBuffer fw = BufferUtils.createIntBuffer(1);
            IntBuffer fh = BufferUtils.createIntBuffer(1);
            GLFW.glfwGetFramebufferSize(window, fw, fh);
            int[] fb = {fw.get(0), fh.get(0)};
            IntBuffer ww = BufferUtils.createIntBuffer(1);
            IntBuffer wh = BufferUtils.createIntBuffer(1);
            GLFW.glfwGetWindowSize(window, ww, wh);
            int[] win = {ww.get(0), wh.get(0)};

            RichCodeTextArea area = new RichCodeTextArea();
            area.layout(new Rect2f(100, 80, 700, 300));
            area.setFocused(true);
            try (GlfwImeBridge bridge = new GlfwImeBridge(window,
                    () -> new Rect2f(0, 0, fb[0], fb[1]), 1920.0f, 1080.0f)) {
                bridge.install(area);
                area.setText("ab日本語c");
                area.setSelection(4, 4);
                area.setPreedit("にほん", 2);
                int[] expected = GlfwImeBridge.toWindowRect(area.imeRect(), new Rect2f(0, 0, fb[0], fb[1]),
                        1920.0f, 1080.0f, fb, win);
                assertArrayEquals(expected, bridge.lastReportedRect());

                int[] x = new int[1];
                int[] y = new int[1];
                int[] w = new int[1];
                int[] h = new int[1];
                GLFW.glfwGetPreeditCursorRectangle(window, x, y, w, h);
                System.out.println("[#1844] an GLFW gemeldet " + List.of(expected[0], expected[1], expected[2],
                        expected[3]) + ", von GLFW zurückgelesen " + List.of(x[0], y[0], w[0], h[0]));
                assertArrayEquals(expected, new int[]{x[0], y[0], w[0], h[0]}, "GLFW speichert das Rechteck");
            }
            gl.assertNoGlError();
        }
    }
}

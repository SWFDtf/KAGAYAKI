package de.swfdtf.gpu;

import de.swfdtf.math.Rect2f;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.ui.DockLayoutEngine;
import de.swfdtf.ui.GlfwWindowSnapper;
import de.swfdtf.ui.SafeAreaMaskScreen;
import de.swfdtf.ui.WindowSnapGrid;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziele {@code #1339} (echte Fenster) und {@code #1347} (gezeichnete Rahmen). */
class StudioWindowSnapGpuTest {

    @Test
    void decoratedWindowsSnapFlushWithinTolerance() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            GLFW.glfwDefaultWindowHints();
            long a = GLFW.glfwCreateWindow(300, 200, "a", 0L, 0L);
            long b = GLFW.glfwCreateWindow(300, 200, "b", 0L, 0L);
            try {
                GLFW.glfwSetWindowPos(a, 100, 200);
                GLFW.glfwPollEvents();
                DockLayoutEngine.PixelRect first = GlfwWindowSnapper.outerBounds(a);
                GLFW.glfwSetWindowPos(b, 100 + 300 + 6, 204);
                GLFW.glfwPollEvents();
                GlfwWindowSnapper snapper = new GlfwWindowSnapper();
                snapper.register(a);
                snapper.register(b);
                var hidden = snapper.snap(b, new DockLayoutEngine.PixelRect(0, 0, 3000, 2000));
                GLFW.glfwPollEvents();
                DockLayoutEngine.PixelRect second = GlfwWindowSnapper.outerBounds(b);
                assertEquals(first.x() + first.width(), second.x(), "pixelbündig");
                assertEquals(first.y(), second.y());
                assertTrue(hidden.contains(WindowSnapGrid.Edge.LEFT));
            } finally {
                GLFW.glfwDestroyWindow(a);
                GLFW.glfwDestroyWindow(b);
                GLFW.glfwMakeContextCurrent(gl.window());
            }
        }
    }

    @Test
    void safeAreaFramesAreDrawnAtNinetyAndEightyPercent() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            for (int[] size : new int[][] {{400, 300}, {960, 540}}) {
                RenderPipeline2D pipeline = new RenderPipeline2D();
                pipeline.init(size[0], size[1]);
                try {
                    SafeAreaMaskScreen mask = new SafeAreaMaskScreen();
                    mask.layout(size[0], size[1]);
                    pipeline.beginFrame(size[0], size[1]);
                    mask.getRoot().render(pipeline, null, null, 0.0);
                    for (float fraction : new float[] {0.9f, 0.8f}) {
                        Rect2f frame = SafeAreaMaskScreen.frame(new Rect2f(0, 0, size[0], size[1]), fraction);
                        ByteBuffer pixel = BufferUtils.createByteBuffer(4);
                        GL11.glReadPixels(Math.round(frame.x()), size[1] / 2, 1, 1, GL11.GL_RGBA,
                                GL11.GL_UNSIGNED_BYTE, pixel);
                        assertTrue((pixel.get(1) & 255) > 120, "Rahmenpixel bei " + fraction);
                    }
                    pipeline.endFrame();
                    gl.assertNoGlError();
                } finally {
                    pipeline.dispose();
                }
            }
        }
    }
}

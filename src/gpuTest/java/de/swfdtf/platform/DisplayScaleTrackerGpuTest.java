package de.swfdtf.platform;

import de.swfdtf.gpu.GlTestContext;
import org.junit.jupiter.api.Test;
import org.lwjgl.BufferUtils;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Echter GLFW-/GL-Beleg für {@link DisplayScaleTracker} ({@code #5430}): Der Tracker, gespeist mit der echten
 * Content-Skalierung des Fensters, ergibt exakt die Framebuffer-Größe, die GLFW liefert, und ein 1:1 gerenderter
 * Framebuffer dieser Größe ist vollständig und scharf (harte Kante ohne Zwischenwerte).
 */
class DisplayScaleTrackerGpuTest {

    @Test
    void trackerMatchesRealGlfwFramebufferAndRendersPixelExact() {
        try (GlTestContext gl = GlTestContext.create(320, 200)) {
            long window = GLFW.glfwGetCurrentContext();
            float[] sx = new float[1];
            float[] sy = new float[1];
            GLFW.glfwGetWindowContentScale(window, sx, sy);
            int[] w = new int[1];
            int[] h = new int[1];
            int[] fw = new int[1];
            int[] fh = new int[1];
            GLFW.glfwGetWindowSize(window, w, h);
            GLFW.glfwGetFramebufferSize(window, fw, fh);
            System.out.println("Content-Scale " + sx[0] + "x" + sy[0] + ", Fenster " + w[0] + "x" + h[0]
                    + ", Framebuffer " + fw[0] + "x" + fh[0]);

            DisplayScaleTracker tracker = new DisplayScaleTracker(1, 1, 1.0f, 16);
            tracker.onWindowSizeChanged(w[0], h[0]);
            tracker.onContentScaleChanged(sx[0], sy[0]);
            DisplayScaleTracker.State state = tracker.beginFrame();
            assertEquals(fw[0], state.framebufferWidth(), "Framebuffer-Breite wie GLFW");
            assertEquals(fh[0], state.framebufferHeight(), "Framebuffer-Höhe wie GLFW");
            assertTrue(state.pixelExact());

            int fbo = GL30.glGenFramebuffers();
            int tex = GL11.glGenTextures();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, state.framebufferWidth(),
                    state.framebufferHeight(), 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, tex, 0);
            assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
            GL11.glViewport(0, 0, state.framebufferWidth(), state.framebufferHeight());
            GL11.glClearColor(0f, 0f, 0f, 1f);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            // Weißes Rechteck exakt auf physischen Pixeln: linke Hälfte.
            int half = state.framebufferWidth() / 2;
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(0, 0, half, state.framebufferHeight());
            GL11.glClearColor(1f, 1f, 1f, 1f);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
            ByteBuffer row = BufferUtils.createByteBuffer(state.framebufferWidth() * 4);
            GL11.glReadPixels(0, 0, state.framebufferWidth(), 1, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, row);
            for (int x = 0; x < state.framebufferWidth(); x++) {
                int expected = x < half ? 255 : 0;
                assertEquals(expected, row.get(x * 4) & 0xFF, "scharfe Kante bei x=" + x);
            }
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(tex);
            gl.assertNoGlError();
        }
    }
}

package de.swfdtf.xr;

import de.swfdtf.gpu.GlTestContext;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** GPU-Zeit mit und ohne Foveation, beide Augen in Simulator-Auflösung ({@code #6033}). */
class XrFoveationGpuTest {

    private static final int WIDTH = 1832;
    private static final int HEIGHT = 1920;
    private static final int RUNS = 12;

    private static final String VERTEX = """
            #version 330 core
            out vec2 vUv;
            void main() {
                vUv = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
                gl_Position = vec4(vUv * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    /** Fragmentlastige Szene: iterierte Trigonometrie je Pixel. */
    private static final String FRAGMENT = """
            #version 330 core
            in vec2 vUv;
            out vec4 color;
            void main() {
                vec2 p = vUv * 6.0;
                float v = 0.0;
                for (int i = 0; i < 48; i++) {
                    p = vec2(sin(p.y * 1.3 + v), cos(p.x * 1.7 - v)) + p * 0.5;
                    v += sin(p.x + p.y) * 0.1;
                }
                color = vec4(fract(vUv * 8.0), 0.5 + 0.5 * sin(v), 1.0);
            }
            """;

    private static int target() {
        int texture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, WIDTH, HEIGHT, 0, GL11.GL_RGBA,
                GL11.GL_UNSIGNED_BYTE, 0L);
        int fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
        return fbo;
    }

    private static byte[] read(int fbo, int[] rect) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        ByteBuffer pixels = BufferUtils.createByteBuffer(rect[2] * rect[3] * 4);
        GL11.glReadPixels(rect[0], rect[1], rect[2], rect[3], GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixels);
        byte[] out = new byte[pixels.capacity()];
        pixels.get(out);
        return out;
    }

    @Test
    @Timeout(value = 180, unit = TimeUnit.SECONDS)
    void foveationLowersGpuTimeByAtLeastTwentyPercent() {
        try (GlTestContext gl = GlTestContext.create(64, 64);
                XrFoveationPass pass = new XrFoveationPass(WIDTH, HEIGHT, 0.45f, 0.5f)) {
            int program = XrGlPrograms.link(VERTEX, FRAGMENT);
            int vao = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vao);
            GL20.glUseProgram(program);
            Runnable scene = () -> GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            int[] full = {target(), target()};
            int[] foveated = {target(), target()};
            Runnable plain = () -> {
                for (int fbo : full) {
                    GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
                    GL11.glViewport(0, 0, WIDTH, HEIGHT);
                    scene.run();
                }
            };
            Runnable reduced = () -> {
                for (int fbo : foveated) {
                    pass.render(scene, fbo, 0.5f, 0.5f);
                }
            };
            long bestFull = Long.MAX_VALUE;
            long bestFoveated = Long.MAX_VALUE;
            for (int run = 0; run < RUNS; run++) {
                long a = gl.gpuTimeNanos(plain);
                GL11.glFinish();
                long b = gl.gpuTimeNanos(reduced);
                GL11.glFinish();
                if (run >= 2) {
                    bestFull = Math.min(bestFull, a);
                    bestFoveated = Math.min(bestFoveated, b);
                }
            }
            System.out.printf("XR Foveation: voll %.2f ms, foveiert %.2f ms (-%.0f %%)%n", bestFull / 1e6,
                    bestFoveated / 1e6, 100.0 * (bestFull - bestFoveated) / bestFull);
            assertTrue(bestFull > 500_000, "Messung zu klein: " + bestFull);
            assertTrue(bestFoveated <= bestFull * 0.8, bestFoveated + " vs " + bestFull);
            // Der Fovea-Ausschnitt ist pixelgleich zum unfoveierten Bild, auch bei verschobenem Blickpunkt.
            int[] center = pass.foveaRect(0.5f, 0.5f);
            assertArrayEquals(read(full[0], center), read(foveated[0], center));
            GL30.glBindVertexArray(vao);
            pass.render(scene, foveated[0], 0.9f, 0.1f);
            int[] corner = pass.foveaRect(0.9f, 0.1f);
            assertEquals(WIDTH - corner[2], corner[0]);
            assertEquals(0, corner[1]);
            assertArrayEquals(read(full[0], corner), read(foveated[0], corner));
            gl.assertNoGlError();
            GL20.glDeleteProgram(program);
            GL30.glDeleteVertexArrays(vao);
        }
    }
}

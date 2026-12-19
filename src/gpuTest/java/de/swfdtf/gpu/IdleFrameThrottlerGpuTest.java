package de.swfdtf.gpu;

import de.swfdtf.core.IdleFrameThrottler;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #5479} auf echter GPU: Bei stehender Textbox rendert der {@link IdleFrameThrottler} nur den ersten
 * Frame; die über {@code GL_TIME_ELAPSED} gemessene GPU-Zeit von 120 Frames sinkt gegenüber dem ungedrosselten
 * Rendern um mindestens 50 %.
 *
 * <p>Gemessen wird GPU-<em>Zeit</em>, keine Energie: Das Kriterium nennt eine Energiemessung (Messgerät fehlt auf
 * diesem Rechner); die GPU-Zeit ist der nächstliegende prüfbare Ersatz und belegt das Kriterium nicht wörtlich.</p>
 */
class IdleFrameThrottlerGpuTest {

    private static final int W = 1280;
    private static final int H = 720;
    private static final int FRAMES = 120;

    private static final String FS = """
            #version 330 core
            uniform int uIter;
            out vec4 color;
            void main() {
                vec2 uv = gl_FragCoord.xy * 0.001;
                float a = 0.0;
                for (int i = 0; i < uIter; i++) {
                    a += sin(uv.x * float(i) + a) * cos(uv.y + float(i) * 0.37);
                }
                color = vec4(fract(a), 0.2, 0.3, 1.0);
            }
            """;

    @Test
    void staticTextboxCutsGpuTimeByAtLeastHalf() {
        try (GlTestContext gl = GlTestContext.create(W, H)) {
            int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, FS);
            int vao = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vao);
            int tex = GlPassSupport.texture(GL11.GL_RGBA8, W, H, GL11.GL_RGBA, null);
            int fbo = GlPassSupport.framebuffer(tex, W, H);
            GL20.glUseProgram(program);
            GL20.glUniform1i(GL20.glGetUniformLocation(program, "uIter"), 96);

            long best = Long.MAX_VALUE;
            long bestThrottled = Long.MAX_VALUE;
            for (int round = 0; round < 3; round++) {
                long baseline = 0;
                for (int i = 0; i < FRAMES; i++) {
                    baseline += gl.gpuTimeNanos(() -> GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3));
                }
                IdleFrameThrottler throttler = new IdleFrameThrottler();
                long throttled = 0;
                for (int i = 0; i < FRAMES; i++) {
                    if (throttler.shouldRender(0xB0C5L, false)) {
                        throttled += gl.gpuTimeNanos(() -> GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3));
                    }
                }
                best = Math.min(best, baseline);
                bestThrottled = Math.min(bestThrottled, throttled);
            }
            gl.assertNoGlError();
            System.out.printf("IdleFrameThrottler GPU (%s): ungedrosselt %.2f ms, gedrosselt %.2f ms (120 Frames)%n",
                    gl.renderer(), best / 1e6, bestThrottled / 1e6);
            assertTrue(best > 0, "GPU-Zeit messbar");
            assertTrue(bestThrottled <= best / 2,
                    "mindestens 50 % weniger GPU-Last: " + bestThrottled + " vs " + best);
            GL30.glDeleteFramebuffers(fbo);
        }
    }
}

package de.swfdtf.gpu;

import de.swfdtf.graphics.DitheredLodCrossfade;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Ziel {@code #1641} auf echter GPU: Der Fragment-Shader-Test {@link DitheredLodCrossfade#FRAGMENT_GLSL} behält exakt
 * dieselben Fragmente wie die CPU-Referenz; die nahe und die ferne Stufe sind auf der GPU komplementär.
 */
class DitheredLodCrossfadeGpuTest {

    private static final int SIZE = 32;

    private static final String FRAGMENT = "#version 330 core\n" + DitheredLodCrossfade.FRAGMENT_GLSL + """
            uniform float uT;
            out vec4 fragColor;
            void main() {
                fragColor = vec4(ditherKeep(gl_FragCoord.xy, uT, true) ? 1.0 : 0.0,
                        ditherKeep(gl_FragCoord.xy, uT, false) ? 1.0 : 0.0, 0.0, 1.0);
            }
            """;

    @Test
    void gpuDiscardMaskEqualsCpuBayerMaskAndIsComplementary() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int dst = GlPassSupport.texture(GL30.GL_RGBA32F, SIZE, SIZE, GL11.GL_RGBA, null);
            GlPassSupport.framebuffer(dst, SIZE, SIZE);
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            int prog = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, FRAGMENT);
            GL20.glUseProgram(prog);
            int mismatches = 0;
            int checked = 0;
            for (int step = 0; step <= 32; step++) {
                double t = step / 32.0;
                GL20.glUniform1f(GL20.glGetUniformLocation(prog, "uT"), (float) t);
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                float[] out = GlPassSupport.read(SIZE, SIZE, GL11.GL_RGBA, 4);
                for (int y = 0; y < SIZE; y++) {
                    for (int x = 0; x < SIZE; x++) {
                        boolean near = out[(y * SIZE + x) * 4] > 0.5f;
                        boolean far = out[(y * SIZE + x) * 4 + 1] > 0.5f;
                        checked++;
                        if (near != DitheredLodCrossfade.keepNear(x, y, t)
                                || far != DitheredLodCrossfade.keepFar(x, y, t) || near == far) {
                            mismatches++;
                        }
                    }
                }
            }
            gl.assertNoGlError();
            System.out.printf("[#1641 GPU] %s: %d Fragmente über 33 Übergangswerte geprüft, Abweichungen %d%n",
                    gl.renderer(), checked, mismatches);
            assertEquals(0, mismatches);
        }
    }
}

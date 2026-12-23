package de.swfdtf.gpu;

import de.swfdtf.graphics.GroundShadowDecal;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #1670}: Das gezeichnete Decal hat die berechnete Deckkraft und endet am Radius. */
class GroundShadowDecalGpuTest {

    @Test
    void renderedDecalShrinksAndFadesWithHeight() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX.replace("out vec2 vUv;",
                    "out vec2 vLocal;").replace("vUv = p;", "vLocal = p * 2.0 - 1.0;"),
                    GroundShadowDecal.FRAGMENT_GLSL);
            GlPassSupport.framebuffer(GlPassSupport.texture(GL30.GL_RGBA32F, 64, 64, GL11.GL_RGBA, null), 64, 64);
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            GL20.glUseProgram(program);
            GroundShadowDecal decal = new GroundShadowDecal(0.8, 0.8, 4.0, 0.25);
            for (double height : new double[] {0.0, 2.0}) {
                var state = decal.at(height, 0.0);
                GL20.glUniform1f(GL20.glGetUniformLocation(program, "uRadius"), (float) state.radius());
                GL20.glUniform1f(GL20.glGetUniformLocation(program, "uAlpha"), (float) state.alpha());
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                float[] out = GlPassSupport.read(64, 64, GL11.GL_RGBA, 4);
                assertEquals(state.alpha(), out[(32 * 64 + 32) * 4 + 3], 1e-4);
                int covered = 0;
                for (int x = 0; x < 64; x++) {
                    covered += out[(32 * 64 + x) * 4 + 3] > 0 ? 1 : 0;
                }
                assertEquals(state.radius() * 64, covered, 2.0);
            }
            gl.assertNoGlError();
        }
    }
}

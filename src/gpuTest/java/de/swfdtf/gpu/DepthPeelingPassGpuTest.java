package de.swfdtf.gpu;

import de.swfdtf.graphics.DepthPeelingPass;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

/** {@code #1671}: Schleier vor dem Geländer bleibt sichtbar, dahinter liegende Teile werden verdeckt. */
class DepthPeelingPassGpuTest {

    @Test
    void veilCompositesCorrectlyAroundOpaqueRailInAnyOrder() {
        try (GlTestContext gl = GlTestContext.create(16, 16)) {
            int program = GlPassSupport.program("#version 330 core\nuniform vec4 uRect;\nuniform float uZ;\n"
                    + "void main(){ vec2 c = vec2(gl_VertexID & 1, gl_VertexID >> 1);\n"
                    + " gl_Position = vec4(uRect.xy + c * uRect.zw, uZ, 1.0);}",
                    "#version 330 core\nuniform vec4 uColor;\nout vec4 c;\n" + DepthPeelingPass.GLSL
                            + "void main(){ peel(); c = uColor;}");
            GL20.glUseProgram(program);
            GL20.glUniform1i(GL20.glGetUniformLocation(program, "uPeelDepth"), DepthPeelingPass.PEEL_UNIT);
            GL20.glUniform1i(GL20.glGetUniformLocation(program, "uOpaqueDepth"), DepthPeelingPass.OPAQUE_UNIT);
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            int vao = GL30.glGetInteger(GL30.GL_VERTEX_ARRAY_BINDING);
            float[] depth = new float[256];
            for (int i = 0; i < 256; i++) {
                depth[i] = i % 16 < 8 ? 0.5f : 1.0f;
            }
            int opaqueDepth = GlPassSupport.texture(GL30.GL_DEPTH_COMPONENT32F, 16, 16, GL11.GL_DEPTH_COMPONENT,
                    depth);
            int target = GlPassSupport.texture(GL30.GL_RGBA32F, 16, 16, GL11.GL_RGBA, null);
            int fbo = GlPassSupport.framebuffer(target, 16, 16);
            try (DepthPeelingPass pass = new DepthPeelingPass(16, 16, 4)) {
                for (boolean reversed : new boolean[] {false, true}) {
                    GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
                    GL11.glClearColor(0, 0, 1, 1);
                    GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                    pass.render(fbo, opaqueDepth, () -> {
                        GL30.glBindVertexArray(vao);
                        GL20.glUseProgram(program);
                        // Normierte Tiefe 0,3 (vorn, rot, obere Hälfte) und 0,7 (hinten, grün, ganzes Bild)
                        float[][] quads = {{-1, 0, 2, 1, -0.4f, 0.5f, 0, 0, 0.5f},
                            {-1, -1, 2, 2, 0.4f, 0, 0.5f, 0, 0.5f}};
                        for (int i = 0; i < 2; i++) {
                            float[] q = quads[reversed ? 1 - i : i];
                            GL20.glUniform4f(GL20.glGetUniformLocation(program, "uRect"), q[0], q[1], q[2], q[3]);
                            GL20.glUniform1f(GL20.glGetUniformLocation(program, "uZ"), q[4]);
                            GL20.glUniform4f(GL20.glGetUniformLocation(program, "uColor"), q[5], q[6], q[7], q[8]);
                            GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
                        }
                    });
                    float[] px = GlPassSupport.read(16, 16, GL11.GL_RGBA, 4);
                    check(px, 2, 12, 0.5f, 0f, 0.5f);
                    check(px, 12, 12, 0.5f, 0.25f, 0.25f);
                    check(px, 2, 2, 0f, 0f, 1f);
                    check(px, 12, 2, 0f, 0.5f, 0.5f);
                }
            }
            gl.assertNoGlError();
        }
    }

    private static void check(float[] px, int x, int y, float r, float g, float b) {
        int i = (y * 16 + x) * 4;
        assertArrayEquals(new float[] {r, g, b}, new float[] {px[i], px[i + 1], px[i + 2]}, 0.01f,
                "Pixel " + x + "/" + y);
    }
}

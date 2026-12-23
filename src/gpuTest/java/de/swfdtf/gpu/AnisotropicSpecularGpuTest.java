package de.swfdtf.gpu;

import de.swfdtf.graphics.AnisotropicSpecular;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1679}: Punktlicht erzeugt längliche, mit der Tangente gedrehte Glanzbänder. */
class AnisotropicSpecularGpuTest {

    private static final int SIZE = 128;

    @Test
    void highlightIsElongatedPerpendicularToTheRotatedTangent() {
        try (GlTestContext gl = GlTestContext.create(SIZE, SIZE)) {
            String fragment = "#version 330 core\nin vec2 vUv;\nuniform float uAngle;\n" + AnisotropicSpecular.GLSL
                    + "out vec4 c;\nvoid main(){ vec3 p = vec3(vUv * 2.0 - 1.0, 0.0);\n"
                    + " vec3 n = vec3(0,0,1); vec3 t = vec3(cos(uAngle), sin(uAngle), 0); vec3 b = cross(n, t);\n"
                    + " vec3 h = normalize(normalize(vec3(0,0,2) - p) + normalize(vec3(0,0,2) - p));\n"
                    + " c = vec4(anisoD(dot(t,h), dot(b,h), dot(n,h), 0.45, 0.8));}";
            int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, fragment);
            int target = GlPassSupport.texture(GL30.GL_RGBA32F, SIZE, SIZE, GL11.GL_RGBA, null);
            GlPassSupport.framebuffer(target, SIZE, SIZE);
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            GL20.glUseProgram(program);
            for (double degrees : new double[] {0, 30, 75, 130}) {
                GL20.glUniform1f(GL20.glGetUniformLocation(program, "uAngle"), (float) Math.toRadians(degrees));
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                float[] out = GlPassSupport.read(SIZE, SIZE, GL11.GL_RGBA, 4);
                double peak = 0;
                for (int i = 0; i < SIZE * SIZE; i++) {
                    peak = Math.max(peak, out[i * 4]);
                }
                double xx = 0;
                double yy = 0;
                double xy = 0;
                for (int i = 0; i < SIZE * SIZE; i++) {
                    if (out[i * 4] >= peak * 0.25) {
                        double x = i % SIZE + 0.5 - SIZE / 2.0;
                        int row = i / SIZE;
                        double y = row + 0.5 - SIZE / 2.0;
                        xx += out[i * 4] * x * x;
                        yy += out[i * 4] * y * y;
                        xy += out[i * 4] * x * y;
                    }
                }
                double axis = Math.toDegrees(0.5 * Math.atan2(2 * xy, xx - yy));
                double diff = Math.floorMod(Math.round(axis - degrees - 90), 180L);
                assertEquals(0.0, Math.min(diff, 180 - diff), 3.0, "Achse bei " + degrees);
                double root = Math.hypot((xx - yy) / 2, xy);
                assertTrue((xx + yy) / 2 + root > 4 * ((xx + yy) / 2 - root), "länglich");
            }
            gl.assertNoGlError();
        }
    }
}

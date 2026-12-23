package de.swfdtf.gpu;

import de.swfdtf.graphics.LightCookieProjection;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1668}: Buntglas-Cookie auf senkrechter und schräger Fläche entspricht dem Lichtstrahl je Pixel. */
class LightCookieProjectionGpuTest {

    private static final int SIZE = 64;

    @Test
    void spotCookieIsUndistortedOnUprightAndSlantedPlanes() {
        try (GlTestContext gl = GlTestContext.create(SIZE, SIZE)) {
            String fragment = "#version 330 core\nin vec2 vUv;\nuniform float uSlope;\n" + LightCookieProjection.GLSL
                    + "out vec4 c;\nvoid main(){ vec2 q = vUv * 4.0 - 2.0;\n"
                    + " c = vec4(cookie(vec3(q.x, q.y, -5.0 + uSlope * q.x)));}";
            int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, fragment);
            float[] mask = new float[8 * 8];
            for (int i = 0; i < 64; i++) {
                mask[i] = ((i % 8) + (i / 8)) % 2 == 0 ? 1f : 0.25f;
            }
            int cookie = GlPassSupport.texture(GL30.GL_R32F, 8, 8, GL11.GL_RED, mask);
            int target = GlPassSupport.texture(GL30.GL_RGBA32F, SIZE, SIZE, GL11.GL_RGBA, null);
            GlPassSupport.framebuffer(target, SIZE, SIZE);
            int vao = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vao);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, cookie);
            GL20.glUseProgram(program);
            LightCookieProjection light = new LightCookieProjection(Vec3.ZERO, new Vec3(0, 0, -1), Vec3.UNIT_X,
                    Vec3.UNIT_Y, 0.35, false);
            set(program, "uCookiePos", light.position());
            set(program, "uCookieDir", light.direction());
            set(program, "uCookieRight", light.right());
            set(program, "uCookieUp", light.up());
            GL20.glUniform1f(GL20.glGetUniformLocation(program, "uCookieExtent"), 0.35f);
            for (double slope : new double[] {0.0, 0.9}) {
                GL20.glUniform1f(GL20.glGetUniformLocation(program, "uSlope"), (float) slope);
                GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                float[] out = GlPassSupport.read(SIZE, SIZE, GL11.GL_RGBA, 4);
                int lit = 0;
                int wrong = 0;
                for (int y = 0; y < SIZE; y++) {
                    for (int x = 0; x < SIZE; x++) {
                        double qx = (x + 0.5) / SIZE * 4 - 2;
                        double qy = (y + 0.5) / SIZE * 4 - 2;
                        double[] uv = light.uv(new Vec3(qx, qy, -5 + slope * qx));
                        float expected = uv == null ? 0f
                                : mask[Math.min(7, (int) (uv[1] * 8)) * 8 + Math.min(7, (int) (uv[0] * 8))];
                        lit += expected > 0 ? 1 : 0;
                        wrong += Math.abs(out[(y * SIZE + x) * 4] - expected) > 0.01f ? 1 : 0;
                    }
                }
                assertTrue(lit > 500, "beleuchtet: " + lit);
                assertTrue(wrong <= SIZE * SIZE / 200, "Abweichungen nur an Texelkanten: " + wrong);
            }
            gl.assertNoGlError();
        }
    }

    private static void set(int program, String name, Vec3 v) {
        GL20.glUniform3f(GL20.glGetUniformLocation(program, name), (float) v.x(), (float) v.y(), (float) v.z());
    }
}

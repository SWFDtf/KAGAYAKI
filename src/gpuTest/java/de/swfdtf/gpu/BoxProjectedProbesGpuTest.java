package de.swfdtf.gpu;

import de.swfdtf.graphics.BoxProjectedProbes;
import de.swfdtf.graphics.BoxProjectedProbes.Probe;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1635} auf echter GPU: Die GLSL-Funktionen {@code boxProject} und {@code probeWeight} des Shaders
 * liefern dieselben parallax-korrigierten Richtungen und Proxy-Gewichte wie die CPU-Referenz
 * ({@link BoxProjectedProbes#parallaxCorrect}, {@link BoxProjectedProbes#weight}).
 */
class BoxProjectedProbesGpuTest {

    private static final int N = 256;

    private static final String MAIN = """
            uniform sampler2D uInput;
            uniform vec3 uBoxMin;
            uniform vec3 uBoxMax;
            uniform vec3 uProbePos;
            uniform float uBlend;
            out vec4 fragColor;
            void main() {
                int i = int(gl_FragCoord.x);
                vec3 pos = texelFetch(uInput, ivec2(i, 0), 0).xyz;
                vec3 dir = texelFetch(uInput, ivec2(i, 1), 0).xyz;
                vec3 d = boxProject(pos, dir, uBoxMin, uBoxMax, uProbePos);
                fragColor = vec4(normalize(d), probeWeight(pos, uBoxMin, uBoxMax, uBlend));
            }
            """;

    @Test
    void glslBoxProjectionAndProxyWeightMatchTheCpuReference() {
        Probe probe = new Probe(new Vec3(1, 3, -2), new Vec3(-10, 0, -6), new Vec3(10, 6, 6), 2.5);
        Random random = new Random(1635L);
        float[] input = new float[N * 2 * 4];
        Vec3[] pos = new Vec3[N];
        Vec3[] dir = new Vec3[N];
        for (int i = 0; i < N; i++) {
            pos[i] = new Vec3(-9.9 + 19.8 * random.nextDouble(), 0.05 + 5.9 * random.nextDouble(),
                    -5.9 + 11.8 * random.nextDouble());
            dir[i] = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
            put(input, i, pos[i]);
            put(input, N + i, dir[i]);
        }
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int in = GlPassSupport.texture(GL30.GL_RGBA32F, N, 2, GL11.GL_RGBA, input);
            int target = GlPassSupport.texture(GL30.GL_RGBA32F, N, 1, GL11.GL_RGBA, null);
            int fbo = GlPassSupport.framebuffer(target, N, 1);
            int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX,
                    BoxProjectedProbes.FRAGMENT_SHADER_GLSL + MAIN);
            GL20.glUseProgram(program);
            GL20.glUniform1i(GL20.glGetUniformLocation(program, "uInput"), 0);
            GL20.glUniform3f(GL20.glGetUniformLocation(program, "uBoxMin"), -10f, 0f, -6f);
            GL20.glUniform3f(GL20.glGetUniformLocation(program, "uBoxMax"), 10f, 6f, 6f);
            GL20.glUniform3f(GL20.glGetUniformLocation(program, "uProbePos"), 1f, 3f, -2f);
            GL20.glUniform1f(GL20.glGetUniformLocation(program, "uBlend"), 2.5f);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, in);
            int vao = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vao);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            gl.assertNoGlError();
            float[] out = GlPassSupport.read(N, 1, GL11.GL_RGBA, 4);
            double worstDir = 0.0;
            double worstWeight = 0.0;
            for (int i = 0; i < N; i++) {
                Vec3 cpu = BoxProjectedProbes.parallaxCorrect(pos[i], dir[i], probe);
                Vec3 gpu = new Vec3(out[i * 4], out[i * 4 + 1], out[i * 4 + 2]);
                worstDir = Math.max(worstDir, cpu.sub(gpu).length());
                worstWeight = Math.max(worstWeight, Math.abs(BoxProjectedProbes.weight(pos[i], probe)
                        - out[i * 4 + 3]));
            }
            System.out.printf("[#1635 GPU] %s: %d Punkte, GLSL-Box-Projektion vs. CPU: max. Richtungsfehler %.2e, "
                    + "max. Gewichtsfehler %.2e%n", gl.renderer(), N, worstDir, worstWeight);
            assertTrue(worstDir < 1e-4, "Richtung GPU = CPU: " + worstDir);
            assertTrue(worstWeight < 1e-4, "Gewicht GPU = CPU: " + worstWeight);
            GL30.glDeleteVertexArrays(vao);
            GL20.glDeleteProgram(program);
            GL11.glDeleteTextures(new int[]{in, target});
            GL30.glDeleteFramebuffers(fbo);
        }
    }

    private static void put(float[] array, int pixel, Vec3 v) {
        array[pixel * 4] = (float) v.x();
        array[pixel * 4 + 1] = (float) v.y();
        array[pixel * 4 + 2] = (float) v.z();
        array[pixel * 4 + 3] = 1f;
    }
}

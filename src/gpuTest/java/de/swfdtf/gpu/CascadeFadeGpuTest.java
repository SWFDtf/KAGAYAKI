package de.swfdtf.gpu;

import de.swfdtf.graphics.CascadeFade;
import de.swfdtf.graphics.CascadedShadowMaps;
import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1666}: Der Überblend-Shader rendert den Boden wie die auf Knickfreiheit geprüfte CPU-Referenz. */
class CascadeFadeGpuTest {

    @Test
    void shaderMatchesBlendedReferenceAcrossTheSplit() {
        CascadedShadowMaps maps = new CascadedShadowMaps(256, 0.5, 20).blendOverlap(0.25);
        maps.update(new Vec3(0, 1.7, 0), new Vec3(0, 0, -1), 60, 1.0, 0.1, 60, new Vec3(0, -1, 0), (o, d, max) -> {
            double t = (2.0 - o.y()) / d.y();
            return t >= 0 && t <= max && o.x() + d.x() * t < 0 ? t : Double.POSITIVE_INFINITY;
        });
        CascadeFade fade = new CascadeFade(maps, 0.2);
        double split = maps.cascade(1).splitFar();
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            String fragment = "#version 330 core\nin vec2 vUv;\nuniform sampler2DArray uMaps;\nuniform mat4 uA;\n"
                    + "uniform mat4 uB;\nuniform float uSplit;\nuniform vec2 uBias;\n" + CascadeFade.GLSL
                    + "out vec4 c;\nvoid main(){ float depth = uSplit * (0.75 + 0.3 * vUv.y);\n"
                    + " vec3 p = vec3(vUv.x * 1.6 - 0.8, 0.0, -depth);\n"
                    + " int i = depth < uSplit ? 1 : 2; mat4 m = i == 1 ? uA : uB;\n"
                    + " float own = cascadeLit(uMaps, m, i, p, i == 1 ? uBias.x : uBias.y);\n"
                    + " float w = i == 1 ? cascadeBlend(depth, uSplit, 0.2) : 0.0;\n"
                    + " c = vec4(mix(own, cascadeLit(uMaps, uB, 2, p, uBias.y), w));}";
            int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, fragment);
            int texture = GL11.glGenTextures();
            GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, texture);
            GL12.glTexImage3D(GL30.GL_TEXTURE_2D_ARRAY, 0, GL30.GL_R32F, 256, 256, 4, 0, GL11.GL_RED, GL11.GL_FLOAT,
                    0L);
            for (int i = 0; i < 4; i++) {
                GL12.glTexSubImage3D(GL30.GL_TEXTURE_2D_ARRAY, 0, 0, 0, i, 256, 256, 1, GL11.GL_RED, GL11.GL_FLOAT,
                        maps.depthMap(i));
            }
            GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GlPassSupport.framebuffer(GlPassSupport.texture(GL30.GL_RGBA32F, 64, 64, GL11.GL_RGBA, null), 64, 64);
            GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, texture);
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            GL20.glUseProgram(program);
            GL20.glUniformMatrix4fv(GL20.glGetUniformLocation(program, "uA"), false, maps.lightMatrix(1));
            GL20.glUniformMatrix4fv(GL20.glGetUniformLocation(program, "uB"), false, maps.lightMatrix(2));
            GL20.glUniform1f(GL20.glGetUniformLocation(program, "uSplit"), (float) split);
            GL20.glUniform2f(GL20.glGetUniformLocation(program, "uBias"),
                    (float) (0.05 / maps.cascade(1).depthRange()), (float) (0.05 / maps.cascade(2).depthRange()));
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            float[] out = GlPassSupport.read(64, 64, GL11.GL_RGBA, 4);
            double worst = 0;
            for (int y = 0; y < 64; y++) {
                for (int x = 0; x < 64; x++) {
                    double depth = split * (0.75 + 0.3 * (y + 0.5) / 64);
                    Vec3 p = new Vec3((x + 0.5) / 64 * 1.6 - 0.8, 0, -depth);
                    worst = Math.max(worst, Math.abs(out[(y * 64 + x) * 4] - fade.visibility(p, depth, 0.05)));
                }
            }
            assertTrue(worst < 0.01, "Abweichung: " + worst);
            gl.assertNoGlError();
        }
    }
}

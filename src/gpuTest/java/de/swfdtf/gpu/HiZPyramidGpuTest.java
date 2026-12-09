package de.swfdtf.gpu;

import de.swfdtf.graphics.HiZPyramid;
import de.swfdtf.graphics.HiZPyramid.Convention;
import de.swfdtf.graphics.HiZPyramid.GlBuilder;
import de.swfdtf.graphics.ShaderProgram;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Ziel {@code #1628} auf echter GPU: Nach einem echten Depth-Pre-Pass ({@code DEPTH_COMPONENT32F}, Reversed-Z mit
 * {@code GL_GREATER} bzw. klassisch mit {@code GL_LESS}) erzeugt die GPU die {@code R32F}-Mip-Kette; jeder Texel jeder
 * Ebene stimmt bitgleich mit der CPU-Referenz überein (und damit mit {@code min}/{@code max} der Vorgänger).
 */
class HiZPyramidGpuTest {

    private static final String VERTEX = """
            #version 330 core
            layout(location = 0) in vec3 aPos;
            void main() {
                gl_Position = vec4(aPos, 1.0);
            }
            """;

    private static final String FRAGMENT = """
            #version 330 core
            out vec4 fragColor;
            void main() {
                fragColor = vec4(1.0);
            }
            """;

    private static final float[] TRIANGLES = {
        -0.8f, -0.8f, 0.2f, 0.8f, -0.7f, 0.2f, 0.0f, 0.9f, 0.2f,
        -0.5f, -0.2f, 0.5f, 0.9f, 0.1f, -0.1f, 0.3f, 0.8f, 0.7f,
        -0.9f, 0.3f, -0.4f, -0.1f, 0.2f, 0.6f, -0.6f, 0.9f, -0.2f,
        0.1f, -0.9f, 0.4f, 0.9f, -0.9f, -0.6f, 0.5f, -0.1f, 0.1f,
    };

    @Test
    void gpuPyramidAfterRealDepthPrepassMatchesTheCpuReferenceBitwiseInBothConventions() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int[][] sizes = {{256, 256}, {200, 136}, {97, 61}};
            for (int[] size : sizes) {
                for (Convention convention : Convention.values()) {
                    check(gl, size[0], size[1], convention);
                }
            }
            gl.assertNoGlError();
        }
    }

    private static void check(GlTestContext gl, int w, int h, Convention convention) {
        boolean reversed = convention == Convention.REVERSED_Z;
        int depthTex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, depthTex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_DEPTH_COMPONENT32F, w, h, 0, GL11.GL_DEPTH_COMPONENT,
                GL11.GL_FLOAT, (ByteBuffer) null);
        int fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL11.GL_TEXTURE_2D, depthTex, 0);
        GL11.glDrawBuffer(GL11.GL_NONE);
        GL11.glReadBuffer(GL11.GL_NONE);
        assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));

        // Depth-Pre-Pass: Reversed-Z = Clear 0 + GL_GREATER; klassisch = Clear 1 + GL_LESS.
        GL11.glViewport(0, 0, w, h);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glDepthMask(true);
        GL11.glDepthFunc(reversed ? GL11.GL_GREATER : GL11.GL_LESS);
        GL11.glClearDepth(reversed ? 0.0 : 1.0);
        GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
        ShaderProgram prepass = new ShaderProgram(VERTEX, FRAGMENT);
        int vao = GL30.glGenVertexArrays();
        int vbo = GL15.glGenBuffers();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, TRIANGLES, GL15.GL_STATIC_DRAW);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 12, 0L);
        prepass.bind();
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, TRIANGLES.length / 3);
        prepass.unbind();
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);

        // CPU-Referenz aus dem echten Tiefenpuffer
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, depthTex);
        float[] depth = readLevel(GL11.GL_DEPTH_COMPONENT, w, h, 0);
        HiZPyramid cpu = HiZPyramid.build(depth, w, h, convention);

        try (GlBuilder builder = new GlBuilder(w, h, convention)) {
            assertEquals(cpu.levels(), builder.levels());
            long nanos = gl.gpuTimeNanos(() -> builder.build(depthTex));
            gl.assertNoGlError();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, builder.texture());
            int mismatches = 0;
            int texels = 0;
            for (int level = 0; level < cpu.levels(); level++) {
                float[] gpu = readLevel(GL11.GL_RED, cpu.width(level), cpu.height(level), level);
                float[] expected = cpu.level(level);
                for (int i = 0; i < gpu.length; i++) {
                    texels++;
                    if (Float.floatToRawIntBits(gpu[i]) != Float.floatToRawIntBits(expected[i])) {
                        mismatches++;
                    }
                }
            }
            System.out.printf("[#1628 GPU] %s %dx%d %s: %d Mips, %d Texel, %d Abweichungen zur CPU, GPU %.3f ms%n",
                    gl.renderer(), w, h, convention, cpu.levels(), texels, mismatches, nanos / 1e6);
            assertEquals(0, mismatches, "GPU-Pyramide = CPU-Referenz (" + w + "x" + h + ", " + convention + ")");
        }
        prepass.dispose();
        GL15.glDeleteBuffers(vbo);
        GL30.glDeleteVertexArrays(vao);
        GL30.glDeleteFramebuffers(fbo);
        GL11.glDeleteTextures(depthTex);
    }

    private static float[] readLevel(int format, int w, int h, int level) {
        FloatBuffer fb = MemoryUtil.memAllocFloat(w * h);
        GL11.glGetTexImage(GL11.GL_TEXTURE_2D, level, format, GL11.GL_FLOAT, fb);
        float[] out = new float[w * h];
        fb.get(out);
        MemoryUtil.memFree(fb);
        return out;
    }
}

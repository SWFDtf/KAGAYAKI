package de.swfdtf.gpu;

import de.swfdtf.graphics.ShaderProgram;
import de.swfdtf.graphics.WboitPass;
import de.swfdtf.graphics.WboitPass.GlPass;
import de.swfdtf.graphics.WboitPass.Precision;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1650} auf echter GPU: Zwei sich schneidende transparente Bänder werden in einem einzigen
 * Weighted-Blended-OIT-Pass ohne Sortierung gerendert, während die Kamera sie in 4°-Schritten um volle 360° umkreist.
 * Gemessen wird über einem Mittelblock aus 5×5 Pixeln, der die Schnittlinie enthält: weder Farbe noch Deckkraft
 * (aus den Auflösungen über Weiß und Schwarz) springen zwischen Nachbarwinkeln.
 */
class WboitCrossingBandsGpuTest {

    private static final int SIZE = 64;
    private static final double TILT = Math.toRadians(20.0);
    private static final float[] COLOR_A = {1f, 0.1f, 0.1f, 0.6f};
    private static final float[] COLOR_B = {0.1f, 0.2f, 1f, 0.6f};

    private static final String VERTEX = """
            #version 410 core
            layout(location = 0) in vec4 aClip;
            layout(location = 1) in vec4 aColor;
            out vec4 vColor;
            out float vDepth;
            void main() {
                vColor = aColor;
                vDepth = aClip.w;
                gl_Position = aClip;
            }
            """;

    private static final String FRAGMENT = "#version 410 core\nin vec4 vColor;\nin float vDepth;\n"
            + WboitPass.ACCUMULATE_GLSL + "void main() { wboitWrite(vColor, vDepth); }\n";

    private static Vector3f[] band(Vector3f origin, Vector3f u, Vector3f v) {
        return new Vector3f[]{new Vector3f(origin).sub(u).sub(v), new Vector3f(origin).add(u).sub(v),
            new Vector3f(origin).add(u).add(v), new Vector3f(origin).sub(u).add(v)};
    }

    private static int solidTexture(float value) {
        ByteBuffer bb = MemoryUtil.memAlloc(SIZE * SIZE * 4);
        for (int i = 0; i < SIZE * SIZE * 4; i++) {
            bb.put(i, (byte) Math.round(value * 255.0f));
        }
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, SIZE, SIZE, 0, GL11.GL_RGBA,
                GL11.GL_UNSIGNED_BYTE, bb);
        MemoryUtil.memFree(bb);
        return tex;
    }

    /** Mittelwert des 5×5-Blocks in der Bildmitte (Kanäle 0..2 als 0..1). */
    private static float[] centerBlockMean() {
        ByteBuffer rb = MemoryUtil.memAlloc(5 * 5 * 4);
        GL11.glReadPixels(SIZE / 2 - 2, SIZE / 2 - 2, 5, 5, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, rb);
        float[] mean = new float[3];
        for (int i = 0; i < 25; i++) {
            for (int c = 0; c < 3; c++) {
                mean[c] += (rb.get(i * 4 + c) & 0xFF) / 255.0f / 25.0f;
            }
        }
        MemoryUtil.memFree(rb);
        return mean;
    }

    @Test
    void crossingBandsShowNoOpacityOrColourJumpOverAll360Degrees() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            Vector3f[] a = band(new Vector3f(0, 0, 0), new Vector3f(3, 0, 0),
                    new Vector3f(0, (float) Math.sin(TILT), (float) Math.cos(TILT)).mul(1.8f));
            Vector3f[] b = band(new Vector3f(0, 0, 0.9f), new Vector3f(0, 0, 3),
                    new Vector3f((float) Math.cos(TILT), (float) Math.sin(TILT), 0).mul(1.8f));
            ShaderProgram program = new ShaderProgram(VERTEX, FRAGMENT);
            int[] backgrounds = {solidTexture(0.5f), solidTexture(1f), solidTexture(0f)};
            int outTex = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, outTex);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, SIZE, SIZE, 0, GL11.GL_RGBA,
                    GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
            int outFbo = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, outFbo);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, outTex, 0);
            int vao = GL30.glGenVertexArrays();
            int vbo = GL15.glGenBuffers();
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 4, GL11.GL_FLOAT, false, 32, 0L);
            GL20.glEnableVertexAttribArray(1);
            GL20.glVertexAttribPointer(1, 4, GL11.GL_FLOAT, false, 32, 16L);

            double maxColorStep = 0;
            double maxOpacityStep = 0;
            double[] previous = null;
            int[] order = {0, 1, 2, 0, 2, 3};
            try (GlPass pass = new GlPass(SIZE, SIZE, Precision.FLOAT32)) {
                for (int deg = 0; deg <= 360; deg += 4) {
                    double az = Math.toRadians(deg);
                    double el = Math.toRadians(45.0);
                    Vector3f eye = new Vector3f((float) (Math.sin(az) * Math.cos(el)), (float) Math.sin(el),
                            (float) (Math.cos(az) * Math.cos(el))).mul(8f);
                    Matrix4f vp = new Matrix4f().perspective((float) Math.toRadians(40), 1f, 0.5f, 50f)
                            .lookAt(eye, new Vector3f(), new Vector3f(0, 1, 0));
                    FloatBuffer vertices = MemoryUtil.memAllocFloat(2 * 6 * 8);
                    for (int band = 0; band < 2; band++) {
                        Vector3f[] corners = band == 0 ? a : b;
                        float[] color = band == 0 ? COLOR_A : COLOR_B;
                        for (int idx : order) {
                            Vector4f clip = vp.transform(new Vector4f(corners[idx], 1f));
                            vertices.put(clip.x).put(clip.y).put(clip.z).put(clip.w);
                            vertices.put(color);
                        }
                    }
                    vertices.flip();
                    GL30.glBindVertexArray(vao);
                    GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
                    GL15.glBufferData(GL15.GL_ARRAY_BUFFER, vertices, GL15.GL_STREAM_DRAW);
                    MemoryUtil.memFree(vertices);
                    float[][] blocks = new float[3][];
                    for (int k = 0; k < 3; k++) {
                        pass.begin(0);
                        program.bind();
                        GL30.glBindVertexArray(vao);
                        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 12);
                        program.unbind();
                        pass.end();
                        pass.composite(backgrounds[k], outFbo);
                        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, outFbo);
                        blocks[k] = centerBlockMean();
                    }
                    double[] result = {blocks[0][0], blocks[0][1], blocks[0][2], 1.0 - (blocks[1][1] - blocks[2][1])};
                    if (previous != null) {
                        for (int c = 0; c < 3; c++) {
                            maxColorStep = Math.max(maxColorStep, Math.abs(result[c] - previous[c]));
                        }
                        maxOpacityStep = Math.max(maxOpacityStep, Math.abs(result[3] - previous[3]));
                    }
                    previous = result;
                }
            }
            gl.assertNoGlError();
            System.out.printf("[#1650 GPU] %s: 360 Grad in 4-Grad-Schritten, max. Farbsprung %.4f, max. "
                    + "Deckkraftsprung %.4f, Deckkraft zuletzt %.4f (erwartet 0.8400)%n", gl.renderer(),
                    maxColorStep, maxOpacityStep, previous[3]);
            assertTrue(maxOpacityStep < 0.01, "kein Deckkraftsprung: " + maxOpacityStep);
            assertTrue(maxColorStep < 0.03, "kein Farbsprung: " + maxColorStep);
            assertEquals(0.84, previous[3], 0.01);
            program.dispose();
        }
    }
}

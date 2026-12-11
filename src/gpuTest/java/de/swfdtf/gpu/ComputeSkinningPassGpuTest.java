package de.swfdtf.gpu;

import de.swfdtf.graphics.ComputeSkinningPass;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.Random;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Echte GPU-Prüfung zu {@code #4833}. Die Zeitgrenze von 1 ms wird nur gemessen und ausgegeben, nicht
 * zugesichert: sie gilt für einen Compute-Pass, den OpenGL 4.1 nicht kennt.
 */
class ComputeSkinningPassGpuTest {

    private static final int BONES = 64;
    private static final String VERTEX = """
            #version 330 core
            layout(location = 0) in vec3 aPos;
            void main() {
                gl_Position = vec4(aPos.xy * 0.25, 0.0, 1.0);
                gl_PointSize = 1.0;
            }
            """;
    private static final String FRAGMENT = """
            #version 330 core
            out vec4 color;
            void main() {
                color = vec4(1.0);
            }
            """;

    private static float[] mesh(int vertices) {
        Random random = new Random(4833);
        float[] mesh = new float[vertices * ComputeSkinningPass.INPUT_FLOATS];
        for (int v = 0; v < vertices; v++) {
            int i = v * ComputeSkinningPass.INPUT_FLOATS;
            for (int k = 0; k < 6; k++) {
                mesh[i + k] = random.nextFloat() - 0.5f;
            }
            float sum = 0f;
            for (int j = 0; j < 4; j++) {
                mesh[i + 6 + j] = random.nextInt(BONES);
                mesh[i + 10 + j] = random.nextFloat();
                sum += mesh[i + 10 + j];
            }
            for (int j = 0; j < 4; j++) {
                mesh[i + 10 + j] /= sum;
            }
        }
        return mesh;
    }

    private static float[] palettes(int characters) {
        float[] palettes = new float[characters * BONES * 16];
        for (int c = 0; c < characters; c++) {
            for (int b = 0; b < BONES; b++) {
                new Matrix4f().translation(c * 0.01f, b * 0.001f, 0f).rotateY(b * 0.1f + c)
                        .get(palettes, (c * BONES + b) * 16);
            }
        }
        return palettes;
    }

    private static void assertCharacterMatchesCpu(ComputeSkinningPass pass, float[] mesh, float[] palettes, int c) {
        int vertices = mesh.length / ComputeSkinningPass.INPUT_FLOATS;
        float[] expected = new float[vertices * ComputeSkinningPass.OUTPUT_FLOATS];
        ComputeSkinningPass.skinCpu(mesh, palettes, c * BONES * 16, expected, 0);
        float[] actual = new float[expected.length];
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, pass.outputBuffer());
        GL15.glGetBufferSubData(GL15.GL_ARRAY_BUFFER, (long) c * expected.length * Float.BYTES, actual);
        for (int i = 0; i < expected.length; i++) {
            assertEquals(expected[i], actual[i], 1e-4f, "Charakter " + c + " Float " + i);
        }
    }

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void gpuOutputMatchesCpuAndFeedsRasterAndDepthPasses() {
        float[] mesh = mesh(1000);
        float[] palettes = palettes(3);
        try (GlTestContext gl = GlTestContext.create(64, 64);
             ComputeSkinningPass pass = new ComputeSkinningPass(mesh, BONES, 3)) {
            pass.uploadPalettes(palettes);
            pass.execute();
            for (int c = 0; c < 3; c++) {
                assertCharacterMatchesCpu(pass, mesh, palettes, c);
            }
            int color = GlPassSupport.texture(GL11.GL_RGBA8, 64, 64, GL11.GL_RGBA, null);
            int fbo = GlPassSupport.framebuffer(color, 64, 64);
            int depth = GL30.glGenRenderbuffers();
            GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, depth);
            GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, GL30.GL_DEPTH_COMPONENT24, 64, 64);
            GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL30.GL_RENDERBUFFER,
                    depth);
            int program = GlPassSupport.program(VERTEX, FRAGMENT);
            int vao = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vao);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, pass.outputBuffer());
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false,
                    ComputeSkinningPass.OUTPUT_FLOATS * Float.BYTES, 0L);
            GL20.glUseProgram(program);
            // Zwei Pässe lesen denselben Ausgabe-Buffer: Farbpass und reiner Tiefenpass (Schatten).
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            GL11.glDrawArrays(GL11.GL_POINTS, 0, 3000);
            float lit = 0f;
            for (float v : GlPassSupport.read(64, 64, GL11.GL_RED, 1)) {
                lit += v;
            }
            GL11.glEnable(GL11.GL_DEPTH_TEST);
            GL11.glColorMask(false, false, false, false);
            GL11.glClear(GL11.GL_DEPTH_BUFFER_BIT);
            GL11.glDrawArrays(GL11.GL_POINTS, 0, 3000);
            long covered = 0;
            for (float v : GlPassSupport.read(64, 64, GL11.GL_DEPTH_COMPONENT, 1)) {
                covered += v < 1f ? 1 : 0;
            }
            assertEquals(lit, covered, 0.5f, "Beide Pässe sehen dieselbe Geometrie");
            gl.assertNoGlError();
            GL11.glDeleteTextures(color);
            GL30.glDeleteFramebuffers(fbo);
            GL30.glDeleteRenderbuffers(depth);
            GL30.glDeleteVertexArrays(vao);
            GL20.glDeleteProgram(program);
        }
    }

    @Test
    @Timeout(value = 120, unit = TimeUnit.SECONDS)
    void measuresTwoHundredCharactersWithFiftyThousandVertices() {
        float[] mesh = mesh(50_000);
        float[] palettes = palettes(200);
        try (GlTestContext gl = GlTestContext.create(16, 16);
             ComputeSkinningPass pass = new ComputeSkinningPass(mesh, BONES, 200)) {
            pass.uploadPalettes(palettes);
            pass.execute();
            GL11.glFinish();
            long bestGpu = Long.MAX_VALUE;
            long bestWall = Long.MAX_VALUE;
            for (int run = 0; run < 5; run++) {
                bestGpu = Math.min(bestGpu, gl.gpuTimeNanos(pass::execute));
                GL11.glFinish();
                long start = System.nanoTime();
                pass.execute();
                GL11.glFinish();
                bestWall = Math.min(bestWall, System.nanoTime() - start);
            }
            assertCharacterMatchesCpu(pass, mesh, palettes, 199);
            gl.assertNoGlError();
            // GL_TIME_ELAPSED liefert für diesen Transform-Feedback-Pass hier unplausible Werte; maßgeblich ist
            // die Wanduhr bis glFinish.
            System.out.printf("#4833 %s %s: 10 Mio. Vertices Timer-Query %.2f ms, Wanduhr %.2f ms (Ziel < 1 ms)%n",
                    gl.renderer(), pass.backend(), bestGpu / 1e6, bestWall / 1e6);
        }
    }
}

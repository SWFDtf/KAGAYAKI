package de.swfdtf.gpu;

import de.swfdtf.graphics.LatticeDeformMesh;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Ziel {@code #1436} auf echter GPU: Der Vertex-Shader {@link LatticeDeformMesh#VERTEX_GLSL} wertet die bikubische
 * B-Spline-Fläche aus einer {@code RG32F}-Kontrollpunkttextur aus (Transform Feedback) und stimmt für beliebige
 * Gittergrößen, auch exakt auf den Knoten und an den Rändern, mit {@link LatticeDeformMesh#evaluate} überein.
 */
class LatticeDeformMeshGpuTest {

    private static final String FRAGMENT = """
            #version 330 core
            out vec4 fragColor;
            void main() {
                fragColor = vec4(0.0);
            }
            """;

    @Test
    void gpuSurfaceMatchesCpuReferenceAtRandomPointsAndKnots() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            int prog = GlPassSupport.program(LatticeDeformMesh.VERTEX_GLSL, FRAGMENT, "vPos");
            GL20.glUseProgram(prog);
            Random rnd = new Random(1436);
            double worst = 0;
            int points = 0;
            for (int[] size : new int[][]{{4, 4}, {5, 7}, {8, 6}, {12, 10}}) {
                LatticeDeformMesh mesh = new LatticeDeformMesh(size[0], size[1], 1);
                for (int j = 0; j < size[1]; j++) {
                    for (int i = 0; i < size[0]; i++) {
                        mesh.moveControlPoint(i, j, (rnd.nextDouble() - 0.5) * 0.3, (rnd.nextDouble() - 0.5) * 0.3);
                    }
                }
                int n = 300;
                float[] uv = new float[n * 2];
                for (int k = 0; k < n; k++) {
                    uv[k * 2] = k < 40 ? (k % 5) / 4f : (float) rnd.nextDouble();
                    uv[k * 2 + 1] = k < 40 ? (k / 5 % 8) / 7f : (float) rnd.nextDouble();
                }
                // Knoten: u = i / (N − 3) exakt
                uv[0] = 1f / (size[0] - 3);
                uv[1] = 1f / (size[1] - 3);
                float[] result = run(prog, mesh, size, uv);
                for (int k = 0; k < n; k++) {
                    double[] ref = mesh.evaluate(uv[k * 2], uv[k * 2 + 1]);
                    worst = Math.max(worst, Math.abs(ref[0] - result[k * 2]));
                    worst = Math.max(worst, Math.abs(ref[1] - result[k * 2 + 1]));
                    assertEquals(ref[0], result[k * 2], 1e-4, "x bei " + size[0] + "x" + size[1] + " k=" + k);
                    assertEquals(ref[1], result[k * 2 + 1], 1e-4, "y bei " + size[0] + "x" + size[1] + " k=" + k);
                    points++;
                }
            }
            gl.assertNoGlError();
            System.out.printf("[#1436 GPU] %s: %d Punkte, größte Abweichung GPU−CPU %.2e%n", gl.renderer(), points,
                    worst);
        }
    }

    private static float[] run(int prog, LatticeDeformMesh mesh, int[] size, float[] uv) {
        int tex = GlPassSupport.texture(GL30.GL_RG32F, size[0], size[1], GL30.GL_RG, mesh.controlTextureData());
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL20.glUniform1i(GL20.glGetUniformLocation(prog, "uCtrl"), 0);
        GL20.glUniform2i(GL20.glGetUniformLocation(prog, "uCount"), size[0], size[1]);
        int n = uv.length / 2;
        int in = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, in);
        FloatBuffer fb = ByteBuffer.allocateDirect(uv.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        fb.put(uv).flip();
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, fb, GL15.GL_STATIC_DRAW);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, 0, 0L);
        int out = GL15.glGenBuffers();
        GL15.glBindBuffer(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, out);
        GL15.glBufferData(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, (long) n * 8, GL15.GL_STATIC_READ);
        GL30.glBindBufferBase(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, out);
        GL11.glEnable(GL30.GL_RASTERIZER_DISCARD);
        GL30.glBeginTransformFeedback(GL11.GL_POINTS);
        GL11.glDrawArrays(GL11.GL_POINTS, 0, n);
        GL30.glEndTransformFeedback();
        GL11.glDisable(GL30.GL_RASTERIZER_DISCARD);
        FloatBuffer res = ByteBuffer.allocateDirect(n * 8).order(ByteOrder.nativeOrder()).asFloatBuffer();
        GL15.glGetBufferSubData(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0L, res);
        float[] out2 = new float[n * 2];
        res.get(out2);
        GL15.glDeleteBuffers(in);
        GL15.glDeleteBuffers(out);
        GL11.glDeleteTextures(tex);
        return out2;
    }
}

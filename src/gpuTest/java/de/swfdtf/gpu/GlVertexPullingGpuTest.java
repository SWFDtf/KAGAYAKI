package de.swfdtf.gpu;

import de.swfdtf.graphics.GlVertexPullingRenderer;
import de.swfdtf.graphics.VertexPulling;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL33;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #4649} (echte GPU, OpenGL 4.1): Der Vertex-Pulling-Renderer zeichnet eine Mesh-Szene mit aktivierten
 * Vertex-Attributen = 0 (kein Vertex-Input-Binding) und liefert ein pixelgleiches Bild zum klassischen Attributpfad.
 * Geräteadressen ({@code VK_KHR_buffer_device_address}) kennt OpenGL nicht; hier lesen Buffer-Texturen die Daten.
 */
class GlVertexPullingGpuTest {

    private static final int SIZE = 128;

    private static final String REFERENCE_VERTEX = String.join("\n",
            "#version 330 core",
            "layout(location = 0) in vec3 aPos;",
            "layout(location = 1) in vec3 aNrm;",
            "layout(location = 2) in vec2 aUv;",
            "layout(location = 3) in vec4 aM0;",
            "layout(location = 4) in vec4 aM1;",
            "layout(location = 5) in vec4 aM2;",
            "layout(location = 6) in vec4 aM3;",
            "layout(location = 7) in vec4 aColor;",
            "uniform mat4 uViewProj;",
            "uniform vec3 uLight;",
            "out vec3 vColor;",
            "out vec2 vUv;",
            VertexPulling.SHADE_GLSL,
            "void main() {",
            "    mat4 model = mat4(aM0, aM1, aM2, aM3);",
            "    vColor = kShade(model, aNrm, aColor, uLight);",
            "    vUv = aUv;",
            "    gl_Position = uViewProj * (model * vec4(aPos, 1.0));",
            "}");

    /** Würfel: 24 Vertizes (Position, Normale, UV) und 36 Indizes. */
    private static float[] cubeVertices() {
        float[][] normals = {{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};
        float[] v = new float[24 * VertexPulling.VERTEX_FLOATS];
        int k = 0;
        for (float[] n : normals) {
            float[] u = Math.abs(n[1]) > 0 ? new float[] {1, 0, 0} : new float[] {0, 1, 0};
            float[] w = {n[1] * u[2] - n[2] * u[1], n[2] * u[0] - n[0] * u[2], n[0] * u[1] - n[1] * u[0]};
            float[][] uv = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
            float[][] corner = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
            for (int c = 0; c < 4; c++) {
                for (int a = 0; a < 3; a++) {
                    v[k++] = n[a] * 0.5f + (u[a] * corner[c][0] + w[a] * corner[c][1]) * 0.5f;
                }
                v[k++] = n[0];
                v[k++] = n[1];
                v[k++] = n[2];
                v[k++] = uv[c][0];
                v[k++] = uv[c][1];
            }
        }
        return v;
    }

    private static int[] cubeIndices() {
        int[] idx = new int[36];
        for (int f = 0; f < 6; f++) {
            int[] quad = {0, 1, 2, 0, 2, 3};
            for (int i = 0; i < 6; i++) {
                idx[f * 6 + i] = f * 4 + quad[i];
            }
        }
        return idx;
    }

    private static float[] instances(int count) {
        float[] data = new float[count * VertexPulling.INSTANCE_FLOATS];
        for (int i = 0; i < count; i++) {
            Matrix4f m = new Matrix4f().translate(-1.6f + (i % 4) * 1.1f, -0.8f + (i / 4) * 1.4f, -(i % 3) * 0.4f)
                    .rotateY(0.4f + i * 0.35f).rotateX(0.3f * i).scale(0.7f + 0.1f * (i % 3));
            m.get(data, i * VertexPulling.INSTANCE_FLOATS);
            data[i * VertexPulling.INSTANCE_FLOATS + 16] = i % 3;
        }
        return data;
    }

    private static final float[] MATERIALS = {0.9f, 0.2f, 0.2f, 1f, 0.2f, 0.9f, 0.3f, 1f, 0.3f, 0.4f, 0.95f, 1f};

    private static ByteBuffer render(Runnable draw) {
        int fbo = GL30.glGenFramebuffers();
        int color = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, color);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, SIZE, SIZE, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE,
                (ByteBuffer) null);
        int depth = GL30.glGenRenderbuffers();
        GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, depth);
        GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, GL30.GL_DEPTH_COMPONENT24, SIZE, SIZE);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, color, 0);
        GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL30.GL_RENDERBUFFER, depth);
        assertEquals(GL30.GL_FRAMEBUFFER_COMPLETE, GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER));
        GL11.glViewport(0, 0, SIZE, SIZE);
        GL11.glClearColor(0.05f, 0.05f, 0.1f, 1f);
        GL11.glClearDepth(1.0);
        GL11.glEnable(GL11.GL_DEPTH_TEST);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
        draw.run();
        ByteBuffer px = ByteBuffer.allocateDirect(SIZE * SIZE * 4).order(ByteOrder.nativeOrder());
        GL11.glReadPixels(0, 0, SIZE, SIZE, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, px);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        GL30.glDeleteFramebuffers(fbo);
        GL30.glDeleteRenderbuffers(depth);
        GL11.glDeleteTextures(color);
        return px;
    }

    /** Klassischer Pfad: Vertex-Attribute und Instanz-Attribute mit Divisor 1. */
    private static void drawWithAttributes(float[] viewProj, float[] light, float[] vertices, int[] indices,
                                           float[] inst) {
        int count = inst.length / VertexPulling.INSTANCE_FLOATS;
        float[] perInstance = new float[count * 20];
        for (int i = 0; i < count; i++) {
            System.arraycopy(inst, i * VertexPulling.INSTANCE_FLOATS, perInstance, i * 20, 16);
            int mat = (int) inst[i * VertexPulling.INSTANCE_FLOATS + 16];
            System.arraycopy(MATERIALS, mat * 4, perInstance, i * 20 + 16, 4);
        }
        int program = GlVertexPullingRenderer.link(REFERENCE_VERTEX, VertexPulling.GL_FRAGMENT_SHADER);
        int vao = GL30.glGenVertexArrays();
        int vbo = GL15.glGenBuffers();
        int ibo = GL15.glGenBuffers();
        int inb = GL15.glGenBuffers();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, vertices, GL15.GL_STATIC_DRAW);
        GL20.glVertexAttribPointer(0, 3, GL11.GL_FLOAT, false, 32, 0);
        GL20.glVertexAttribPointer(1, 3, GL11.GL_FLOAT, false, 32, 12);
        GL20.glVertexAttribPointer(2, 2, GL11.GL_FLOAT, false, 32, 24);
        for (int i = 0; i < 3; i++) {
            GL20.glEnableVertexAttribArray(i);
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, inb);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, perInstance, GL15.GL_STATIC_DRAW);
        for (int i = 0; i < 5; i++) {
            GL20.glVertexAttribPointer(3 + i, 4, GL11.GL_FLOAT, false, 80, i * 16L);
            GL20.glEnableVertexAttribArray(3 + i);
            GL33.glVertexAttribDivisor(3 + i, 1);
        }
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, ibo);
        GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, indices, GL15.GL_STATIC_DRAW);
        GL20.glUseProgram(program);
        GL20.glUniformMatrix4fv(GL20.glGetUniformLocation(program, "uViewProj"), false, viewProj);
        GL20.glUniform3fv(GL20.glGetUniformLocation(program, "uLight"), light);
        GL31.glDrawElementsInstanced(GL11.GL_TRIANGLES, indices.length, GL11.GL_UNSIGNED_INT, 0L, count);
        GL30.glBindVertexArray(0);
        GL30.glDeleteVertexArrays(vao);
        GL15.glDeleteBuffers(vbo);
        GL15.glDeleteBuffers(ibo);
        GL15.glDeleteBuffers(inb);
        GL20.glDeleteProgram(program);
    }

    @Test
    void vertexPullingWithoutAnyVertexInputRendersIdenticalImage() {
        try (GlTestContext gl = GlTestContext.create(SIZE, SIZE)) {
            float[] viewProj = new float[16];
            new Matrix4f().perspective((float) Math.toRadians(50), 1f, 0.1f, 50f)
                    .lookAt(0.5f, 1.6f, 5.5f, 0f, 0f, 0f, 0f, 1f, 0f).get(viewProj);
            float[] light = {0.4f, 0.8f, 0.5f};
            float[] vertices = cubeVertices();
            int[] indices = cubeIndices();
            float[] inst = instances(8);

            ByteBuffer expected = render(() -> drawWithAttributes(viewProj, light, vertices, indices, inst));
            int[] attributes = new int[1];
            ByteBuffer actual;
            try (GlVertexPullingRenderer pulling = new GlVertexPullingRenderer()) {
                pulling.upload(vertices, indices, inst, MATERIALS);
                actual = render(() -> pulling.draw(viewProj, light));
                attributes[0] = pulling.enabledVertexAttributeCount();
            }
            gl.assertNoGlError();

            assertEquals(0, attributes[0], "kein einziges aktiviertes Vertex-Input-Attribut/-Binding");
            byte[] a = new byte[SIZE * SIZE * 4];
            byte[] e = new byte[SIZE * SIZE * 4];
            actual.get(a);
            expected.get(e);
            int differing = 0;
            Set<Integer> colors = new HashSet<>();
            for (int i = 0; i < a.length; i += 4) {
                colors.add((a[i] & 0xFF) << 16 | (a[i + 1] & 0xFF) << 8 | (a[i + 2] & 0xFF));
                differing += a[i] != e[i] || a[i + 1] != e[i + 1] || a[i + 2] != e[i + 2] || a[i + 3] != e[i + 3]
                        ? 1 : 0;
            }
            System.out.println("Vertex-Pulling: " + colors.size() + " Farben, abweichende Pixel = " + differing);
            assertTrue(colors.size() > 40, "Szene ist nicht leer: " + colors.size() + " Farben");
            assertEquals(0, differing, "identisches Ergebnis wie der Attributpfad");
            assertArrayEquals(e, a);

            // Negativkontrolle: andere Instanzdaten ergeben ein anderes Bild
            float[] changed = inst.clone();
            changed[16] = 2;
            ByteBuffer other;
            try (GlVertexPullingRenderer pulling = new GlVertexPullingRenderer()) {
                pulling.upload(vertices, indices, changed, MATERIALS);
                other = render(() -> pulling.draw(viewProj, light));
            }
            byte[] o = new byte[SIZE * SIZE * 4];
            other.get(o);
            assertFalse(java.util.Arrays.equals(o, e), "Material-Index wirkt auf das Bild");
            gl.assertNoGlError();
        }
    }
}

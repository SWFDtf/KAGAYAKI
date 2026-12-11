package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL33;

/**
 * OpenGL-4.1-Ersatz für {@link IndirectCountSubmitter.Backend} ({@code #4651}).
 *
 * <p>OpenGL 4.1 kennt weder Compute-Shader noch Indirect-Count. Deshalb zeichnet jeder Bucket mit einem
 * {@code glDrawElementsInstanced} alle seine Objekte; das Frustum-Culling läuft im Vertex-Shader auf der GPU
 * (verworfene Instanzen degenerieren). Command- und Zähler-Puffer werden nicht benutzt, es gibt kein Readback.
 * Die Objekte liegen in Slot-Reihenfolge des Submitters im Instanzpuffer. Jede Instanz ist ein Quad mit halber
 * Kantenlänge {@code radius}. Alle Methoden verlangen einen aktuellen GL-Kontext.</p>
 */
public final class GlInstancedBucketBackend implements IndirectCountSubmitter.Backend, AutoCloseable {

    private static final String VERTEX_SHADER = """
            #version 410 core
            layout(location = 0) in vec2 aCorner;
            layout(location = 1) in vec4 aSphere;
            uniform mat4 uViewProjection;
            uniform vec4 uPlanes[6];
            void main() {
                for (int i = 0; i < 6; i++) {
                    if (dot(uPlanes[i], vec4(aSphere.xyz, 1.0)) < -aSphere.w) {
                        gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
                        return;
                    }
                }
                gl_Position = uViewProjection * vec4(aSphere.xyz + vec3(aCorner * aSphere.w, 0.0), 1.0);
            }
            """;

    private static final String FRAGMENT_SHADER = """
            #version 410 core
            uniform vec4 uColor;
            out vec4 fragColor;
            void main() {
                fragColor = uColor;
            }
            """;

    private static final int SPHERE_BYTES = 4 * Float.BYTES;

    private final ShaderProgram program = new ShaderProgram(VERTEX_SHADER, FRAGMENT_SHADER);
    private final int vao = GL30.glGenVertexArrays();
    private final int corners = GL15.glGenBuffers();
    private final int indices = GL15.glGenBuffers();
    private final int instances = GL15.glGenBuffers();
    private final float[][] colors;
    private int drawCalls;

    /**
     * Erzeugt Shader, Quad-Geometrie und Instanzpuffer.
     *
     * @param colors RGBA je Material-Bucket
     */
    public GlInstancedBucketBackend(float[][] colors) {
        this.colors = colors.clone();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, corners);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, new float[] {-1, -1, 1, -1, 1, 1, -1, 1}, GL15.GL_STATIC_DRAW);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, 0, 0L);
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, indices);
        GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, new int[] {0, 1, 2, 0, 2, 3}, GL15.GL_STATIC_DRAW);
        GL20.glEnableVertexAttribArray(1);
        GL33.glVertexAttribDivisor(1, 1);
        GL30.glBindVertexArray(0);
    }

    /**
     * Lädt die Objekt-Kugeln in Slot-Reihenfolge ({@link IndirectCountSubmitter#firstSlot}).
     *
     * @param spheres {@code x, y, z, radius} je Slot
     */
    public void upload(float[] spheres) {
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, instances);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, spheres, GL15.GL_STATIC_DRAW);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    /**
     * Setzt Kamera und Frustum.
     *
     * @param viewProjection Matrix, spaltenweise
     * @param planes sechs Ebenen {@code nx, ny, nz, d}
     */
    public void setCamera(float[] viewProjection, float[] planes) {
        program.bind();
        program.setUniformMat4("uViewProjection", viewProjection);
        for (int i = 0; i < 6; i++) {
            program.setUniformVec4("uPlanes[" + i + "]", planes[4 * i], planes[4 * i + 1], planes[4 * i + 2],
                    planes[4 * i + 3]);
        }
        program.unbind();
    }

    @Override
    public void bindMaterial(int bucket) {
        program.bind();
        program.setUniformVec4("uColor", colors[bucket][0], colors[bucket][1], colors[bucket][2], colors[bucket][3]);
        GL30.glBindVertexArray(vao);
    }

    @Override
    public void drawIndexedIndirectCount(long commandByteOffset, long countByteOffset, int maxDrawCount, int stride) {
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, instances);
        GL20.glVertexAttribPointer(1, 4, GL11.GL_FLOAT, false, SPHERE_BYTES, commandByteOffset / stride * SPHERE_BYTES);
        GL31.glDrawElementsInstanced(GL11.GL_TRIANGLES, 6, GL11.GL_UNSIGNED_INT, 0L, maxDrawCount);
        drawCalls++;
    }

    /**
     * Anzahl ausgeführter GL-Draw-Aufrufe seit Erzeugung.
     *
     * @return Draw-Aufrufe
     */
    public int drawCalls() {
        return drawCalls;
    }

    @Override
    public void close() {
        GL30.glBindVertexArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GL30.glDeleteVertexArrays(vao);
        GL15.glDeleteBuffers(new int[] {corners, indices, instances});
        program.unbind();
        program.dispose();
    }
}

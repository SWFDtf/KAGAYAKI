package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.nio.IntBuffer;

/**
 * OpenGL-Umsetzung des Vertex-Pullings ({@code #4649}) für OpenGL 3.3/4.1 (kein SSBO, keine Geräteadressen): Vertex-,
 * Instanz- und Materialdaten liegen in Buffer-Texturen ({@code samplerBuffer}); der Draw-Aufruf nutzt ein VAO ganz
 * ohne aktivierte Vertex-Attribute. Das Ergebnis entspricht dem klassischen Attributpfad
 * ({@link VertexPulling#SHADE_GLSL}).
 *
 * <p>Muss auf dem Thread mit aktuellem OpenGL-Kontext benutzt werden.</p>
 */
public final class GlVertexPullingRenderer implements AutoCloseable {

    private final int program;
    private final int vao;
    private final int[] buffers = new int[4];
    private final int[] textures = new int[3];
    private final int uViewProj;
    private final int uLight;
    private int indexCount;
    private int instanceCount;

    /** Kompiliert die Shader und legt das (attributlose) VAO an. */
    public GlVertexPullingRenderer() {
        program = link(VertexPulling.GL_VERTEX_SHADER, VertexPulling.GL_FRAGMENT_SHADER);
        GL20.glUseProgram(program);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uVertices"), 0);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uInstances"), 1);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uMaterials"), 2);
        uViewProj = GL20.glGetUniformLocation(program, "uViewProj");
        uLight = GL20.glGetUniformLocation(program, "uLight");
        vao = GL30.glGenVertexArrays();
        for (int i = 0; i < buffers.length; i++) {
            buffers[i] = GL15.glGenBuffers();
        }
        for (int i = 0; i < textures.length; i++) {
            textures[i] = GL11.glGenTextures();
        }
    }

    /**
     * Kompiliert und linkt ein Shader-Paar; auch vom Referenzpfad der Tests genutzt.
     *
     * @param vertexSource Vertex-Shader
     * @param fragmentSource Fragment-Shader
     * @return Programm-Objekt
     */
    public static int link(String vertexSource, String fragmentSource) {
        int vs = compile(GL20.GL_VERTEX_SHADER, vertexSource);
        int fs = compile(GL20.GL_FRAGMENT_SHADER, fragmentSource);
        int p = GL20.glCreateProgram();
        GL20.glAttachShader(p, vs);
        GL20.glAttachShader(p, fs);
        GL20.glLinkProgram(p);
        if (GL20.glGetProgrami(p, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException("Link: " + GL20.glGetProgramInfoLog(p));
        }
        GL20.glDeleteShader(vs);
        GL20.glDeleteShader(fs);
        return p;
    }

    private static int compile(int type, String source) {
        int s = GL20.glCreateShader(type);
        GL20.glShaderSource(s, source);
        GL20.glCompileShader(s);
        if (GL20.glGetShaderi(s, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException("Shader: " + GL20.glGetShaderInfoLog(s));
        }
        return s;
    }

    /**
     * Lädt die Szene hoch.
     *
     * @param vertices Vertexdaten ({@link VertexPulling#VERTEX_FLOATS} Floats je Vertex)
     * @param indices Indexdaten
     * @param instances Instanzdaten ({@link VertexPulling#INSTANCE_FLOATS} Floats je Instanz)
     * @param materials Materialdaten ({@link VertexPulling#MATERIAL_FLOATS} Floats je Material)
     */
    public void upload(float[] vertices, int[] indices, float[] instances, float[] materials) {
        GL30.glBindVertexArray(vao);
        IntBuffer ib = MemoryUtil.memAllocInt(indices.length);
        ib.put(indices).flip();
        GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, buffers[3]);
        GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, ib, GL15.GL_STATIC_DRAW);
        MemoryUtil.memFree(ib);
        float[][] data = {vertices, instances, materials};
        for (int i = 0; i < 3; i++) {
            FloatBuffer fb = MemoryUtil.memAllocFloat(data[i].length);
            fb.put(data[i]).flip();
            GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, buffers[i]);
            GL15.glBufferData(GL31.GL_TEXTURE_BUFFER, fb, GL15.GL_STATIC_DRAW);
            MemoryUtil.memFree(fb);
            GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, textures[i]);
            GL31.glTexBuffer(GL31.GL_TEXTURE_BUFFER, GL30.GL_RGBA32F, buffers[i]);
        }
        GL30.glBindVertexArray(0);
        indexCount = indices.length;
        instanceCount = instances.length / VertexPulling.INSTANCE_FLOATS;
    }

    /**
     * Zeichnet alle Instanzen mit einem einzigen Instanced-Draw ohne Vertex-Attribute.
     *
     * @param viewProj Matrix spaltenweise (16 Floats)
     * @param light Lichtrichtung (3 Floats)
     */
    public void draw(float[] viewProj, float[] light) {
        GL20.glUseProgram(program);
        GL20.glUniformMatrix4fv(uViewProj, false, viewProj);
        GL20.glUniform3fv(uLight, light);
        for (int i = 0; i < 3; i++) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + i);
            GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, textures[i]);
        }
        GL30.glBindVertexArray(vao);
        GL31.glDrawElementsInstanced(GL11.GL_TRIANGLES, indexCount, GL11.GL_UNSIGNED_INT, 0L, instanceCount);
        GL30.glBindVertexArray(0);
    }

    /**
     * Zählt die aktivierten Vertex-Attribut-Arrays des Pulling-VAOs (muss 0 sein).
     *
     * @return Anzahl aktivierter Attribute
     */
    public int enabledVertexAttributeCount() {
        GL30.glBindVertexArray(vao);
        int count = 0;
        int max = GL11.glGetInteger(GL20.GL_MAX_VERTEX_ATTRIBS);
        for (int i = 0; i < max; i++) {
            count += GL20.glGetVertexAttribi(i, GL20.GL_VERTEX_ATTRIB_ARRAY_ENABLED) != 0 ? 1 : 0;
        }
        GL30.glBindVertexArray(0);
        return count;
    }

    /** Gibt alle GL-Objekte frei. */
    @Override
    public void close() {
        GL20.glDeleteProgram(program);
        GL30.glDeleteVertexArrays(vao);
        for (int b : buffers) {
            GL15.glDeleteBuffers(b);
        }
        GL11.glDeleteTextures(textures);
    }
}

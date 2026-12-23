package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;

/**
 * Blendshapes vollständig im Vertex-Shader ({@code #1688}): Deltas liegen einmalig in einem Texture-Buffer,
 * je Frame werden nur 64 Byte Gewichte in ein UBO geladen. Die CPU verarbeitet keine Vertices.
 */
public final class MorphTargetGpu implements AutoCloseable {

    /** Höchstzahl paralleler Targets. */
    public static final int MAX_TARGETS = 16;

    /** GLSL-Funktion {@code morphedPosition(base)}; nutzt {@code gl_VertexID}. */
    public static final String FUNCTION_GLSL = """
            uniform samplerBuffer uMorphDeltas;
            uniform int uVertexCount;
            layout(std140) uniform MorphWeights { vec4 uWeights[4]; };

            vec3 morphedPosition(vec3 base) {
                vec3 p = base;
                for (int t = 0; t < 16; t++) {
                    float w = uWeights[t / 4][t % 4];
                    if (w != 0.0) p += w * texelFetch(uMorphDeltas, t * uVertexCount + gl_VertexID).xyz;
                }
                return p;
            }
            """;

    private final int vertexCount;
    private final int targets;
    private final int buffer;
    private final int texture;
    private final int ubo;
    private final FloatBuffer weights = MemoryUtil.memCallocFloat(MAX_TARGETS);
    private long uploadedBytes;

    /**
     * Lädt die Deltas.
     *
     * @param deltas je Target {@code vertexCount·3} Werte (xyz)
     * @param vertexCount Vertices des Meshes
     */
    public MorphTargetGpu(float[][] deltas, int vertexCount) {
        if (deltas.length == 0 || deltas.length > MAX_TARGETS
                || (long) deltas.length * vertexCount > GL11.glGetInteger(GL31.GL_MAX_TEXTURE_BUFFER_SIZE)) {
            throw new IllegalArgumentException("1 bis 16 Targets innerhalb der Texture-Buffer-Grenze erwartet");
        }
        this.vertexCount = vertexCount;
        this.targets = deltas.length;
        float[] texels = new float[targets * vertexCount * 4];
        for (int t = 0; t < targets; t++) {
            for (int v = 0; v < vertexCount; v++) {
                System.arraycopy(deltas[t], v * 3, texels, (t * vertexCount + v) * 4, 3);
            }
        }
        buffer = GL15.glGenBuffers();
        GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, buffer);
        GL15.glBufferData(GL31.GL_TEXTURE_BUFFER, texels, GL15.GL_STATIC_DRAW);
        texture = GL11.glGenTextures();
        GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, texture);
        GL31.glTexBuffer(GL31.GL_TEXTURE_BUFFER, GL30.GL_RGBA32F, buffer);
        ubo = GL15.glGenBuffers();
        GL15.glBindBuffer(GL31.GL_UNIFORM_BUFFER, ubo);
        GL15.glBufferData(GL31.GL_UNIFORM_BUFFER, weights, GL15.GL_DYNAMIC_DRAW);
    }

    /**
     * Setzt die Gewichte des Frames.
     *
     * @param values Gewichte je Target; fehlende sind {@code 0}
     */
    public void setWeights(float[] values) {
        if (values.length > targets) {
            throw new IllegalArgumentException("zu viele Gewichte");
        }
        for (int i = 0; i < MAX_TARGETS; i++) {
            weights.put(i, i < values.length ? values[i] : 0f);
        }
        GL15.glBindBuffer(GL31.GL_UNIFORM_BUFFER, ubo);
        GL15.glBufferSubData(GL31.GL_UNIFORM_BUFFER, 0, weights);
        uploadedBytes += MAX_TARGETS * Float.BYTES;
    }

    /**
     * Bindet Deltas und Gewichte für das aktive Programm.
     *
     * @param program Programm mit {@link #FUNCTION_GLSL}
     * @param textureUnit freie Textureinheit für den Texture-Buffer
     */
    public void bind(int program, int textureUnit) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + textureUnit);
        GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, texture);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uMorphDeltas"), textureUnit);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uVertexCount"), vertexCount);
        GL31.glUniformBlockBinding(program, GL31.glGetUniformBlockIndex(program, "MorphWeights"), 0);
        GL30.glBindBufferBase(GL31.GL_UNIFORM_BUFFER, 0, ubo);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
    }

    /**
     * Liefert: seit Erzeugung je Frame hochgeladene Bytes (nur Gewichte).
     *
     * @return seit Erzeugung je Frame hochgeladene Bytes (nur Gewichte)
     */
    public long uploadedBytes() {
        return uploadedBytes;
    }

    @Override
    public void close() {
        GL11.glDeleteTextures(texture);
        GL15.glDeleteBuffers(buffer);
        GL15.glDeleteBuffers(ubo);
        MemoryUtil.memFree(weights);
    }
}

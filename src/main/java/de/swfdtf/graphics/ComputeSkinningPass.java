package de.swfdtf.graphics;

import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL42;
import org.lwjgl.opengl.GL43;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;

/**
 * GPU-Skinning in einen gemeinsamen Ausgabe-Buffer ({@code #4833}), den nachfolgende Pässe (Raster, Schatten)
 * als Vertex-Buffer lesen. Alle Charaktere teilen sich ein Mesh und haben je eine eigene Bone-Palette.
 *
 * <p>Ab OpenGL 4.3 läuft ein Compute-Shader ({@link Backend#COMPUTE}). Darunter (z. B. macOS, 4.1) dient ein
 * Vertex-Shader mit Transform Feedback als Ersatz ({@link Backend#TRANSFORM_FEEDBACK}). Der Compute-Pfad ist
 * mangels Hardware nicht getestet. Ohne GPU liefert {@link #skinCpu} dieselben Werte.</p>
 *
 * <p>Eingabe je Vertex: {@value #INPUT_FLOATS} Floats (Position 3, Normale 3, Bone-Indizes 4, Gewichte 4).
 * Ausgabe je Vertex: {@value #OUTPUT_FLOATS} Floats (Position 3, Normale 3, nicht normalisiert); Vertex
 * {@code v} des Charakters {@code c} liegt an Index {@code c · vertexCount + v}.</p>
 */
public final class ComputeSkinningPass implements AutoCloseable {

    /** Floats je Eingabe-Vertex. */
    public static final int INPUT_FLOATS = 14;
    /** Floats je Ausgabe-Vertex. */
    public static final int OUTPUT_FLOATS = 6;

    /** Verwendeter GPU-Pfad. */
    public enum Backend {
        /** Compute-Shader (OpenGL 4.3). */
        COMPUTE,
        /** Vertex-Shader mit Transform Feedback (OpenGL 3.3). */
        TRANSFORM_FEEDBACK
    }

    private static final String VERTEX = """
            #version 330 core
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec4 aBones;
            layout(location = 3) in vec4 aWeights;
            uniform samplerBuffer uPalette;
            uniform int uBoneCount;
            out vec3 oPos;
            out vec3 oNormal;
            mat4 bone(float index) {
                int t = (gl_InstanceID * uBoneCount + int(index)) * 4;
                return mat4(texelFetch(uPalette, t), texelFetch(uPalette, t + 1),
                            texelFetch(uPalette, t + 2), texelFetch(uPalette, t + 3));
            }
            void main() {
                mat4 m = bone(aBones.x) * aWeights.x + bone(aBones.y) * aWeights.y
                       + bone(aBones.z) * aWeights.z + bone(aBones.w) * aWeights.w;
                oPos = (m * vec4(aPos, 1.0)).xyz;
                oNormal = mat3(m) * aNormal;
            }
            """;

    private static final String COMPUTE = """
            #version 430 core
            layout(local_size_x = 64) in;
            layout(std430, binding = 0) readonly buffer Mesh { float mesh[]; };
            layout(std430, binding = 1) readonly buffer Palette { mat4 palette[]; };
            layout(std430, binding = 2) writeonly buffer Skinned { float skinned[]; };
            uniform int uBoneCount;
            uniform int uVertexCount;
            void main() {
                int v = int(gl_GlobalInvocationID.x);
                if (v >= uVertexCount) {
                    return;
                }
                int c = int(gl_GlobalInvocationID.y);
                int i = v * 14;
                int base = c * uBoneCount;
                mat4 m = palette[base + int(mesh[i + 6])] * mesh[i + 10]
                       + palette[base + int(mesh[i + 7])] * mesh[i + 11]
                       + palette[base + int(mesh[i + 8])] * mesh[i + 12]
                       + palette[base + int(mesh[i + 9])] * mesh[i + 13];
                vec3 p = (m * vec4(mesh[i], mesh[i + 1], mesh[i + 2], 1.0)).xyz;
                vec3 n = mat3(m) * vec3(mesh[i + 3], mesh[i + 4], mesh[i + 5]);
                int o = (c * uVertexCount + v) * 6;
                skinned[o] = p.x;
                skinned[o + 1] = p.y;
                skinned[o + 2] = p.z;
                skinned[o + 3] = n.x;
                skinned[o + 4] = n.y;
                skinned[o + 5] = n.z;
            }
            """;

    private final Backend backend;
    private final int vertexCount;
    private final int boneCount;
    private final int characterCount;
    private final int program;
    private final int meshBuffer;
    private final int paletteBuffer;
    private final int outputBuffer;
    private final int vertexArray;
    private final int paletteTexture;

    /**
     * Legt die GPU-Ressourcen an (aktueller GL-Kontext erforderlich).
     *
     * @param mesh gemeinsames Mesh ({@value #INPUT_FLOATS} Floats je Vertex)
     * @param boneCount Bones je Palette
     * @param characterCount Anzahl Charaktere
     * @throws IllegalArgumentException bei inkonsistenten Größen
     * @throws IllegalStateException bei Shader-Fehlern
     */
    public ComputeSkinningPass(float[] mesh, int boneCount, int characterCount) {
        long outputBytes = (long) (mesh.length / INPUT_FLOATS) * characterCount * OUTPUT_FLOATS * Float.BYTES;
        if (mesh.length == 0 || mesh.length % INPUT_FLOATS != 0 || boneCount < 1 || characterCount < 1
                || outputBytes > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Inkonsistente Skinning-Größen");
        }
        this.vertexCount = mesh.length / INPUT_FLOATS;
        this.boneCount = boneCount;
        this.characterCount = characterCount;
        this.backend = GL.getCapabilities().OpenGL43 ? Backend.COMPUTE : Backend.TRANSFORM_FEEDBACK;
        this.program = backend == Backend.COMPUTE ? link(GL43.GL_COMPUTE_SHADER, COMPUTE)
                : link(GL20.GL_VERTEX_SHADER, VERTEX);
        this.meshBuffer = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, meshBuffer);
        FloatBuffer data = MemoryUtil.memAllocFloat(mesh.length);
        data.put(mesh).flip();
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, data, GL15.GL_STATIC_DRAW);
        MemoryUtil.memFree(data);
        this.paletteBuffer = GL15.glGenBuffers();
        GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, paletteBuffer);
        GL15.glBufferData(GL31.GL_TEXTURE_BUFFER, (long) characterCount * boneCount * 16 * Float.BYTES,
                GL15.GL_STREAM_DRAW);
        this.outputBuffer = GL15.glGenBuffers();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, outputBuffer);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, outputBytes, GL15.GL_DYNAMIC_COPY);
        if (backend == Backend.TRANSFORM_FEEDBACK) {
            this.paletteTexture = GL11.glGenTextures();
            GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, paletteTexture);
            GL31.glTexBuffer(GL31.GL_TEXTURE_BUFFER, GL30.GL_RGBA32F, paletteBuffer);
            this.vertexArray = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vertexArray);
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, meshBuffer);
            int[] sizes = {3, 3, 4, 4};
            long offset = 0;
            for (int i = 0; i < sizes.length; i++) {
                GL20.glEnableVertexAttribArray(i);
                GL20.glVertexAttribPointer(i, sizes[i], GL11.GL_FLOAT, false, INPUT_FLOATS * Float.BYTES, offset);
                offset += (long) sizes[i] * Float.BYTES;
            }
            GL30.glBindVertexArray(0);
        } else {
            this.paletteTexture = 0;
            this.vertexArray = 0;
        }
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    /**
     * Lädt die Skinning-Matrizen aller Charaktere.
     *
     * @param palettes {@code characterCount · boneCount · 16} Floats, spaltenweise
     * @throws IllegalArgumentException bei falscher Länge
     */
    public void uploadPalettes(float[] palettes) {
        if (palettes.length != characterCount * boneCount * 16) {
            throw new IllegalArgumentException("Falsche Palettengröße");
        }
        GL15.glBindBuffer(GL31.GL_TEXTURE_BUFFER, paletteBuffer);
        GL15.glBufferSubData(GL31.GL_TEXTURE_BUFFER, 0, palettes);
    }

    /** Skinnt alle Charaktere in den Ausgabe-Buffer. */
    public void execute() {
        GL20.glUseProgram(program);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uBoneCount"), boneCount);
        if (backend == Backend.COMPUTE) {
            GL20.glUniform1i(GL20.glGetUniformLocation(program, "uVertexCount"), vertexCount);
            GL30.glBindBufferBase(GL43.GL_SHADER_STORAGE_BUFFER, 0, meshBuffer);
            GL30.glBindBufferBase(GL43.GL_SHADER_STORAGE_BUFFER, 1, paletteBuffer);
            GL30.glBindBufferBase(GL43.GL_SHADER_STORAGE_BUFFER, 2, outputBuffer);
            GL43.glDispatchCompute((vertexCount + 63) / 64, characterCount, 1);
            GL42.glMemoryBarrier(GL42.GL_VERTEX_ATTRIB_ARRAY_BARRIER_BIT | GL43.GL_SHADER_STORAGE_BARRIER_BIT);
        } else {
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL31.GL_TEXTURE_BUFFER, paletteTexture);
            GL20.glUniform1i(GL20.glGetUniformLocation(program, "uPalette"), 0);
            GL30.glBindVertexArray(vertexArray);
            GL30.glBindBufferBase(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, outputBuffer);
            GL11.glEnable(GL30.GL_RASTERIZER_DISCARD);
            GL30.glBeginTransformFeedback(GL11.GL_POINTS);
            GL31.glDrawArraysInstanced(GL11.GL_POINTS, 0, vertexCount, characterCount);
            GL30.glEndTransformFeedback();
            GL11.glDisable(GL30.GL_RASTERIZER_DISCARD);
            GL30.glBindBufferBase(GL30.GL_TRANSFORM_FEEDBACK_BUFFER, 0, 0);
            GL30.glBindVertexArray(0);
        }
        GL20.glUseProgram(0);
    }

    /**
     * Liefert den verwendeten Pfad.
     *
     * @return Backend
     */
    public Backend backend() {
        return backend;
    }

    /**
     * Liefert den Ausgabe-Buffer (Stride {@code OUTPUT_FLOATS · 4} Bytes) für nachfolgende Pässe.
     *
     * @return GL-Buffer-Name
     */
    public int outputBuffer() {
        return outputBuffer;
    }

    /**
     * CPU-Referenz und Headless-Ersatz: skinnt ein Mesh mit einer Palette.
     *
     * @param mesh Mesh ({@value #INPUT_FLOATS} Floats je Vertex)
     * @param palette Skinning-Matrizen
     * @param paletteOffset Startindex der Palette dieses Charakters
     * @param out Ziel ({@value #OUTPUT_FLOATS} Floats je Vertex)
     * @param outOffset Startindex im Ziel
     */
    public static void skinCpu(float[] mesh, float[] palette, int paletteOffset, float[] out, int outOffset) {
        float[] m = new float[16];
        for (int v = 0; v < mesh.length / INPUT_FLOATS; v++) {
            int i = v * INPUT_FLOATS;
            for (int k = 0; k < 16; k++) {
                float sum = 0f;
                for (int j = 0; j < 4; j++) {
                    sum += palette[paletteOffset + (int) mesh[i + 6 + j] * 16 + k] * mesh[i + 10 + j];
                }
                m[k] = sum;
            }
            int o = outOffset + v * OUTPUT_FLOATS;
            for (int r = 0; r < 3; r++) {
                out[o + r] = m[r] * mesh[i] + m[4 + r] * mesh[i + 1] + m[8 + r] * mesh[i + 2] + m[12 + r];
                out[o + 3 + r] = m[r] * mesh[i + 3] + m[4 + r] * mesh[i + 4] + m[8 + r] * mesh[i + 5];
            }
        }
    }

    @Override
    public void close() {
        GL20.glDeleteProgram(program);
        GL15.glDeleteBuffers(meshBuffer);
        GL15.glDeleteBuffers(paletteBuffer);
        GL15.glDeleteBuffers(outputBuffer);
        if (backend == Backend.TRANSFORM_FEEDBACK) {
            GL11.glDeleteTextures(paletteTexture);
            GL30.glDeleteVertexArrays(vertexArray);
        }
    }

    private static int link(int type, String source) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException("Skinning-Shader: " + GL20.glGetShaderInfoLog(shader));
        }
        int program = GL20.glCreateProgram();
        GL20.glAttachShader(program, shader);
        if (type == GL20.GL_VERTEX_SHADER) {
            GL30.glTransformFeedbackVaryings(program, new CharSequence[] {"oPos", "oNormal"},
                    GL30.GL_INTERLEAVED_ATTRIBS);
        }
        GL20.glLinkProgram(program);
        GL20.glDeleteShader(shader);
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) == GL11.GL_FALSE) {
            throw new IllegalStateException("Skinning-Link: " + GL20.glGetProgramInfoLog(program));
        }
        return program;
    }
}

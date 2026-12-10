package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

/**
 * GPU-Normal- und Tangent-Map-Generator für Terrain-Kacheln ({@code #3834}).
 *
 * <p>Die R16-Höhenkarte wird als {@code GL_R16}-Textur (vom GL auf {@code [0, 1]} normalisiert) hochgeladen; ein
 * Vollbild-Fragment-Pass mit Sobel-Filter ({@link HeightmapNormals}) schreibt Normalen {@code (nx, nz)} und Tangenten
 * {@code (tx, ty)} in zwei {@code RG16F}-Ziele. Weil die 16-Bit-Höhen ohne Zwischenquantisierung (kein 8-Bit-Schritt)
 * in 32-Bit-Gleitkomma gefiltert werden, zeigen die Normalen keine Treppen. Auf OpenGL 4.1 (macOS) gibt es keine
 * Compute-Shader; der Fragment-Pass ist deshalb die äquivalente GPGPU-Umsetzung, ein echter Compute-Pfad
 * (GL ≥ 4.3) ist nicht implementiert. Benötigt einen aktuellen GL-Kontext (3.3 Core oder neuer).</p>
 */
public final class GlHeightmapNormalBaker implements AutoCloseable {

    private static final String VERTEX = """
            #version 330 core
            void main() {
                vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uHeights;
            uniform float uSlopeScale;
            layout(location = 0) out vec2 oNormal;
            layout(location = 1) out vec2 oTangent;

            float h(ivec2 p, ivec2 size) {
                return texelFetch(uHeights, clamp(p, ivec2(0), size - 1), 0).r;
            }

            void main() {
                ivec2 p = ivec2(gl_FragCoord.xy);
                ivec2 size = textureSize(uHeights, 0);
                float tl = h(p + ivec2(-1, -1), size);
                float t = h(p + ivec2(0, -1), size);
                float tr = h(p + ivec2(1, -1), size);
                float l = h(p + ivec2(-1, 0), size);
                float r = h(p + ivec2(1, 0), size);
                float bl = h(p + ivec2(-1, 1), size);
                float b = h(p + ivec2(0, 1), size);
                float br = h(p + ivec2(1, 1), size);
                float dx = ((br + 2.0 * r + tr) - (bl + 2.0 * l + tl)) * uSlopeScale;
                float dz = ((bl + 2.0 * b + br) - (tl + 2.0 * t + tr)) * uSlopeScale;
                oNormal = vec2(-dx, -dz) * inversesqrt(dx * dx + 1.0 + dz * dz);
                oTangent = vec2(1.0, dx) * inversesqrt(1.0 + dx * dx);
            }
            """;

    private final int program;
    private final int vao;

    /**
     * Kompiliert den Bake-Shader.
     */
    public GlHeightmapNormalBaker() {
        int vs = compile(GL20.GL_VERTEX_SHADER, VERTEX);
        int fs = compile(GL20.GL_FRAGMENT_SHADER, FRAGMENT);
        program = GL20.glCreateProgram();
        GL20.glAttachShader(program, vs);
        GL20.glAttachShader(program, fs);
        GL20.glLinkProgram(program);
        GL20.glDeleteShader(vs);
        GL20.glDeleteShader(fs);
        if (GL20.glGetProgrami(program, GL20.GL_LINK_STATUS) != GL11.GL_TRUE) {
            throw new IllegalStateException("Normal-Baker nicht linkbar: " + GL20.glGetProgramInfoLog(program));
        }
        vao = GL30.glGenVertexArrays();
    }

    private static int compile(int type, String source) {
        int shader = GL20.glCreateShader(type);
        GL20.glShaderSource(shader, source);
        GL20.glCompileShader(shader);
        if (GL20.glGetShaderi(shader, GL20.GL_COMPILE_STATUS) != GL11.GL_TRUE) {
            throw new IllegalStateException("Normal-Baker nicht kompilierbar: " + GL20.glGetShaderInfoLog(shader));
        }
        return shader;
    }

    /**
     * Ergebnis eines Bake-Laufs.
     *
     * @param normalTexture  {@code RG16F}-Textur mit {@code (nx, nz)}
     * @param tangentTexture {@code RG16F}-Textur mit {@code (tx, ty)}
     * @param width          Breite in Texeln
     * @param height         Höhe in Texeln
     */
    public record Result(int normalTexture, int tangentTexture, int width, int height) {
    }

    /**
     * Lädt rohe R16-Daten als {@code GL_R16}-Textur hoch (das GL normalisiert auf {@code [0, 1]}).
     *
     * @param raw    {@code width · height · 2} Bytes ab {@code position()}, Byte-Reihenfolge der Plattform
     *               (little-endian)
     * @param width  Breite
     * @param height Höhe
     * @return Textur-ID
     */
    public int uploadR16(ByteBuffer raw, int width, int height) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 2);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R16, width, height, 0, GL11.GL_RED, GL11.GL_UNSIGNED_SHORT,
                raw);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        setNearestClamp();
        return tex;
    }

    /**
     * Lädt Gleitkomma-Höhen (z. B. aus EXR) als {@code R32F}-Textur hoch.
     *
     * @param heights {@code width · height} Werte
     * @param width   Breite
     * @param height  Höhe
     * @return Textur-ID
     */
    public int uploadFloat(FloatBuffer heights, int width, int height) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R32F, width, height, 0, GL11.GL_RED, GL11.GL_FLOAT, heights);
        setNearestClamp();
        return tex;
    }

    private static void setNearestClamp() {
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL13.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL13.GL_CLAMP_TO_EDGE);
    }

    /**
     * Backt Normal- und Tangent-Map einer Höhentextur. Der Aufruf ändert Framebuffer-Bindung und Viewport; die
     * Bindungen werden nicht wiederhergestellt.
     *
     * @param heightTexture {@code GL_R16}- oder {@code R32F}-Textur aus {@link #uploadR16}/{@link #uploadFloat}
     * @param width         Breite
     * @param height        Höhe
     * @param spacing       Sample-Abstand in Metern
     * @param heightScale   Höhe in Metern, die dem Texturwert {@code 1.0} entspricht
     * @return die beiden neu angelegten Zieltexturen (Besitz beim Aufrufer)
     */
    public Result bake(int heightTexture, int width, int height, double spacing, double heightScale) {
        int normal = rg16f(width, height);
        int tangent = rg16f(width, height);
        int fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, normal, 0);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT1, GL11.GL_TEXTURE_2D, tangent, 0);
        GL20.glDrawBuffers(new int[] {GL30.GL_COLOR_ATTACHMENT0, GL30.GL_COLOR_ATTACHMENT1});
        if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException("Normal-Baker: Framebuffer unvollständig");
        }
        GL11.glViewport(0, 0, width, height);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        GL20.glUseProgram(program);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, heightTexture);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uHeights"), 0);
        GL20.glUniform1f(GL20.glGetUniformLocation(program, "uSlopeScale"), (float) (heightScale / (8.0 * spacing)));
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        GL30.glBindVertexArray(0);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        GL30.glDeleteFramebuffers(fbo);
        return new Result(normal, tangent, width, height);
    }

    private static int rg16f(int width, int height) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RG16F, width, height, 0, GL30.GL_RG, GL11.GL_FLOAT,
                (FloatBuffer) null);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL13.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL13.GL_CLAMP_TO_EDGE);
        return tex;
    }

    @Override
    public void close() {
        GL20.glDeleteProgram(program);
        GL30.glDeleteVertexArrays(vao);
    }
}

package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Echter OpenGL-Pfad (GL 3.3 Core, läuft auch auf macOS 4.1) des 2D-Deferred-G-Buffers ({@code #1423}).
 *
 * <p>Legt ein Framebuffer-Objekt mit den vier Color-Attachments aus
 * {@link Deferred2DRenderer#ATTACHMENT_FORMATS} an ({@code RGBA8}, {@code RGBA16}, {@code RGBA8},
 * {@code RGBA16F}) und führt den Geometrie-Pass mit {@link Deferred2DRenderer#GEOMETRY_VERTEX_SHADER_GLSL} und
 * {@link Deferred2DRenderer#GEOMETRY_FRAGMENT_SHADER_GLSL} aus: {@code glDrawBuffers} aktiviert alle vier
 * Attachments, jedes Fragment schreibt sie gleichzeitig (MRT). Materialien werden aus einem
 * {@link Deferred2DRenderer.SurfaceSampler} in GPU-Texturen gebacken; die Normal-/Höhen-Textur ist ebenfalls
 * {@code RGBA16}, damit flache Normalengradienten nicht schon in der Quelle quantisiert werden.</p>
 *
 * <p>Ohne Tiefentest (Zeichenreihenfolge = Sichtbarkeit). Pixelzeile {@code y} liegt in Framebuffer-Zeile
 * {@code y} (Projektion {@code y = 0} unten), damit Rücklesungen direkt mit der CPU-Referenz vergleichbar sind.
 * Alle Methoden verlangen einen aktuellen GL-Kontext.</p>
 */
public final class Deferred2DGlRenderer implements AutoCloseable {

    /**
     * In GPU-Texturen gebackenes Material (je eine Textur pro G-Buffer-Kanalgruppe).
     *
     * @param albedo       {@code RGBA8}-Albedo-Textur
     * @param normalHeight {@code RGBA16}-Normalen-/Höhen-Textur
     * @param material     {@code RGBA8}-Roughness/Metallic/Specular-Textur
     * @param emission     {@code RGBA16F}-Emissions-Textur
     */
    public record GlMaterial(int albedo, int normalHeight, int material, int emission) {
    }

    /**
     * Sprite für den GPU-Geometrie-Pass.
     *
     * @param x        linke Kante in Pixeln
     * @param y        obere Kante in Pixeln
     * @param width    Breite in Pixeln
     * @param height   Höhe in Pixeln
     * @param depth    Ebene/Tiefe (landet in Attachment 3, Kanal A)
     * @param material gebackenes Material
     */
    public record GlSprite(float x, float y, float width, float height, float depth, GlMaterial material) {

        /**
         * Validiert das Sprite.
         *
         * @param x        linke Kante
         * @param y        obere Kante
         * @param width    Breite
         * @param height   Höhe
         * @param depth    Tiefe
         * @param material Material
         */
        public GlSprite {
            Objects.requireNonNull(material, "material");
        }
    }

    private final int width;
    private final int height;
    private final int fbo;
    private final int[] attachments = new int[Deferred2DRenderer.ATTACHMENT_COUNT];
    private final ShaderProgram program;
    private final int vao;
    private final int vbo;
    private int lastDrawCalls;
    private int lastPasses;

    /**
     * Erzeugt FBO, Attachments, Shader und Quad-Geometrie.
     *
     * @param width  Breite in Pixeln
     * @param height Höhe in Pixeln
     * @throws IllegalArgumentException bei nicht positiven Abmessungen
     * @throws IllegalStateException    wenn das FBO unvollständig ist
     */
    public Deferred2DGlRenderer(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Ungültige G-Buffer-Größe " + width + "x" + height);
        }
        this.width = width;
        this.height = height;
        this.fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        for (int a = 0; a < attachments.length; a++) {
            GpuTextureFormat format = Deferred2DRenderer.ATTACHMENT_FORMATS.get(a);
            attachments[a] = createTexture(width, height, format.glInternalFormat(), GL11.GL_FLOAT, 0L,
                    GL11.GL_NEAREST);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0 + a, GL11.GL_TEXTURE_2D,
                    attachments[a], 0);
        }
        int status = GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        if (status != GL30.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException("G-Buffer-FBO unvollständig: 0x" + Integer.toHexString(status));
        }
        this.program = new ShaderProgram(Deferred2DRenderer.GEOMETRY_VERTEX_SHADER_GLSL,
                Deferred2DRenderer.GEOMETRY_FRAGMENT_SHADER_GLSL);
        this.vao = GL30.glGenVertexArrays();
        this.vbo = GL15.glGenBuffers();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, vbo);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, new float[]{0, 0, 1, 0, 0, 1, 1, 1}, GL15.GL_STATIC_DRAW);
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, 0, 0L);
        GL30.glBindVertexArray(0);
    }

    /**
     * Liefert die GL-Textur eines Attachments.
     *
     * @param attachment {@code 0..3}
     * @return Texturname
     */
    public int attachmentTexture(int attachment) {
        return attachments[attachment];
    }

    /**
     * Backt ein Material aus einem Oberflächen-Sampler (Abtastung in Texelmitten).
     *
     * @param texWidth  Texturbreite
     * @param texHeight Texturhöhe
     * @param surface   Sampler (Layout {@link Deferred2DRenderer#SAMPLE_FLOATS})
     * @return gebackenes Material
     */
    public static GlMaterial bakeMaterial(int texWidth, int texHeight, Deferred2DRenderer.SurfaceSampler surface) {
        int n = texWidth * texHeight * 4;
        ByteBuffer albedo = MemoryUtil.memAlloc(n);
        ShortBuffer normal = MemoryUtil.memAllocShort(n);
        ByteBuffer mat = MemoryUtil.memAlloc(n);
        FloatBuffer emission = MemoryUtil.memAllocFloat(n);
        try {
            float[] s = new float[Deferred2DRenderer.SAMPLE_FLOATS];
            for (int y = 0; y < texHeight; y++) {
                for (int x = 0; x < texWidth; x++) {
                    Arrays.fill(s, 0.0f);
                    surface.sample((x + 0.5f) / texWidth, (y + 0.5f) / texHeight, s);
                    albedo.put((byte) Deferred2DRenderer.encodeUnorm8(s[Deferred2DRenderer.S_ALBEDO_R]))
                            .put((byte) Deferred2DRenderer.encodeUnorm8(s[Deferred2DRenderer.S_ALBEDO_G]))
                            .put((byte) Deferred2DRenderer.encodeUnorm8(s[Deferred2DRenderer.S_ALBEDO_B]))
                            .put((byte) Deferred2DRenderer.encodeUnorm8(s[Deferred2DRenderer.S_ALPHA]));
                    float nx = s[Deferred2DRenderer.S_NORMAL_X];
                    float ny = s[Deferred2DRenderer.S_NORMAL_Y];
                    float nz = s[Deferred2DRenderer.S_NORMAL_Z];
                    float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
                    if (len <= 0.0f) {
                        nx = 0.0f;
                        ny = 0.0f;
                        nz = 1.0f;
                        len = 1.0f;
                    }
                    normal.put((short) Deferred2DRenderer.encodeUnorm16(nx / len * 0.5f + 0.5f))
                            .put((short) Deferred2DRenderer.encodeUnorm16(ny / len * 0.5f + 0.5f))
                            .put((short) Deferred2DRenderer.encodeUnorm16(nz / len * 0.5f + 0.5f))
                            .put((short) Deferred2DRenderer.encodeUnorm16(s[Deferred2DRenderer.S_HEIGHT]));
                    mat.put((byte) Deferred2DRenderer.encodeUnorm8(s[Deferred2DRenderer.S_ROUGHNESS]))
                            .put((byte) Deferred2DRenderer.encodeUnorm8(s[Deferred2DRenderer.S_METALLIC]))
                            .put((byte) Deferred2DRenderer.encodeUnorm8(s[Deferred2DRenderer.S_SPECULAR]))
                            .put((byte) 0);
                    emission.put(s[Deferred2DRenderer.S_EMISSION_R]).put(s[Deferred2DRenderer.S_EMISSION_G])
                            .put(s[Deferred2DRenderer.S_EMISSION_B]).put(0.0f);
                }
            }
            albedo.flip();
            normal.flip();
            mat.flip();
            emission.flip();
            int albedoTex = createTexture(texWidth, texHeight, GpuTextureFormat.RGBA8.glInternalFormat(),
                    GL11.GL_UNSIGNED_BYTE, MemoryUtil.memAddress(albedo), GL11.GL_LINEAR);
            int normalTex = createTexture(texWidth, texHeight, GpuTextureFormat.RGBA16.glInternalFormat(),
                    GL11.GL_UNSIGNED_SHORT, MemoryUtil.memAddress(normal), GL11.GL_LINEAR);
            int matTex = createTexture(texWidth, texHeight, GpuTextureFormat.RGBA8.glInternalFormat(),
                    GL11.GL_UNSIGNED_BYTE, MemoryUtil.memAddress(mat), GL11.GL_LINEAR);
            int emissionTex = createTexture(texWidth, texHeight, GpuTextureFormat.RGBA16F.glInternalFormat(),
                    GL11.GL_FLOAT, MemoryUtil.memAddress(emission), GL11.GL_LINEAR);
            return new GlMaterial(albedoTex, normalTex, matTex, emissionTex);
        } finally {
            MemoryUtil.memFree(albedo);
            MemoryUtil.memFree(normal);
            MemoryUtil.memFree(mat);
            MemoryUtil.memFree(emission);
        }
    }

    /**
     * Gibt die Texturen eines Materials frei.
     *
     * @param material Material
     */
    public static void deleteMaterial(GlMaterial material) {
        GL11.glDeleteTextures(new int[]{material.albedo(), material.normalHeight(), material.material(),
            material.emission()});
    }

    /**
     * Geometrie-Pass: bindet das G-Buffer-FBO einmal, aktiviert alle vier Draw-Buffer, leert sie und zeichnet je
     * Sprite ein Quad.
     *
     * @param sprites Sprites in Zeichenreihenfolge
     * @return Anzahl der Draw-Calls (ein Quad pro Sprite)
     */
    public int geometryPass(List<GlSprite> sprites) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL20.glDrawBuffers(new int[]{GL30.GL_COLOR_ATTACHMENT0, GL30.GL_COLOR_ATTACHMENT1,
            GL30.GL_COLOR_ATTACHMENT2, GL30.GL_COLOR_ATTACHMENT3});
        GL11.glViewport(0, 0, width, height);
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glClearColor(0.0f, 0.0f, 0.0f, 0.0f);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        program.bind();
        program.setUniformMat4("uProjection", new float[]{
            2.0f / width, 0, 0, 0,
            0, 2.0f / height, 0, 0,
            0, 0, 1, 0,
            -1, -1, 0, 1});
        program.setUniformInt("uAlbedoMap", 0);
        program.setUniformInt("uNormalHeightMap", 1);
        program.setUniformInt("uMaterialMap", 2);
        program.setUniformInt("uEmissionMap", 3);
        GL30.glBindVertexArray(vao);
        int draws = 0;
        for (GlSprite s : sprites) {
            GlMaterial m = s.material();
            bindTexture(0, m.albedo());
            bindTexture(1, m.normalHeight());
            bindTexture(2, m.material());
            bindTexture(3, m.emission());
            program.setUniformVec4("uRect", s.x(), s.y(), s.width(), s.height());
            program.setUniformFloat("uDepth", s.depth());
            GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
            draws++;
        }
        GL30.glBindVertexArray(0);
        program.unbind();
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        lastDrawCalls = draws;
        lastPasses = 1;
        return draws;
    }

    /**
     * Liefert die Draw-Calls des letzten Geometrie-Passes.
     *
     * @return Anzahl
     */
    public int lastDrawCalls() {
        return lastDrawCalls;
    }

    /**
     * Liefert die Anzahl der FBO-Pässe des letzten Geometrie-Aufrufs (immer {@code 1}).
     *
     * @return Pässe
     */
    public int lastPasses() {
        return lastPasses;
    }

    /**
     * Liest ein Attachment als Gleitkommawerte zurück ({@code glReadPixels}, Zeile 0 = Pixelzeile 0).
     *
     * @param attachment {@code 0..3}
     * @return {@code width * height * 4} Werte
     */
    public float[] readAttachment(int attachment) {
        FloatBuffer buf = MemoryUtil.memAllocFloat(width * height * 4);
        try {
            readPixels(attachment, GL11.GL_FLOAT, MemoryUtil.memAddress(buf));
            float[] out = new float[width * height * 4];
            buf.get(out);
            return out;
        } finally {
            MemoryUtil.memFree(buf);
        }
    }

    /**
     * Liest ein Attachment als rohe 16-Bit-Werte zurück (für das {@code RGBA16}-Normalen-Attachment exakt).
     *
     * @param attachment {@code 0..3}
     * @return {@code width * height * 4} Werte {@code 0..65535}
     */
    public int[] readAttachmentUnorm16(int attachment) {
        ShortBuffer buf = MemoryUtil.memAllocShort(width * height * 4);
        try {
            readPixels(attachment, GL11.GL_UNSIGNED_SHORT, MemoryUtil.memAddress(buf));
            int[] out = new int[width * height * 4];
            for (int i = 0; i < out.length; i++) {
                out[i] = buf.get(i) & 0xFFFF;
            }
            return out;
        } finally {
            MemoryUtil.memFree(buf);
        }
    }

    private void readPixels(int attachment, int type, long address) {
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fbo);
        GL11.glReadBuffer(GL30.GL_COLOR_ATTACHMENT0 + attachment);
        GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
        GL11.nglReadPixels(0, 0, width, height, GL11.GL_RGBA, type, address);
        GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, 0);
    }

    private static void bindTexture(int unit, int texture) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
    }

    private static int createTexture(int w, int h, int internalFormat, int type, long address, int filter) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
        GL11.nglTexImage2D(GL11.GL_TEXTURE_2D, 0, internalFormat, w, h, 0, GL11.GL_RGBA, type,
                address);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        return tex;
    }

    @Override
    public void close() {
        program.dispose();
        GL15.glDeleteBuffers(vbo);
        GL30.glDeleteVertexArrays(vao);
        GL30.glDeleteFramebuffers(fbo);
        GL11.glDeleteTextures(attachments);
    }
}

package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL31;
import org.lwjgl.opengl.GL33;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;

/**
 * Echter OpenGL-Pfad (GL 3.3 Core) der MSDF/MTSDF-Textdarstellung ({@code #2625}).
 *
 * <p>Lädt {@link MsdfGlyphGenerator.MsdfBitmap}s als {@code RGBA16F}-Texturen ({@code GL_LINEAR}) hoch und zeichnet
 * beliebig viele Glyphen-Quads mit einem einzigen instanzierten Draw-Call; der Fragment-Shader ist
 * {@link MsdfGlyphGenerator#FRAGMENT_SHADER_GLSL} (Median-Rekonstruktion, bildschirmabhängiger Distanzbereich,
 * Outline und Drop-Shadow über den MTSDF-Alphakanal). Koordinaten in Pixeln, {@code y = 0} unten (Framebuffer-
 * Zeile {@code y}). Alle Methoden verlangen einen aktuellen GL-Kontext.</p>
 */
public final class MsdfTextGlRenderer implements AutoCloseable {

    /** Floats je Glyphen-Instanz: Rechteck {@code (x, y, w, h)} und UV-Rechteck {@code (u0, v0, u1, v1)}. */
    public static final int INSTANCE_FLOATS = 8;

    /** GLSL-3.30-Vertex-Shader für instanzierte Glyphen-Quads. */
    public static final String VERTEX_SHADER_GLSL = """
            #version 330 core
            layout(location = 0) in vec4 aRect;
            layout(location = 1) in vec4 aUv;
            uniform vec2 uViewport;
            out vec2 v_uv;

            void main() {
                vec2 corner = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1));
                vec2 p = aRect.xy + corner * aRect.zw;
                v_uv = mix(aUv.xy, aUv.zw, corner);
                gl_Position = vec4(p / uViewport * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    private final ShaderProgram program;
    private final int vao;
    private final int instanceBuffer;
    private final int maxGlyphs;
    private final FloatBuffer staging;
    private int lastDrawCalls;

    /**
     * Erzeugt Shader, VAO und Instanzpuffer.
     *
     * @param maxGlyphs maximale Glyphen je Draw-Call
     * @throws IllegalArgumentException wenn {@code maxGlyphs < 1}
     */
    public MsdfTextGlRenderer(int maxGlyphs) {
        this(maxGlyphs, MsdfGlyphGenerator.FRAGMENT_SHADER_GLSL);
    }

    /**
     * Erzeugt Shader, VAO und Instanzpuffer mit eigenem Fragment-Shader (z. B. mit Leuchteffekt); der Shader
     * muss die Uniforms von {@link MsdfGlyphGenerator#FRAGMENT_SHADER_GLSL} und {@code v_uv} bereitstellen.
     *
     * @param maxGlyphs      maximale Glyphen je Draw-Call
     * @param fragmentShader GLSL-3.30-Fragment-Shader
     * @throws IllegalArgumentException wenn {@code maxGlyphs < 1}
     */
    public MsdfTextGlRenderer(int maxGlyphs, String fragmentShader) {
        if (maxGlyphs < 1) {
            throw new IllegalArgumentException("maxGlyphs < 1");
        }
        this.maxGlyphs = maxGlyphs;
        this.program = new ShaderProgram(VERTEX_SHADER_GLSL, fragmentShader);
        this.staging = MemoryUtil.memAllocFloat(maxGlyphs * INSTANCE_FLOATS);
        this.vao = GL30.glGenVertexArrays();
        this.instanceBuffer = GL15.glGenBuffers();
        GL30.glBindVertexArray(vao);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, instanceBuffer);
        GL15.glBufferData(GL15.GL_ARRAY_BUFFER, (long) maxGlyphs * INSTANCE_FLOATS * Float.BYTES,
                GL15.GL_DYNAMIC_DRAW);
        int stride = INSTANCE_FLOATS * Float.BYTES;
        GL20.glEnableVertexAttribArray(0);
        GL20.glVertexAttribPointer(0, 4, GL11.GL_FLOAT, false, stride, 0L);
        GL33.glVertexAttribDivisor(0, 1);
        GL20.glEnableVertexAttribArray(1);
        GL20.glVertexAttribPointer(1, 4, GL11.GL_FLOAT, false, stride, 4L * Float.BYTES);
        GL33.glVertexAttribDivisor(1, 1);
        GL30.glBindVertexArray(0);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    /**
     * Lädt ein MSDF als {@code RGBA16F}-Textur hoch (Zeile 0 unten = GL-Zeile 0).
     *
     * @param bitmap MSDF/MTSDF
     * @return GL-Texturname
     */
    public static int uploadRgba16f(MsdfGlyphGenerator.MsdfBitmap bitmap) {
        float[] channels = bitmap.channels();
        FloatBuffer data = MemoryUtil.memAllocFloat(channels.length);
        try {
            data.put(channels).flip();
            int tex = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
            GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_RGBA16F, bitmap.width(), bitmap.height(), 0,
                    GL11.GL_RGBA, GL11.GL_FLOAT, data);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
            return tex;
        } finally {
            MemoryUtil.memFree(data);
        }
    }

    /**
     * Setzt Distanzbereich und Stil (Füllung, Outline, Drop-Shadow) für folgende Draws.
     *
     * @param pxRange        Distanzbereich des MSDF in Texeln
     * @param textColor      Füllfarbe RGBA
     * @param outlineColor   Outline-Farbe RGBA
     * @param outlineWidth   Outline-Breite im normierten Distanzmaß ({@code 0} = keine)
     * @param shadowColor    Schattenfarbe RGBA
     * @param shadowOffsetU  Schattenversatz in UV (x)
     * @param shadowOffsetV  Schattenversatz in UV (y)
     * @param shadowSoftness Weichheit des Schattens im normierten Distanzmaß
     */
    public void setStyle(float pxRange, float[] textColor, float[] outlineColor, float outlineWidth,
                         float[] shadowColor, float shadowOffsetU, float shadowOffsetV, float shadowSoftness) {
        program.bind();
        program.setUniformInt("u_msdf", 0);
        program.setUniformFloat("u_pxRange", pxRange);
        program.setUniformVec4("u_textColor", textColor[0], textColor[1], textColor[2], textColor[3]);
        program.setUniformVec4("u_outlineColor", outlineColor[0], outlineColor[1], outlineColor[2],
                outlineColor[3]);
        program.setUniformFloat("u_outlineWidth", outlineWidth);
        program.setUniformVec4("u_shadowColor", shadowColor[0], shadowColor[1], shadowColor[2], shadowColor[3]);
        program.setUniformVec2("u_shadowOffset", shadowOffsetU, shadowOffsetV);
        program.setUniformFloat("u_shadowSoftness", shadowSoftness);
        program.unbind();
    }

    /**
     * Lädt Glyphen-Instanzen hoch und zeichnet sie mit genau einem instanzierten Draw-Call.
     *
     * @param texture   MSDF-(Atlas-)Textur
     * @param instances Instanzdaten ({@link #INSTANCE_FLOATS} je Glyphe)
     * @param count     Anzahl der Glyphen
     * @param viewportW Zielbreite in Pixeln
     * @param viewportH Zielhöhe in Pixeln
     * @throws IllegalArgumentException wenn {@code count} die Kapazität übersteigt
     */
    public void drawGlyphs(int texture, float[] instances, int count, int viewportW, int viewportH) {
        uploadGlyphs(instances, count);
        drawUploaded(texture, count, viewportW, viewportH);
    }

    /**
     * Lädt Glyphen-Instanzen in den Instanzpuffer (z. B. einmal je Textänderung).
     *
     * @param instances Instanzdaten ({@link #INSTANCE_FLOATS} je Glyphe)
     * @param count     Anzahl der Glyphen
     * @throws IllegalArgumentException wenn {@code count} die Kapazität übersteigt
     */
    public void uploadGlyphs(float[] instances, int count) {
        if (count < 0 || count > maxGlyphs) {
            throw new IllegalArgumentException("Glyphenzahl " + count + " außerhalb 0.." + maxGlyphs);
        }
        staging.clear();
        staging.put(instances, 0, count * INSTANCE_FLOATS).flip();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, instanceBuffer);
        GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, 0L, staging);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    /**
     * Zeichnet die zuvor hochgeladenen Glyphen mit genau einem instanzierten Draw-Call.
     *
     * @param texture   MSDF-(Atlas-)Textur
     * @param count     Anzahl der Glyphen (höchstens die zuletzt hochgeladenen)
     * @param viewportW Zielbreite in Pixeln
     * @param viewportH Zielhöhe in Pixeln
     */
    public void drawUploaded(int texture, int count, int viewportW, int viewportH) {
        program.bind();
        program.setUniformVec2("uViewport", viewportW, viewportH);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL30.glBindVertexArray(vao);
        GL31.glDrawArraysInstanced(GL11.GL_TRIANGLE_STRIP, 0, 4, count);
        GL30.glBindVertexArray(0);
        program.unbind();
        lastDrawCalls = 1;
    }

    /**
     * Liefert das Shader-Programm, um zusätzliche Uniforms eines eigenen Fragment-Shaders zu setzen.
     *
     * @return Shader-Programm
     */
    public ShaderProgram shader() {
        return program;
    }

    /**
     * Liefert die Draw-Calls des letzten {@link #drawGlyphs}-Aufrufs.
     *
     * @return Anzahl
     */
    public int lastDrawCalls() {
        return lastDrawCalls;
    }

    @Override
    public void close() {
        program.dispose();
        GL30.glDeleteVertexArrays(vao);
        GL15.glDeleteBuffers(instanceBuffer);
        MemoryUtil.memFree(staging);
    }
}

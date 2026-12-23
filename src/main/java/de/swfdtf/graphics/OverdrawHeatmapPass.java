package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.nio.FloatBuffer;

/**
 * Overdraw-Heatmap ({@code #1525}): Jeder Fragment-Schreibzugriff addiert 1 in ein {@code R16F}-Ziel (exakt bis
 * 2048); {@link #resolve} färbt die Zahl von Blau (1) über Cyan nach Weiß ({@code scaleMax}), 0 bleibt schwarz.
 */
public final class OverdrawHeatmapPass implements AutoCloseable {

    /** Fragment-Shader zum Zählen; mit beliebigem Vertex-Shader kombinierbar. */
    public static final String COUNT_FRAGMENT_GLSL = """
            #version 330 core
            out vec4 fragColor;
            void main() {
                fragColor = vec4(1.0, 0.0, 0.0, 0.0);
            }
            """;

    private static final String QUAD_VERTEX = """
            #version 330 core
            uniform vec4 uRect;
            out vec2 vUv;
            void main() {
                vec2 c = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1));
                vUv = c;
                gl_Position = vec4(uRect.xy + c * uRect.zw, 0.0, 1.0);
            }
            """;

    private static final String HEAT_FRAGMENT = """
            #version 330 core
            uniform sampler2D uCount;
            uniform float uMax;
            in vec2 vUv;
            out vec4 fragColor;
            void main() {
                float n = texture(uCount, vUv).r;
                float t = clamp((n - 1.0) / max(uMax - 1.0, 1.0), 0.0, 1.0);
                vec3 heat = t < 0.5 ? mix(vec3(0.0, 0.0, 1.0), vec3(0.0, 1.0, 1.0), t * 2.0)
                        : mix(vec3(0.0, 1.0, 1.0), vec3(1.0), t * 2.0 - 1.0);
                fragColor = vec4(n < 0.5 ? vec3(0.0) : heat, 1.0);
            }
            """;

    private final int width;
    private final int height;
    private final int texture;
    private final int fbo;
    private final int vao;
    private final ShaderProgram count;
    private final ShaderProgram heat;

    /**
     * Erzeugt das Zählziel (GL-Kontext erforderlich).
     *
     * @param width  Breite
     * @param height Höhe
     */
    public OverdrawHeatmapPass(int width, int height) {
        this.width = width;
        this.height = height;
        texture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R16F, width, height, 0, GL11.GL_RED, GL11.GL_FLOAT,
                (ByteBuffer) null);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
        vao = GL30.glGenVertexArrays();
        count = new ShaderProgram(QUAD_VERTEX, COUNT_FRAGMENT_GLSL);
        heat = new ShaderProgram(QUAD_VERTEX, HEAT_FRAGMENT);
    }

    /** Bindet und leert das Zählziel und aktiviert additives Blending. */
    public void begin() {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL11.glViewport(0, 0, width, height);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL30.glClearBufferfv(GL11.GL_COLOR, 0, new float[4]);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
    }

    /**
     * Zählt ein Rechteck in NDC.
     *
     * @param x links
     * @param y unten
     * @param w Breite
     * @param h Höhe
     */
    public void countQuad(float x, float y, float w, float h) {
        count.bind();
        count.setUniformVec4("uRect", x, y, w, h);
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
        GL30.glBindVertexArray(0);
        count.unbind();
    }

    /**
     * Liest die Zähler (Zeile 0 unten).
     *
     * @return {@code width * height} Werte
     */
    public float[] readCounts() {
        FloatBuffer data = MemoryUtil.memAllocFloat(width * height);
        try {
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, fbo);
            GL11.glPixelStorei(GL11.GL_PACK_ALIGNMENT, 1);
            GL11.glReadPixels(0, 0, width, height, GL11.GL_RED, GL11.GL_FLOAT, data);
            float[] out = new float[width * height];
            data.get(out);
            return out;
        } finally {
            MemoryUtil.memFree(data);
        }
    }

    /**
     * Zeichnet die Heatmap.
     *
     * @param targetFbo Ziel-Framebuffer
     * @param scaleMax  Zählwert, der Weiß ergibt
     */
    public void resolve(int targetFbo, float scaleMax) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFbo);
        GL11.glDisable(GL11.GL_BLEND);
        heat.bind();
        heat.setUniformVec4("uRect", -1, -1, 2, 2);
        heat.setUniformInt("uCount", 0);
        heat.setUniformFloat("uMax", scaleMax);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLE_STRIP, 0, 4);
        GL30.glBindVertexArray(0);
        heat.unbind();
    }

    @Override
    public void close() {
        count.dispose();
        heat.dispose();
        GL30.glDeleteVertexArrays(vao);
        GL30.glDeleteFramebuffers(fbo);
        GL11.glDeleteTextures(texture);
    }
}

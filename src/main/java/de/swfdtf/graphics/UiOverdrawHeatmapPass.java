package de.swfdtf.graphics;

import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;

/**
 * UI-Overdraw-Heatmap ({@code #1887}): {@link RenderPipeline2D#beginUiOverdraw} leitet alle UI-Quads hierher um; jedes
 * geschriebene Fragment zählt 1. {@link #resolve} färbt die Zahl von Blau (1x) über Grün und Gelb bis Rot
 * ({@code >= 6x}); Pixel ohne UI bleiben unverändert.
 */
public final class UiOverdrawHeatmapPass implements AutoCloseable {

    private static final String COUNT_VERTEX = """
            #version 330 core
            layout(location = 0) in vec2 aPos;
            uniform mat4 uProjection;
            uniform mat4 uModel;
            void main() {
                gl_Position = uProjection * uModel * vec4(aPos, 0.0, 1.0);
            }
            """;

    private static final String HEAT_VERTEX = """
            #version 330 core
            void main() {
                gl_Position = vec4(vec2((gl_VertexID << 1) & 2, gl_VertexID & 2) * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    private static final String HEAT_FRAGMENT = """
            #version 330 core
            uniform sampler2D uCount;
            out vec4 fragColor;
            void main() {
                float n = texelFetch(uCount, ivec2(gl_FragCoord.xy), 0).r;
                if (n < 0.5) {
                    discard;
                }
                float h = (1.0 - clamp((n - 1.0) / 5.0, 0.0, 1.0)) * 4.0;
                fragColor = vec4(clamp(vec3(2.0 - h, min(h, 4.0 - h), h - 2.0), 0.0, 1.0), 1.0);
            }
            """;

    private ShaderProgram count;
    private ShaderProgram heat;
    private int texture;
    private int fbo;
    private int vao;
    private int width;
    private int height;

    /** Erzeugt den Pass; GL-Objekte entstehen beim ersten {@link #begin}. */
    public UiOverdrawHeatmapPass() {
    }

    /** Bindet und leert das Zählziel in der Größe des Szenenziels und aktiviert additives Blending. */
    void begin(int targetWidth, int targetHeight) {
        ensure(targetWidth, targetHeight);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL30.glClearBufferfv(GL11.GL_COLOR, 0, new float[4]);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
    }

    /** Zählt ein Einheitsquad mit den Matrizen der Pipeline. */
    void count(Matrix4f projection, Matrix4f model, int quadVao) {
        count.bind();
        count.setUniformMat4("uProjection", projection);
        count.setUniformMat4("uModel", model);
        GL30.glBindVertexArray(quadVao);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 6);
    }

    /** Färbt das Ergebnis in den Ziel-Framebuffer und stellt das Premultiplied-Blending wieder her. */
    void resolve(int targetFbo) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFbo);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
        GL11.glDisable(GL11.GL_BLEND);
        heat.bind();
        heat.setUniformInt("uCount", 0);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL30.glBindVertexArray(vao);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        GL30.glBindVertexArray(0);
        heat.unbind();
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE_MINUS_SRC_ALPHA);
    }

    private void ensure(int w, int h) {
        if (count != null && w == width && h == height) {
            return;
        }
        close();
        width = w;
        height = h;
        count = new ShaderProgram(COUNT_VERTEX, OverdrawHeatmapPass.COUNT_FRAGMENT_GLSL);
        heat = new ShaderProgram(HEAT_VERTEX, HEAT_FRAGMENT);
        vao = GL30.glGenVertexArrays();
        texture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL30.GL_R16F, w, h, 0, GL11.GL_RED, GL11.GL_FLOAT,
                (ByteBuffer) null);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
    }

    @Override
    public void close() {
        if (count == null) {
            return;
        }
        count.dispose();
        heat.dispose();
        count = null;
        GL30.glDeleteVertexArrays(vao);
        GL30.glDeleteFramebuffers(fbo);
        GL11.glDeleteTextures(texture);
    }
}

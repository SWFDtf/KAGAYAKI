package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * Anamorpher Lichtstreifen ({@code #1495}): Spitzlichter über dem Schwellwert laufen durch eine reine
 * Breiten-Mip-Kette (Höhe bleibt), werden wieder hochgefiltert und getönt auf das Bild addiert.
 */
public final class AnamorphicFlarePass implements AutoCloseable {

    private static final String DOWN = """
            #version 330 core
            uniform sampler2D uSource;
            uniform float uThreshold;
            out vec4 fragColor;
            void main() {
                ivec2 p = ivec2(gl_FragCoord.xy);
                int last = textureSize(uSource, 0).x - 1;
                float weights[4] = float[](0.125, 0.375, 0.375, 0.125);
                vec3 sum = vec3(0.0);
                for (int i = 0; i < 4; i++) {
                    int x = clamp(p.x * 2 - 1 + i, 0, last);
                    vec3 c = texelFetch(uSource, ivec2(x, p.y), 0).rgb;
                    float peak = max(c.r, max(c.g, c.b));
                    sum += weights[i] * (uThreshold < 0.0 ? c : c * max(peak - uThreshold, 0.0) / max(peak, 1e-5));
                }
                fragColor = vec4(sum, 1.0);
            }
            """;

    private static final String UP = """
            #version 330 core
            uniform sampler2D uFine;
            uniform sampler2D uCoarse;
            uniform vec3 uTint;
            uniform vec2 uSize;
            out vec4 fragColor;
            void main() {
                vec2 uv = gl_FragCoord.xy / uSize;
                fragColor = vec4(texelFetch(uFine, ivec2(gl_FragCoord.xy), 0).rgb
                        + uTint * texture(uCoarse, uv).rgb, 1.0);
            }
            """;

    private final int width;
    private final int height;
    private final int levels;
    private final int down = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, DOWN);
    private final int up = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, UP);
    private final int vao = GL30.glGenVertexArrays();
    private final int[] downTex;
    private final int[] upTex;
    private final int[] downFbo;
    private final int[] upFbo;

    /**
     * Legt die Mip-Kette an.
     *
     * @param width  Breite der Quelle
     * @param height Höhe der Quelle
     * @param levels Anzahl der Halbierungen ({@code >= 1}); mehr Stufen ergeben längere Streifen
     */
    public AnamorphicFlarePass(int width, int height, int levels) {
        if (levels < 1 || (width >> levels) < 1) {
            throw new IllegalArgumentException("Ungültige Stufenzahl: " + levels);
        }
        this.width = width;
        this.height = height;
        this.levels = levels;
        downTex = new int[levels];
        upTex = new int[levels];
        downFbo = new int[levels];
        upFbo = new int[levels];
        for (int i = 0; i < levels; i++) {
            downTex[i] = texture(width >> (i + 1));
            downFbo[i] = framebuffer(downTex[i]);
            upTex[i] = texture(width >> (i + 1));
            upFbo[i] = framebuffer(upTex[i]);
        }
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
    }

    private int texture(int w) {
        int tex = VfxGlSupport.floatTexture(GL30.GL_RGBA16F, w, height, GL11.GL_RGBA);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        return tex;
    }

    private static int framebuffer(int texture) {
        int fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
        return fbo;
    }

    /**
     * Schreibt Quelle plus getönte Streifen ins Ziel.
     *
     * @param sourceTexture HDR-Quelle in voller Größe
     * @param targetFbo     Ziel-Framebuffer in voller Größe
     * @param threshold     Helligkeitsschwelle
     * @param tintR         Tönung Rot
     * @param tintG         Tönung Grün
     * @param tintB         Tönung Blau
     */
    public void render(int sourceTexture, int targetFbo, float threshold, float tintR, float tintG, float tintB) {
        GL11.glDisable(GL11.GL_BLEND);
        GL30.glBindVertexArray(vao);
        GL20.glUseProgram(down);
        GL20.glUniform1i(GL20.glGetUniformLocation(down, "uSource"), 0);
        for (int i = 0; i < levels; i++) {
            GL20.glUniform1f(GL20.glGetUniformLocation(down, "uThreshold"), i == 0 ? threshold : -1f);
            draw(downFbo[i], width >> (i + 1), i == 0 ? sourceTexture : downTex[i - 1], 0);
        }
        GL20.glUseProgram(up);
        GL20.glUniform1i(GL20.glGetUniformLocation(up, "uFine"), 0);
        GL20.glUniform1i(GL20.glGetUniformLocation(up, "uCoarse"), 1);
        int tint = GL20.glGetUniformLocation(up, "uTint");
        int size = GL20.glGetUniformLocation(up, "uSize");
        GL20.glUniform3f(tint, 1f, 1f, 1f);
        int coarse = downTex[levels - 1];
        for (int i = levels - 2; i >= 0; i--) {
            GL20.glUniform2f(size, width >> (i + 1), height);
            draw(upFbo[i], width >> (i + 1), downTex[i], coarse);
            coarse = upTex[i];
        }
        GL20.glUniform3f(tint, tintR, tintG, tintB);
        GL20.glUniform2f(size, width, height);
        draw(targetFbo, width, sourceTexture, coarse);
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
    }

    private void draw(int fbo, int w, int unit0, int unit1) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL11.glViewport(0, 0, w, height);
        GL13.glActiveTexture(GL13.GL_TEXTURE1);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, unit1);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, unit0);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
    }

    @Override
    public void close() {
        GL20.glDeleteProgram(down);
        GL20.glDeleteProgram(up);
        GL30.glDeleteVertexArrays(vao);
        GL11.glDeleteTextures(downTex);
        GL11.glDeleteTextures(upTex);
        GL30.glDeleteFramebuffers(downFbo);
        GL30.glDeleteFramebuffers(upFbo);
    }
}

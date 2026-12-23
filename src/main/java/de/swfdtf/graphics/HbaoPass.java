package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * Horizon-Based Ambient Occlusion mit 4×4-Cross-Bilateral-Denoiser ({@code #1677}). Eingaben sind die lineare
 * View-Tiefe (positiv, Rotkanal) und View-Space-Normalen; die Ausgabe ist die Sichtbarkeit {@code 1 - AO}. Proben
 * außerhalb des Weltradius zählen nicht, deshalb entstehen um Vordergrundfiguren keine Halos.
 */
public final class HbaoPass implements AutoCloseable {

    private static final String AO = """
            #version 330 core
            uniform sampler2D uDepth;
            uniform sampler2D uNormal;
            uniform vec2 uTanHalf;
            uniform float uRadius;
            out vec4 fragColor;
            vec3 position(ivec2 px, vec2 size) {
                float d = texelFetch(uDepth, clamp(px, ivec2(0), ivec2(size) - 1), 0).r;
                return vec3(((vec2(px) + 0.5) / size * 2.0 - 1.0) * uTanHalf * d, -d);
            }
            void main() {
                vec2 size = vec2(textureSize(uDepth, 0));
                ivec2 px = ivec2(gl_FragCoord.xy);
                vec3 p = position(px, size);
                vec3 n = normalize(texelFetch(uNormal, px, 0).xyz);
                float reach = min(uRadius / (-p.z * 2.0 * uTanHalf.y) * size.y, 64.0);
                float turn = float((px.x % 4) * 4 + (px.y % 4)) / 16.0;
                float occlusion = 0.0;
                for (int d = 0; d < 8; ++d) {
                    float a = (float(d) + turn) * 0.78539816;
                    vec2 dir = vec2(cos(a), sin(a));
                    float horizon = 0.05;
                    for (int s = 1; s <= 8; ++s) {
                        ivec2 q = px + ivec2(floor(dir * max(float(s), reach * float(s) / 8.0) + 0.5));
                        vec3 v = position(q, size) - p;
                        float len = length(v);
                        if (len <= 1e-4 || len >= uRadius) {
                            continue;
                        }
                        float h = dot(n, v) / len;
                        if (h > horizon) {
                            occlusion += (h - horizon) * (1.0 - len * len / (uRadius * uRadius));
                            horizon = h;
                        }
                    }
                }
                fragColor = vec4(clamp(1.0 - occlusion / 8.0 * 2.0, 0.0, 1.0));
            }
            """;

    private static final String DENOISE = """
            #version 330 core
            uniform sampler2D uAo;
            uniform sampler2D uDepth;
            uniform sampler2D uNormal;
            out vec4 fragColor;
            void main() {
                ivec2 px = ivec2(gl_FragCoord.xy);
                ivec2 last = textureSize(uAo, 0) - 1;
                float depth = texelFetch(uDepth, px, 0).r;
                vec3 n = normalize(texelFetch(uNormal, px, 0).xyz);
                float sum = 0.0;
                float total = 0.0;
                for (int y = -2; y < 2; ++y) {
                    for (int x = -2; x < 2; ++x) {
                        ivec2 q = clamp(px + ivec2(x, y), ivec2(0), last);
                        float w = exp(-abs(texelFetch(uDepth, q, 0).r - depth) / (0.005 * depth))
                                * pow(max(dot(n, normalize(texelFetch(uNormal, q, 0).xyz)), 0.0), 8.0);
                        sum += texelFetch(uAo, q, 0).r * w;
                        total += w;
                    }
                }
                fragColor = vec4(sum / max(total, 1e-5));
            }
            """;

    private final int width;
    private final int height;
    private final int ao = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, AO);
    private final int denoise = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, DENOISE);
    private final int vao = GL30.glGenVertexArrays();
    private final int raw;
    private final int fbo = GL30.glGenFramebuffers();

    /**
     * Legt das Zwischenziel an.
     *
     * @param width  Breite
     * @param height Höhe
     */
    public HbaoPass(int width, int height) {
        this.width = width;
        this.height = height;
        raw = VfxGlSupport.floatTexture(GL30.GL_R16F, width, height, GL11.GL_RED);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, raw, 0);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
    }

    /**
     * Berechnet und entrauscht die Verdeckung.
     *
     * @param depthTexture  lineare View-Tiefe
     * @param normalTexture View-Space-Normalen
     * @param targetFbo     Ziel
     * @param tanHalfY      Tangens des halben vertikalen Sichtfelds
     * @param radius        Weltradius
     */
    public void render(int depthTexture, int normalTexture, int targetFbo, float tanHalfY, float radius) {
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL11.glViewport(0, 0, width, height);
        GL30.glBindVertexArray(vao);
        bind(1, depthTexture);
        bind(2, normalTexture);
        GL20.glUseProgram(ao);
        GL20.glUniform1i(GL20.glGetUniformLocation(ao, "uDepth"), 1);
        GL20.glUniform1i(GL20.glGetUniformLocation(ao, "uNormal"), 2);
        GL20.glUniform2f(GL20.glGetUniformLocation(ao, "uTanHalf"), tanHalfY * width / height, tanHalfY);
        GL20.glUniform1f(GL20.glGetUniformLocation(ao, "uRadius"), radius);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        GL20.glUseProgram(denoise);
        GL20.glUniform1i(GL20.glGetUniformLocation(denoise, "uAo"), 0);
        GL20.glUniform1i(GL20.glGetUniformLocation(denoise, "uDepth"), 1);
        GL20.glUniform1i(GL20.glGetUniformLocation(denoise, "uNormal"), 2);
        bind(0, raw);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFbo);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
    }

    private static void bind(int unit, int texture) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
    }

    @Override
    public void close() {
        GL20.glDeleteProgram(ao);
        GL20.glDeleteProgram(denoise);
        GL30.glDeleteVertexArrays(vao);
        GL11.glDeleteTextures(raw);
        GL30.glDeleteFramebuffers(fbo);
    }
}

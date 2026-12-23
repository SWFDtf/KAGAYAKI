package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * HDR-Bloom mit Dual-Kawase-Pyramide, Soft-Knee und optionalem anamorphotischem Streak ({@code #1676}). Die Pyramide
 * hat eine feste Größe ({@value #BASE_WIDTH}×{@value #BASE_HEIGHT}); der Vorfilter mittelt flächengenau jeden
 * Quellpixel, deshalb ist die Bloom-Energie auflösungsunabhängig und ein wandernder Ein-Pixel-Punkt flackert nicht.
 */
public final class HdrBloomPass implements AutoCloseable {

    /** Breite der ersten Pyramidenstufe. */
    public static final int BASE_WIDTH = 256;
    /** Höhe der ersten Pyramidenstufe. */
    public static final int BASE_HEIGHT = 144;
    private static final int LEVELS = 5;

    private static final String HEAD = """
            #version 330 core
            uniform sampler2D uSource;
            uniform vec2 uSize;
            out vec4 fragColor;
            """;

    private static final String PREFILTER = HEAD + """
            uniform float uThreshold;
            uniform float uKnee;
            vec3 soft(vec3 c) {
                float l = max(c.r, max(c.g, c.b));
                float s = clamp(l - uThreshold + uKnee, 0.0, 2.0 * uKnee);
                float w = max(s * s / (4.0 * uKnee + 1e-5), l - uThreshold) / max(l, 1e-5);
                return c * w;
            }
            void main() {
                vec2 ratio = vec2(textureSize(uSource, 0)) / uSize;
                vec2 lo = (gl_FragCoord.xy - 0.5) * ratio;
                vec2 hi = lo + ratio;
                vec3 sum = vec3(0.0);
                for (int y = int(floor(lo.y)); y < int(ceil(hi.y)); ++y) {
                    float wy = min(hi.y, float(y + 1)) - max(lo.y, float(y));
                    for (int x = int(floor(lo.x)); x < int(ceil(hi.x)); ++x) {
                        float wx = min(hi.x, float(x + 1)) - max(lo.x, float(x));
                        sum += soft(texelFetch(uSource, ivec2(x, y), 0).rgb) * wx * wy;
                    }
                }
                fragColor = vec4(sum / (ratio.x * ratio.y), 1.0);
            }
            """;

    private static final String DOWN = HEAD + """
            void main() {
                fragColor = texture(uSource, gl_FragCoord.xy / uSize);
            }
            """;

    private static final String UP = HEAD + """
            uniform sampler2D uAdd;
            void main() {
                vec2 uv = gl_FragCoord.xy / uSize;
                vec2 t = 1.0 / vec2(textureSize(uSource, 0));
                vec4 sum = (texture(uSource, uv + t * vec2(-0.5, -0.5)) + texture(uSource, uv + t * vec2(0.5, -0.5))
                        + texture(uSource, uv + t * vec2(-0.5, 0.5)) + texture(uSource, uv + t * vec2(0.5, 0.5)))
                        * 0.25;
                fragColor = sum + texture(uAdd, uv);
            }
            """;

    private static final String STREAK = HEAD + """
            void main() {
                vec2 uv = gl_FragCoord.xy / uSize;
                vec3 sum = vec3(0.0);
                float total = 0.0;
                for (int i = -32; i <= 32; ++i) {
                    float w = exp(-float(i * i) / 400.0);
                    sum += texture(uSource, uv + vec2(float(i) / uSize.x, 0.0)).rgb * w;
                    total += w;
                }
                fragColor = vec4(sum / total, 1.0);
            }
            """;

    private static final String COMPOSITE = HEAD + """
            uniform sampler2D uBloom;
            uniform sampler2D uStreak;
            uniform float uIntensity;
            uniform float uAnamorphic;
            void main() {
                vec2 uv = gl_FragCoord.xy / uSize;
                vec3 bloom = mix(texture(uBloom, uv).rgb / 5.0, texture(uStreak, uv).rgb, uAnamorphic);
                fragColor = vec4(texture(uSource, uv).rgb + uIntensity * bloom, 1.0);
            }
            """;

    private final int prefilter = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, PREFILTER);
    private final int down = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, DOWN);
    private final int up = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, UP);
    private final int streak = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, STREAK);
    private final int composite = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, COMPOSITE);
    private final int vao = GL30.glGenVertexArrays();
    private final int[] textures = new int[2 * LEVELS];
    private final int[] fbos = new int[2 * LEVELS];

    /** Legt die Pyramide an (Stufen 0..4 abwärts, 5..8 aufwärts, 9 Streak). */
    public HdrBloomPass() {
        for (int i = 0; i < textures.length; i++) {
            textures[i] = VfxGlSupport.floatTexture(GL30.GL_RGBA16F, BASE_WIDTH >> level(i), BASE_HEIGHT >> level(i),
                    GL11.GL_RGBA);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            fbos[i] = GL30.glGenFramebuffers();
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbos[i]);
            GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D,
                    textures[i], 0);
        }
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
    }

    private static int level(int i) {
        return i < LEVELS ? i : i == 2 * LEVELS - 1 ? 1 : i - LEVELS;
    }

    /**
     * Addiert den Bloom auf die Szene.
     *
     * @param sceneTexture HDR-Szene ({@code LINEAR}-Filter)
     * @param targetFbo    Ziel in Szenengröße
     * @param width        Zielbreite
     * @param height       Zielhöhe
     * @param threshold    Schwelle
     * @param knee         Soft-Knee-Breite
     * @param intensity    Stärke
     * @param anamorphic   Anteil horizontaler Streaks {@code 0..1}
     */
    public void render(int sceneTexture, int targetFbo, int width, int height, float threshold, float knee,
                       float intensity, float anamorphic) {
        GL11.glDisable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_DEPTH_TEST);
        GL30.glBindVertexArray(vao);
        GL20.glUseProgram(prefilter);
        GL20.glUniform1f(GL20.glGetUniformLocation(prefilter, "uThreshold"), threshold);
        GL20.glUniform1f(GL20.glGetUniformLocation(prefilter, "uKnee"), knee);
        pass(prefilter, 0, sceneTexture);
        GL20.glUseProgram(down);
        for (int i = 1; i < LEVELS; i++) {
            pass(down, i, textures[i - 1]);
        }
        GL20.glUseProgram(up);
        GL20.glUniform1i(GL20.glGetUniformLocation(up, "uAdd"), 1);
        for (int l = LEVELS - 2; l >= 0; l--) {
            bind(1, textures[l]);
            pass(up, LEVELS + l, l == LEVELS - 2 ? textures[LEVELS - 1] : textures[LEVELS + l + 1]);
        }
        GL20.glUseProgram(streak);
        pass(streak, 2 * LEVELS - 1, textures[1]);
        GL20.glUseProgram(composite);
        GL20.glUniform1i(GL20.glGetUniformLocation(composite, "uSource"), 0);
        GL20.glUniform1i(GL20.glGetUniformLocation(composite, "uBloom"), 1);
        GL20.glUniform1i(GL20.glGetUniformLocation(composite, "uStreak"), 2);
        GL20.glUniform2f(GL20.glGetUniformLocation(composite, "uSize"), width, height);
        GL20.glUniform1f(GL20.glGetUniformLocation(composite, "uIntensity"), intensity);
        GL20.glUniform1f(GL20.glGetUniformLocation(composite, "uAnamorphic"), anamorphic);
        bind(0, sceneTexture);
        bind(1, textures[LEVELS]);
        bind(2, textures[2 * LEVELS - 1]);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFbo);
        GL11.glViewport(0, 0, width, height);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        GL30.glBindVertexArray(0);
        GL20.glUseProgram(0);
    }

    private void pass(int program, int target, int source) {
        int w = BASE_WIDTH >> level(target);
        int h = BASE_HEIGHT >> level(target);
        GL20.glUniform1i(GL20.glGetUniformLocation(program, "uSource"), 0);
        GL20.glUniform2f(GL20.glGetUniformLocation(program, "uSize"), w, h);
        bind(0, source);
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbos[target]);
        GL11.glViewport(0, 0, w, h);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
    }

    private static void bind(int unit, int texture) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL13.glActiveTexture(GL13.GL_TEXTURE0);
    }

    @Override
    public void close() {
        GL20.glDeleteProgram(prefilter);
        GL20.glDeleteProgram(down);
        GL20.glDeleteProgram(up);
        GL20.glDeleteProgram(streak);
        GL20.glDeleteProgram(composite);
        GL30.glDeleteVertexArrays(vao);
        GL11.glDeleteTextures(textures);
        GL30.glDeleteFramebuffers(fbos);
    }
}

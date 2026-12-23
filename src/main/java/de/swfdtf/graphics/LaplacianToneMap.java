package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.ArrayList;
import java.util.List;

/**
 * Lokales Tone-Mapping über eine Laplace-Pyramide der Log-Luminanz ({@code #1516}).
 *
 * <p>Kleine Koeffizienten (Struktur) bleiben erhalten, große (Helligkeitssprünge zwischen Bereichen) werden mit
 * {@code beta} gestaucht; die gröbste Stufe (Bildmittel) wird auf {@code key} gelegt. Eine weiche Schulter hält
 * die Luminanz unter 1.</p>
 */
public final class LaplacianToneMap {

    /**
     * Parameter.
     *
     * @param sigma Grenze zwischen Struktur und Sprung (natürlicher Logarithmus)
     * @param beta Stauchung der Sprünge in {@code (0, 1]}
     * @param key Zielwert des Bildmittels
     */
    public record Params(float sigma, float beta, float key) {
        /**
         * Standardwerte.
         *
         * @return σ = 0,6, β = 0,2, Mittelwert 0,22
         */
        public static Params defaults() {
            return new Params(0.6f, 0.2f, 0.22f);
        }
    }

    private static final float EPS = 1e-4f;

    private record Level(float[] v, int w, int h) {
        private float at(int x, int y) {
            return v[Math.min(Math.max(y, 0), h - 1) * w + Math.min(Math.max(x, 0), w - 1)];
        }

        private float up(int x, int y) {
            float fx = (x + 0.5f) * 0.5f - 0.5f;
            float fy = (y + 0.5f) * 0.5f - 0.5f;
            int x0 = (int) Math.floor(fx);
            int y0 = (int) Math.floor(fy);
            float tx = fx - x0;
            float ty = fy - y0;
            float a = at(x0, y0) + (at(x0 + 1, y0) - at(x0, y0)) * tx;
            float b = at(x0, y0 + 1) + (at(x0 + 1, y0 + 1) - at(x0, y0 + 1)) * tx;
            return a + (b - a) * ty;
        }
    }

    private LaplacianToneMap() {
    }

    private static float remap(float d, Params p) {
        float a = Math.abs(d);
        return a <= p.sigma() ? d : Math.signum(d) * (p.sigma() + p.beta() * (a - p.sigma()));
    }

    private static float shoulder(float y) {
        return y < 0.8f ? y : (float) (0.8 + 0.19 * (1.0 - Math.exp(-(y - 0.8) / 0.19)));
    }

    /**
     * CPU-Referenz.
     *
     * @param hdr lineares RGB
     * @param w Breite
     * @param h Höhe
     * @param p Parameter
     * @return abgebildetes RGB in {@code [0, 1]}
     */
    public static float[] apply(float[] hdr, int w, int h, Params p) {
        float[] log = new float[w * h];
        for (int i = 0; i < log.length; i++) {
            log[i] = (float) Math.log(EPS + 0.2126f * hdr[i * 3] + 0.7152f * hdr[i * 3 + 1]
                    + 0.0722f * hdr[i * 3 + 2]);
        }
        List<Level> gauss = new ArrayList<>();
        gauss.add(new Level(log, w, h));
        while (gauss.get(gauss.size() - 1).w() > 1 || gauss.get(gauss.size() - 1).h() > 1) {
            Level f = gauss.get(gauss.size() - 1);
            int cw = (f.w() + 1) / 2;
            int ch = (f.h() + 1) / 2;
            float[] v = new float[cw * ch];
            for (int y = 0; y < ch; y++) {
                for (int x = 0; x < cw; x++) {
                    v[y * cw + x] = 0.25f * (f.at(2 * x, 2 * y) + f.at(2 * x + 1, 2 * y) + f.at(2 * x, 2 * y + 1)
                            + f.at(2 * x + 1, 2 * y + 1));
                }
            }
            gauss.add(new Level(v, cw, ch));
        }
        Level out = new Level(new float[]{(float) Math.log(p.key())}, 1, 1);
        for (int l = gauss.size() - 2; l >= 0; l--) {
            Level g = gauss.get(l);
            float[] v = new float[g.w() * g.h()];
            for (int y = 0; y < g.h(); y++) {
                for (int x = 0; x < g.w(); x++) {
                    v[y * g.w() + x] = out.up(x, y) + remap(g.at(x, y) - gauss.get(l + 1).up(x, y), p);
                }
            }
            out = new Level(v, g.w(), g.h());
        }
        float[] rgb = new float[hdr.length];
        for (int i = 0; i < log.length; i++) {
            float scale = shoulder((float) Math.exp(out.v()[i])) / (float) Math.exp(log[i]);
            for (int k = 0; k < 3; k++) {
                rgb[i * 3 + k] = Math.min(1f, hdr[i * 3 + k] * scale);
            }
        }
        return rgb;
    }

    /** GPU-Pyramide in {@code R32F}-Stufen (verlangt einen aktuellen GL-Kontext). */
    public static final class GlPass implements AutoCloseable {

        private static final String COMMON = """
                #version 330 core
                out vec4 color;
                float at(sampler2D s, ivec2 p) {
                    return texelFetch(s, clamp(p, ivec2(0), textureSize(s, 0) - 1), 0).r;
                }
                float up(sampler2D s, ivec2 p) {
                    vec2 f = (vec2(p) + 0.5) * 0.5 - 0.5;
                    ivec2 i = ivec2(floor(f));
                    vec2 t = f - vec2(i);
                    return mix(mix(at(s, i), at(s, i + ivec2(1, 0)), t.x),
                            mix(at(s, i + ivec2(0, 1)), at(s, i + ivec2(1, 1)), t.x), t.y);
                }
                """;

        private static final String LOG = COMMON + """
                uniform sampler2D uHdr;
                void main() {
                    vec3 c = texelFetch(uHdr, ivec2(gl_FragCoord.xy), 0).rgb;
                    color = vec4(log(1e-4 + dot(c, vec3(0.2126, 0.7152, 0.0722))));
                }
                """;

        private static final String DOWN = COMMON + """
                uniform sampler2D uFine;
                void main() {
                    ivec2 p = 2 * ivec2(gl_FragCoord.xy);
                    color = vec4(0.25 * (at(uFine, p) + at(uFine, p + ivec2(1, 0)) + at(uFine, p + ivec2(0, 1))
                            + at(uFine, p + ivec2(1, 1))));
                }
                """;

        private static final String COLLAPSE = COMMON + """
                uniform sampler2D uCoarseOut;
                uniform sampler2D uGauss;
                uniform sampler2D uGaussCoarse;
                uniform float uSigma;
                uniform float uBeta;
                void main() {
                    ivec2 p = ivec2(gl_FragCoord.xy);
                    float d = at(uGauss, p) - up(uGaussCoarse, p);
                    float a = abs(d);
                    float r = a <= uSigma ? d : sign(d) * (uSigma + uBeta * (a - uSigma));
                    color = vec4(up(uCoarseOut, p) + r);
                }
                """;

        private static final String FINAL = COMMON + """
                uniform sampler2D uHdr;
                uniform sampler2D uOut;
                uniform sampler2D uGauss;
                void main() {
                    ivec2 p = ivec2(gl_FragCoord.xy);
                    float y = exp(at(uOut, p));
                    if (y >= 0.8) {
                        y = 0.8 + 0.19 * (1.0 - exp(-(y - 0.8) / 0.19));
                    }
                    vec3 c = texelFetch(uHdr, p, 0).rgb;
                    color = vec4(min(c * (y / exp(at(uGauss, p))), vec3(1.0)), 1.0);
                }
                """;

        private final int vao = GL30.glGenVertexArrays();
        private final int logProgram = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, LOG);
        private final int downProgram = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, DOWN);
        private final int collapseProgram = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, COLLAPSE);
        private final int finalProgram = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, FINAL);
        private final List<int[]> levels = new ArrayList<>();

        /**
         * Legt Programme und Pyramide an.
         *
         * @param width Bildbreite
         * @param height Bildhöhe
         */
        public GlPass(int width, int height) {
            int w = width;
            int h = height;
            while (true) {
                int gauss = PassGl.texture(GL30.GL_R32F, w, h, GL11.GL_NEAREST);
                int out = PassGl.texture(GL30.GL_R32F, w, h, GL11.GL_NEAREST);
                levels.add(new int[]{w, h, gauss, PassGl.framebuffer(gauss), out, PassGl.framebuffer(out)});
                if (w == 1 && h == 1) {
                    break;
                }
                w = (w + 1) / 2;
                h = (h + 1) / 2;
            }
        }

        /**
         * Bildet ein HDR-Bild ab.
         *
         * @param hdrTex lineares HDR-Bild
         * @param targetFbo Ziel in Bildgröße
         * @param p Parameter
         */
        public void render(int hdrTex, int targetFbo, Params p) {
            GL11.glDisable(GL11.GL_BLEND);
            GL30.glBindVertexArray(vao);
            int[] base = levels.get(0);
            GL20.glUseProgram(logProgram);
            bind(logProgram, "uHdr", 0, hdrTex);
            draw(base[3], base);
            GL20.glUseProgram(downProgram);
            for (int l = 1; l < levels.size(); l++) {
                bind(downProgram, "uFine", 0, levels.get(l - 1)[2]);
                draw(levels.get(l)[3], levels.get(l));
            }
            int[] top = levels.get(levels.size() - 1);
            PassGl.target(top[5], 1, 1);
            float key = (float) Math.log(p.key());
            GL30.glClearBufferfv(GL11.GL_COLOR, 0, new float[]{key, key, key, key});
            GL20.glUseProgram(collapseProgram);
            PassGl.uniform(collapseProgram, "uSigma", p.sigma());
            PassGl.uniform(collapseProgram, "uBeta", p.beta());
            for (int l = levels.size() - 2; l >= 0; l--) {
                bind(collapseProgram, "uCoarseOut", 0, levels.get(l + 1)[4]);
                bind(collapseProgram, "uGauss", 1, levels.get(l)[2]);
                bind(collapseProgram, "uGaussCoarse", 2, levels.get(l + 1)[2]);
                draw(levels.get(l)[5], levels.get(l));
            }
            GL20.glUseProgram(finalProgram);
            bind(finalProgram, "uHdr", 0, hdrTex);
            bind(finalProgram, "uOut", 1, base[4]);
            bind(finalProgram, "uGauss", 2, base[2]);
            draw(targetFbo, base);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL30.glBindVertexArray(0);
            GL20.glUseProgram(0);
        }

        private static void bind(int program, String name, int unit, int texture) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            PassGl.uniformInt(program, name, unit);
        }

        private static void draw(int fbo, int[] level) {
            PassGl.target(fbo, level[0], level[1]);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        }

        @Override
        public void close() {
            for (int[] l : levels) {
                GL30.glDeleteFramebuffers(l[3]);
                GL30.glDeleteFramebuffers(l[5]);
                GL11.glDeleteTextures(l[2]);
                GL11.glDeleteTextures(l[4]);
            }
            GL30.glDeleteVertexArrays(vao);
            GL20.glDeleteProgram(logProgram);
            GL20.glDeleteProgram(downProgram);
            GL20.glDeleteProgram(collapseProgram);
            GL20.glDeleteProgram(finalProgram);
        }
    }
}

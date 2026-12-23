package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Aquarell- und Tusche-Stilisierung ({@code #1539}): Kuwahara-Filter, Pigment-Randsaum und Papierfaser.
 *
 * <p>Der Saum entsteht innen an der Kante dunkler Striche: Ein Pixel wird um den Betrag abgedunkelt, um den seine
 * Umgebung heller ist; das Innere eines Strichs bleibt unberührt. Pixel unter der UI-Maske (Wert ab {@code 0,5})
 * werden bitgleich durchgereicht, damit Text lesbar bleibt.</p>
 */
public final class WatercolorPostPass {

    /** Radius der Kuwahara-Quadranten. */
    public static final int KUWAHARA_RADIUS = 3;

    /** Reichweite des Randsaums in Pixeln. */
    public static final int RIM_RADIUS = 3;

    /** Erster Pass: Kuwahara-Filter. */
    public static final String KUWAHARA_GLSL = """
            #version 330 core
            uniform sampler2D uSource;
            out vec4 fragColor;
            void main() {
                ivec2 size = textureSize(uSource, 0);
                ivec2 p = ivec2(gl_FragCoord.xy);
                float best = 1.0e20;
                vec3 result = vec3(0.0);
                for (int q = 0; q < 4; ++q) {
                    ivec2 origin = ivec2(q % 2 == 0 ? -3 : 0, q < 2 ? -3 : 0);
                    vec3 sum = vec3(0.0);
                    float sl = 0.0;
                    float sl2 = 0.0;
                    for (int j = 0; j <= 3; ++j) {
                        for (int i = 0; i <= 3; ++i) {
                            vec3 c = texelFetch(uSource, clamp(p + origin + ivec2(i, j), ivec2(0), size - 1), 0).rgb;
                            float l = dot(c, vec3(0.2126, 0.7152, 0.0722));
                            sum += c;
                            sl += l;
                            sl2 += l * l;
                        }
                    }
                    float variance = sl2 / 16.0 - (sl / 16.0) * (sl / 16.0);
                    if (variance < best - 1.0e-6) {
                        best = variance;
                        result = sum / 16.0;
                    }
                }
                fragColor = vec4(result, 1.0);
            }
            """;

    /** Zweiter Pass: Randsaum, Papierfaser und UI-Maske. */
    public static final String COMPOSE_GLSL = """
            #version 330 core
            uniform sampler2D uSource;
            uniform sampler2D uPainted;
            uniform sampler2D uUiMask;
            uniform float uRim;
            uniform float uPaper;
            out vec4 fragColor;
            float rnd(int a, int b) {
                uint h = uint(a) * 374761393u + uint(b) * 668265263u;
                h = (h ^ (h >> 13u)) * 1274126177u;
                h ^= h >> 16u;
                return float(h >> 8u) / 16777216.0;
            }
            void main() {
                ivec2 size = textureSize(uSource, 0);
                ivec2 p = ivec2(gl_FragCoord.xy);
                if (texelFetch(uUiMask, p, 0).r >= 0.5) {
                    fragColor = texelFetch(uSource, p, 0);
                    return;
                }
                vec3 c = texelFetch(uPainted, p, 0).rgb;
                vec3 w = vec3(0.2126, 0.7152, 0.0722);
                float own = dot(c, w);
                float brightest = own;
                for (int d = 1; d <= 3; ++d) {
                    brightest = max(brightest, dot(texelFetch(uPainted, clamp(p + ivec2(d, 0), ivec2(0), size - 1),
                            0).rgb, w));
                    brightest = max(brightest, dot(texelFetch(uPainted, clamp(p - ivec2(d, 0), ivec2(0), size - 1),
                            0).rgb, w));
                    brightest = max(brightest, dot(texelFetch(uPainted, clamp(p + ivec2(0, d), ivec2(0), size - 1),
                            0).rgb, w));
                    brightest = max(brightest, dot(texelFetch(uPainted, clamp(p - ivec2(0, d), ivec2(0), size - 1),
                            0).rgb, w));
                }
                float fibre = 0.6 * rnd(p.x / 7, p.y) + 0.4 * rnd(p.x, p.y / 5);
                fragColor = vec4(c * (1.0 - uRim * clamp(brightest - own, 0.0, 1.0)) * (1.0 - uPaper * fibre), 1.0);
            }
            """;

    private WatercolorPostPass() {
    }

    private static float luma(float[] rgb, int o) {
        return 0.2126f * rgb[o] + 0.7152f * rgb[o + 1] + 0.0722f * rgb[o + 2];
    }

    private static int offset(int x, int y, int width, int height) {
        return (Math.max(0, Math.min(height - 1, y)) * width + Math.max(0, Math.min(width - 1, x))) * 3;
    }

    private static float rnd(int a, int b) {
        int h = a * 374761393 + b * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h >>> 8) / 16777216.0f;
    }

    /**
     * CPU-Referenz beider Pässe.
     *
     * @param rgb    Quelle, {@code 3·w·h}
     * @param uiMask UI-Maske, {@code w·h} (ab {@code 0,5} geschützt)
     * @param width  Breite
     * @param height Höhe
     * @param rim    Stärke des Randsaums
     * @param paper  Stärke der Papierfaser
     * @return Ausgabe
     */
    public static float[] apply(float[] rgb, float[] uiMask, int width, int height, float rim, float paper) {
        float[] painted = new float[rgb.length];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float best = 1.0e20f;
                for (int q = 0; q < 4; q++) {
                    int ox = q % 2 == 0 ? -KUWAHARA_RADIUS : 0;
                    int oy = q < 2 ? -KUWAHARA_RADIUS : 0;
                    float[] sum = new float[3];
                    float sl = 0.0f;
                    float sl2 = 0.0f;
                    for (int j = 0; j <= KUWAHARA_RADIUS; j++) {
                        for (int i = 0; i <= KUWAHARA_RADIUS; i++) {
                            int o = offset(x + ox + i, y + oy + j, width, height);
                            float l = luma(rgb, o);
                            sl += l;
                            sl2 += l * l;
                            sum[0] += rgb[o];
                            sum[1] += rgb[o + 1];
                            sum[2] += rgb[o + 2];
                        }
                    }
                    float variance = sl2 / 16.0f - sl / 16.0f * (sl / 16.0f);
                    if (variance < best - 1.0e-6f) {
                        best = variance;
                        for (int c = 0; c < 3; c++) {
                            painted[(y * width + x) * 3 + c] = sum[c] / 16.0f;
                        }
                    }
                }
            }
        }
        float[] out = new float[rgb.length];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int o = (y * width + x) * 3;
                if (uiMask[y * width + x] >= 0.5f) {
                    System.arraycopy(rgb, o, out, o, 3);
                    continue;
                }
                float own = luma(painted, o);
                float brightest = own;
                for (int d = 1; d <= RIM_RADIUS; d++) {
                    brightest = Math.max(brightest, luma(painted, offset(x + d, y, width, height)));
                    brightest = Math.max(brightest, luma(painted, offset(x - d, y, width, height)));
                    brightest = Math.max(brightest, luma(painted, offset(x, y + d, width, height)));
                    brightest = Math.max(brightest, luma(painted, offset(x, y - d, width, height)));
                }
                float fibre = 0.6f * rnd(x / 7, y) + 0.4f * rnd(x, y / 5);
                float factor = (1.0f - rim * Math.max(0.0f, Math.min(1.0f, brightest - own))) * (1.0f - paper * fibre);
                for (int c = 0; c < 3; c++) {
                    out[o + c] = painted[o + c] * factor;
                }
            }
        }
        return out;
    }

    /** GPU-Ausführung mit internem Zwischenziel. */
    public static final class GlPass implements AutoCloseable {

        private final FullscreenProgram kuwahara = new FullscreenProgram(KUWAHARA_GLSL);
        private final FullscreenProgram compose = new FullscreenProgram(COMPOSE_GLSL);
        private int texture;
        private int fbo;
        private int width;
        private int height;

        /** Legt die Programme an (verlangt einen aktuellen GL-Kontext). */
        public GlPass() {
        }

        /**
         * Rendert beide Pässe.
         *
         * @param sourceTexture Quelle
         * @param uiMaskTexture UI-Maske (Rotkanal)
         * @param rim           Randsaum
         * @param paper         Papierfaser
         * @param targetFbo     Ziel
         * @param w             Breite
         * @param h             Höhe
         */
        public void render(int sourceTexture, int uiMaskTexture, float rim, float paper, int targetFbo, int w, int h) {
            if (w != width || h != height) {
                release();
                texture = FullscreenProgram.texture(GL30.GL_RGBA16F, w, h);
                fbo = FullscreenProgram.framebuffer(texture);
                width = w;
                height = h;
            }
            kuwahara.begin(fbo, w, h);
            kuwahara.texture(0, "uSource", sourceTexture);
            kuwahara.draw();
            ShaderProgram p = compose.begin(targetFbo, w, h);
            p.setUniformFloat("uRim", rim);
            p.setUniformFloat("uPaper", paper);
            compose.texture(0, "uSource", sourceTexture);
            compose.texture(1, "uPainted", texture);
            compose.texture(2, "uUiMask", uiMaskTexture);
            compose.draw();
        }

        private void release() {
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(texture);
        }

        @Override
        public void close() {
            kuwahara.close();
            compose.close();
            release();
        }
    }
}

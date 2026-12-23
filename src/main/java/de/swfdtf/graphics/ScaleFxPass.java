package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

/**
 * Hybrid-Pixel-Art-Scaler ({@code #1541}): Eckenerkennung in der 3×3-Nachbarschaft, danach scharfes Jinc2-Resampling.
 *
 * <p>Pass 1 vervierfacht das Bild. Die Ecke eines Pixels {@code E} (hier oben links, Nachbarn {@code B} oben,
 * {@code D} links) wird schräg abgeschnitten, wenn {@code B} und {@code D} gleich sind, sich von {@code E}
 * unterscheiden und mindestens ein seitlicher Diagonalnachbar ({@code C} oben rechts, {@code G} unten links) wie
 * {@code E} ist. Letzteres trifft auf Treppenstufen zu, nicht auf echte 90°-Ecken; dort bleibt die Ecke erhalten.
 * Pass 2 tastet mit einem Jinc2-Kern ab und klemmt auf die vier nächsten Werte (kein Überschwingen).</p>
 */
public final class ScaleFxPass {

    /** Vergrößerung des Zwischenbilds. */
    public static final int EDGE_FACTOR = 4;

    /** Pass 1: Eckenerkennung. */
    public static final String EDGE_GLSL = """
            #version 330 core
            uniform sampler2D uSource;
            out vec4 fragColor;
            vec3 at(ivec2 p) {
                return texelFetch(uSource, clamp(p, ivec2(0), textureSize(uSource, 0) - 1), 0).rgb;
            }
            bool like(vec3 a, vec3 b) {
                vec3 d = abs(a - b);
                return max(d.r, max(d.g, d.b)) < 0.1;
            }
            void main() {
                ivec2 o = ivec2(gl_FragCoord.xy);
                ivec2 p = o / 4;
                vec2 f = (vec2(o - p * 4) + 0.5) / 4.0;
                ivec2 s = ivec2(f.x < 0.5 ? -1 : 1, f.y < 0.5 ? -1 : 1);
                vec3 e = at(p);
                vec3 b = at(p + ivec2(0, s.y));
                vec3 d = at(p + ivec2(s.x, 0));
                vec3 color = e;
                float corner = min(f.x, 1.0 - f.x) + min(f.y, 1.0 - f.y);
                if (corner < 0.5 && like(b, d) && !like(b, e)
                        && (like(at(p + ivec2(-s.x, s.y)), e) || like(at(p + ivec2(s.x, -s.y)), e))) {
                    color = b;
                }
                fragColor = vec4(color, 1.0);
            }
            """;

    /** Pass 2: Jinc2-Resampling mit Anti-Ringing. */
    public static final String RESAMPLE_GLSL = """
            #version 330 core
            uniform sampler2D uSource;
            uniform vec2 uOutSize;
            out vec4 fragColor;
            const float PI = 3.14159265359;
            vec3 at(ivec2 p) {
                return texelFetch(uSource, clamp(p, ivec2(0), textureSize(uSource, 0) - 1), 0).rgb;
            }
            float jinc2(float x) {
                if (x >= 2.0) {
                    return 0.0;
                }
                float wa = 0.44 * PI;
                float wb = 0.82 * PI;
                return x < 1.0e-5 ? wa * wb : sin(x * wa) * sin(x * wb) / (x * x);
            }
            void main() {
                vec2 pos = gl_FragCoord.xy * vec2(textureSize(uSource, 0)) / uOutSize - 0.5;
                ivec2 base = ivec2(floor(pos));
                vec3 sum = vec3(0.0);
                float total = 0.0;
                for (int j = -1; j <= 2; ++j) {
                    for (int i = -1; i <= 2; ++i) {
                        float w = jinc2(length(vec2(base + ivec2(i, j)) - pos));
                        sum += w * at(base + ivec2(i, j));
                        total += w;
                    }
                }
                vec3 a = at(base);
                vec3 b = at(base + ivec2(1, 0));
                vec3 c = at(base + ivec2(0, 1));
                vec3 d = at(base + ivec2(1, 1));
                fragColor = vec4(clamp(sum / total, min(min(a, b), min(c, d)), max(max(a, b), max(c, d))), 1.0);
            }
            """;

    private ScaleFxPass() {
    }

    private static int offset(int x, int y, int width, int height) {
        return (Math.max(0, Math.min(height - 1, y)) * width + Math.max(0, Math.min(width - 1, x))) * 3;
    }

    private static boolean like(float[] rgb, int a, int b) {
        return Math.abs(rgb[a] - rgb[b]) < 0.1f && Math.abs(rgb[a + 1] - rgb[b + 1]) < 0.1f
                && Math.abs(rgb[a + 2] - rgb[b + 2]) < 0.1f;
    }

    /**
     * CPU-Referenz von Pass 1.
     *
     * @param rgb    Quelle, {@code 3·w·h}
     * @param width  Breite
     * @param height Höhe
     * @return Zwischenbild mit {@link #EDGE_FACTOR}-facher Kantenlänge
     */
    public static float[] edges(float[] rgb, int width, int height) {
        int ow = width * EDGE_FACTOR;
        float[] out = new float[ow * height * EDGE_FACTOR * 3];
        for (int oy = 0; oy < height * EDGE_FACTOR; oy++) {
            for (int ox = 0; ox < ow; ox++) {
                int x = ox / EDGE_FACTOR;
                int y = oy / EDGE_FACTOR;
                float fx = (ox % EDGE_FACTOR + 0.5f) / EDGE_FACTOR;
                float fy = (oy % EDGE_FACTOR + 0.5f) / EDGE_FACTOR;
                int sx = fx < 0.5f ? -1 : 1;
                int sy = fy < 0.5f ? -1 : 1;
                int e = offset(x, y, width, height);
                int b = offset(x, y + sy, width, height);
                int d = offset(x + sx, y, width, height);
                int from = e;
                if (Math.min(fx, 1.0f - fx) + Math.min(fy, 1.0f - fy) < 0.5f && like(rgb, b, d) && !like(rgb, b, e)
                        && (like(rgb, offset(x - sx, y + sy, width, height), e)
                        || like(rgb, offset(x + sx, y - sy, width, height), e))) {
                    from = b;
                }
                System.arraycopy(rgb, from, out, (oy * ow + ox) * 3, 3);
            }
        }
        return out;
    }

    private static double jinc2(double x) {
        if (x >= 2.0) {
            return 0.0;
        }
        double wa = 0.44 * Math.PI;
        double wb = 0.82 * Math.PI;
        return x < 1e-5 ? wa * wb : Math.sin(x * wa) * Math.sin(x * wb) / (x * x);
    }

    /**
     * CPU-Referenz beider Pässe.
     *
     * @param rgb    Quelle
     * @param width  Quellbreite
     * @param height Quellhöhe
     * @param ow     Zielbreite
     * @param oh     Zielhöhe
     * @return Ausgabe, {@code 3·ow·oh}
     */
    public static float[] apply(float[] rgb, int width, int height, int ow, int oh) {
        float[] mid = edges(rgb, width, height);
        int mw = width * EDGE_FACTOR;
        int mh = height * EDGE_FACTOR;
        float[] out = new float[ow * oh * 3];
        for (int y = 0; y < oh; y++) {
            for (int x = 0; x < ow; x++) {
                double px = (x + 0.5) * mw / ow - 0.5;
                double py = (y + 0.5) * mh / oh - 0.5;
                int bx = (int) Math.floor(px);
                int by = (int) Math.floor(py);
                double[] sum = new double[3];
                double total = 0.0;
                for (int j = -1; j <= 2; j++) {
                    for (int i = -1; i <= 2; i++) {
                        double w = jinc2(Math.hypot(bx + i - px, by + j - py));
                        int o = offset(bx + i, by + j, mw, mh);
                        total += w;
                        for (int c = 0; c < 3; c++) {
                            sum[c] += w * mid[o + c];
                        }
                    }
                }
                for (int c = 0; c < 3; c++) {
                    float a = mid[offset(bx, by, mw, mh) + c];
                    float b = mid[offset(bx + 1, by, mw, mh) + c];
                    float cc = mid[offset(bx, by + 1, mw, mh) + c];
                    float d = mid[offset(bx + 1, by + 1, mw, mh) + c];
                    float lo = Math.min(Math.min(a, b), Math.min(cc, d));
                    float hi = Math.max(Math.max(a, b), Math.max(cc, d));
                    out[(y * ow + x) * 3 + c] = Math.max(lo, Math.min(hi, (float) (sum[c] / total)));
                }
            }
        }
        return out;
    }

    /** GPU-Ausführung mit internem Zwischenziel. */
    public static final class GlPass implements AutoCloseable {

        private final FullscreenProgram edge = new FullscreenProgram(EDGE_GLSL);
        private final FullscreenProgram resample = new FullscreenProgram(RESAMPLE_GLSL);
        private int texture;
        private int fbo;
        private int width;
        private int height;

        /** Legt die Programme an (verlangt einen aktuellen GL-Kontext). */
        public GlPass() {
        }

        /**
         * Skaliert die Quelltextur.
         *
         * @param sourceTexture Quelle
         * @param w             Quellbreite
         * @param h             Quellhöhe
         * @param targetFbo     Ziel
         * @param ow            Zielbreite
         * @param oh            Zielhöhe
         */
        public void render(int sourceTexture, int w, int h, int targetFbo, int ow, int oh) {
            if (w != width || h != height) {
                release();
                texture = FullscreenProgram.texture(GL30.GL_RGBA16F, w * EDGE_FACTOR, h * EDGE_FACTOR);
                fbo = FullscreenProgram.framebuffer(texture);
                width = w;
                height = h;
            }
            edge.begin(fbo, w * EDGE_FACTOR, h * EDGE_FACTOR);
            edge.texture(0, "uSource", sourceTexture);
            edge.draw();
            resample.begin(targetFbo, ow, oh).setUniformVec2("uOutSize", ow, oh);
            resample.texture(0, "uSource", texture);
            resample.draw();
        }

        private void release() {
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(texture);
        }

        @Override
        public void close() {
            edge.close();
            resample.close();
            release();
        }
    }
}

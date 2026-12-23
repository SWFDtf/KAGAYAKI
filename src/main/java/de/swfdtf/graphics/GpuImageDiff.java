package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Bildvergleich für Render-Tests in CI ({@code #1554}): SSIM, PSNR und Pixel-Delta-Heatmap, gerechnet in
 * Fragment-Shadern (OpenGL 4.1 auf macOS kennt keine Compute-Shader).
 *
 * <p>SSIM wird in Differenzform über 8×8-Blöcke der Luminanz bestimmt
 * ({@code (1 − Δμ²/D1)·(1 − Var(Δ)/D2)}), damit identische Bilder exakt {@code 1.0} ergeben. Bestanden oder nicht
 * entscheidet allein das Pixel-Delta: Schon ein um 1/255 geändertes Pixel schlägt fehl.</p>
 */
public final class GpuImageDiff {

    /** Kantenlänge eines SSIM-Blocks. */
    public static final int BLOCK = 8;

    /** Höchstzahl gemeldeter Koordinaten. */
    public static final int MAX_REPORTED = 16;

    /** Heatmap: größte Kanalabweichung je Pixel. */
    public static final String DELTA_GLSL = """
            #version 330 core
            uniform sampler2D uExpected;
            uniform sampler2D uActual;
            out vec4 fragColor;
            void main() {
                ivec2 p = ivec2(gl_FragCoord.xy);
                vec4 d = abs(texelFetch(uExpected, p, 0) - texelFetch(uActual, p, 0));
                fragColor = vec4(max(max(d.r, d.g), max(d.b, d.a)), 0.0, 0.0, 1.0);
            }
            """;

    /** Blockstatistik: {@code 1 − SSIM} (R), Summe der Fehlerquadrate (G), Pixelzahl (B). */
    public static final String BLOCK_GLSL = """
            #version 330 core
            uniform sampler2D uExpected;
            uniform sampler2D uActual;
            out vec4 fragColor;
            void main() {
                ivec2 size = textureSize(uExpected, 0);
                ivec2 origin = ivec2(gl_FragCoord.xy) * 8;
                float sa = 0.0;
                float sb = 0.0;
                float sd = 0.0;
                float sse = 0.0;
                float n = 0.0;
                vec3 w = vec3(0.2126, 0.7152, 0.0722);
                for (int j = 0; j < 8; ++j) {
                    for (int i = 0; i < 8; ++i) {
                        ivec2 p = origin + ivec2(i, j);
                        if (p.x >= size.x || p.y >= size.y) {
                            continue;
                        }
                        vec3 a = texelFetch(uExpected, p, 0).rgb;
                        vec3 b = texelFetch(uActual, p, 0).rgb;
                        sa += dot(a, w);
                        sb += dot(b, w);
                        sd += dot(a - b, w);
                        sse += dot(a - b, a - b);
                        n += 1.0;
                    }
                }
                float ma = sa / n;
                float mb = sb / n;
                float md = sd / n;
                float va = 0.0;
                float vb = 0.0;
                float vd = 0.0;
                for (int j = 0; j < 8; ++j) {
                    for (int i = 0; i < 8; ++i) {
                        ivec2 p = origin + ivec2(i, j);
                        if (p.x >= size.x || p.y >= size.y) {
                            continue;
                        }
                        vec3 a = texelFetch(uExpected, p, 0).rgb;
                        vec3 b = texelFetch(uActual, p, 0).rgb;
                        va += (dot(a, w) - ma) * (dot(a, w) - ma);
                        vb += (dot(b, w) - mb) * (dot(b, w) - mb);
                        vd += (dot(a - b, w) - md) * (dot(a - b, w) - md);
                    }
                }
                float t1 = md * md / (ma * ma + mb * mb + 0.0001);
                float t2 = vd / n / ((va + vb) / n + 0.0009);
                fragColor = vec4(t1 + t2 - t1 * t2, sse, n, 1.0);
            }
            """;

    /**
     * Vergleichsergebnis.
     *
     * @param ssim          mittlere strukturelle Ähnlichkeit
     * @param psnr          Signal-Rausch-Abstand in dB ({@code +∞} bei identischen Bildern)
     * @param changedPixels Zahl abweichender Pixel
     * @param coordinates   erste abweichende Koordinaten {@code {x, y}} (Zeile 0 = erste Datenzeile)
     * @param heatmap       größte Kanalabweichung je Pixel
     */
    public record Result(double ssim, double psnr, int changedPixels, List<int[]> coordinates, float[] heatmap) {

        /**
         * Exit-Code für CI.
         *
         * @return {@code 0} bei identischen Bildern, sonst {@code 1}
         */
        public int exitCode() {
            return changedPixels == 0 ? 0 : 1;
        }

        /**
         * Fehlermeldung mit Koordinaten.
         *
         * @return Text
         */
        public String report() {
            StringBuilder out = new StringBuilder(String.format(Locale.ROOT, "SSIM=%.8f PSNR=%.2f dB, %d Pixel",
                    ssim, psnr, changedPixels));
            for (int[] c : coordinates) {
                out.append(" (").append(c[0]).append(',').append(c[1]).append(')');
            }
            return out.toString();
        }
    }

    private GpuImageDiff() {
    }

    private static Result result(double ssim, double sse, float[] heatmap, int width) {
        int changed = 0;
        List<int[]> coordinates = new ArrayList<>();
        for (int i = 0; i < heatmap.length; i++) {
            if (heatmap[i] > 0.0f) {
                changed++;
                if (coordinates.size() < MAX_REPORTED) {
                    coordinates.add(new int[]{i % width, i / width});
                }
            }
        }
        double mse = sse / (heatmap.length * 3.0);
        double psnr = mse == 0.0 ? Double.POSITIVE_INFINITY : -10.0 * Math.log10(mse);
        return new Result(ssim, psnr, changed, List.copyOf(coordinates), heatmap);
    }

    /**
     * CPU-Referenz.
     *
     * @param expected Soll, {@code 3·w·h} in {@code 0..1}
     * @param actual   Ist, gleiche Größe
     * @param width    Breite
     * @param height   Höhe
     * @return Ergebnis
     */
    public static Result compare(float[] expected, float[] actual, int width, int height) {
        if (expected.length != width * height * 3 || actual.length != expected.length) {
            throw new IllegalArgumentException("Bildgrößen passen nicht");
        }
        float[] heatmap = new float[width * height];
        double sse = 0.0;
        for (int i = 0; i < expected.length; i++) {
            float d = expected[i] - actual[i];
            sse += (double) d * d;
            heatmap[i / 3] = Math.max(heatmap[i / 3], Math.abs(d));
        }
        double dissimilarity = 0.0;
        double pixels = 0.0;
        for (int by = 0; by < height; by += BLOCK) {
            for (int bx = 0; bx < width; bx += BLOCK) {
                List<double[]> values = new ArrayList<>();
                double ma = 0.0;
                double mb = 0.0;
                for (int y = by; y < Math.min(height, by + BLOCK); y++) {
                    for (int x = bx; x < Math.min(width, bx + BLOCK); x++) {
                        int o = (y * width + x) * 3;
                        double a = 0.2126 * expected[o] + 0.7152 * expected[o + 1] + 0.0722 * expected[o + 2];
                        double b = 0.2126 * actual[o] + 0.7152 * actual[o + 1] + 0.0722 * actual[o + 2];
                        values.add(new double[]{a, b});
                        ma += a;
                        mb += b;
                    }
                }
                int n = values.size();
                ma /= n;
                mb /= n;
                double md = ma - mb;
                double va = 0.0;
                double vb = 0.0;
                double vd = 0.0;
                for (double[] v : values) {
                    va += (v[0] - ma) * (v[0] - ma);
                    vb += (v[1] - mb) * (v[1] - mb);
                    double dd = v[0] - v[1] - md;
                    vd += dd * dd;
                }
                double t1 = md * md / (ma * ma + mb * mb + 0.0001);
                double t2 = vd / n / ((va + vb) / n + 0.0009);
                dissimilarity += (t1 + t2 - t1 * t2) * n;
                pixels += n;
            }
        }
        return result(1.0 - dissimilarity / pixels, sse, heatmap, width);
    }

    /** GPU-Ausführung. */
    public static final class GlPass implements AutoCloseable {

        private final FullscreenProgram delta = new FullscreenProgram(DELTA_GLSL);
        private final FullscreenProgram block = new FullscreenProgram(BLOCK_GLSL);

        /** Legt die Programme an (verlangt einen aktuellen GL-Kontext). */
        public GlPass() {
        }

        /**
         * Vergleicht zwei Texturen gleicher Größe.
         *
         * @param expected Soll-Textur
         * @param actual   Ist-Textur
         * @param width    Breite
         * @param height   Höhe
         * @return Ergebnis
         */
        public Result compare(int expected, int actual, int width, int height) {
            float[] heat = run(delta, expected, actual, width, height);
            float[] heatmap = new float[width * height];
            for (int i = 0; i < heatmap.length; i++) {
                heatmap[i] = heat[4 * i];
            }
            float[] blocks = run(block, expected, actual, (width + BLOCK - 1) / BLOCK,
                    (height + BLOCK - 1) / BLOCK);
            double dissimilarity = 0.0;
            double sse = 0.0;
            double pixels = 0.0;
            for (int i = 0; i < blocks.length; i += 4) {
                dissimilarity += (double) blocks[i] * blocks[i + 2];
                sse += blocks[i + 1];
                pixels += blocks[i + 2];
            }
            return result(1.0 - dissimilarity / pixels, sse, heatmap, width);
        }

        private static float[] run(FullscreenProgram pass, int expected, int actual, int width, int height) {
            int texture = FullscreenProgram.texture(GL30.GL_RGBA32F, width, height);
            int fbo = FullscreenProgram.framebuffer(texture);
            pass.begin(fbo, width, height);
            pass.texture(0, "uExpected", expected);
            pass.texture(1, "uActual", actual);
            pass.draw();
            FloatBuffer buffer = MemoryUtil.memAllocFloat(width * height * 4);
            float[] out = new float[width * height * 4];
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
            GL11.glReadPixels(0, 0, width, height, GL11.GL_RGBA, GL11.GL_FLOAT, buffer);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
            buffer.get(out);
            MemoryUtil.memFree(buffer);
            GL30.glDeleteFramebuffers(fbo);
            GL11.glDeleteTextures(texture);
            return out;
        }

        @Override
        public void close() {
            delta.close();
            block.close();
        }
    }
}

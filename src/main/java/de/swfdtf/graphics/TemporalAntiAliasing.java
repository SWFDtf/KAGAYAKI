package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.Arrays;

/**
 * Temporal Anti-Aliasing ({@code #1637}) mit Velocity-Buffer und YCoCg-Variance-Clipping.
 *
 * <p>Jedes Bild wird mit einem Halton-(2,3)-Subpixel-Jitter gerendert ({@link #jitter}). Der Resolve-Schritt
 * ({@link #resolve}) reprojiziert das Vorbild über per-Pixel-Bewegungsvektoren (Catmull-Rom-Abtastung, damit
 * wiederholtes Resampling nicht verwäscht), bildet aus der 3×3-Nachbarschaft des aktuellen Bildes im
 * YCoCg-Raum Mittelwert und Standardabweichung und klemmt die Historie in die Varianz-Box
 * ({@code μ ± γ·σ}), indem sie entlang der Linie zum Boxzentrum zurückgezogen wird (kein harter Kanal-Clamp,
 * Farbton bleibt erhalten). Das mischt das Ergebnis mit einem geschwindigkeitsabhängigen Rückkopplungsfaktor.
 * Dadurch bleiben Kanten stabil, während Nachzieh-Geister (Historie, die zum aktuellen Bild nicht mehr passt)
 * verworfen werden.</p>
 *
 * <p>Bilder sind {@code float[w·h·3]} (RGB, Zeile {@code y = 0} zuerst), Bewegungsvektoren {@code float[w·h·2]}
 * in Pixeln als {@code aktuelle − vorherige Position}. {@link #FRAGMENT_SHADER_GLSL} und {@link GlPass} berechnen
 * dasselbe auf der GPU.</p>
 */
public final class TemporalAntiAliasing {

    /** GLSL-330-Fragment-Shader des Resolve-Schritts (Vollbild-Dreieck mit Varying {@code vUv}). */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            uniform sampler2D uCurrent;
            uniform sampler2D uHistory;
            uniform sampler2D uVelocity;
            uniform float uFeedbackMin;
            uniform float uFeedbackMax;
            uniform float uGamma;
            uniform float uVelocityRange;
            uniform int uClipping;
            in vec2 vUv;
            out vec4 fragColor;
            vec3 toYCoCg(vec3 c) {
                return vec3(0.25 * c.r + 0.5 * c.g + 0.25 * c.b, 0.5 * c.r - 0.5 * c.b,
                        -0.25 * c.r + 0.5 * c.g - 0.25 * c.b);
            }
            vec3 fromYCoCg(vec3 c) {
                return vec3(c.x + c.y - c.z, c.x + c.z, c.x - c.y - c.z);
            }
            vec4 weights(float t) {
                float t2 = t * t;
                float t3 = t2 * t;
                return vec4(-0.5 * t3 + t2 - 0.5 * t, 1.5 * t3 - 2.5 * t2 + 1.0,
                        -1.5 * t3 + 2.0 * t2 + 0.5 * t, 0.5 * t3 - 0.5 * t2);
            }
            vec3 fetchClamped(sampler2D s, ivec2 p, ivec2 size) {
                return texelFetch(s, clamp(p, ivec2(0), size - 1), 0).rgb;
            }
            vec3 sampleCubic(sampler2D s, vec2 pixelPos, ivec2 size) {
                vec2 f = pixelPos - 0.5;
                ivec2 i0 = ivec2(floor(f));
                vec2 t = f - vec2(i0);
                vec4 wx = weights(t.x);
                vec4 wy = weights(t.y);
                vec3 sum = vec3(0.0);
                for (int j = 0; j < 4; ++j) {
                    vec3 row = vec3(0.0);
                    for (int i = 0; i < 4; ++i) {
                        row += wx[i] * fetchClamped(s, i0 + ivec2(i - 1, j - 1), size);
                    }
                    sum += wy[j] * row;
                }
                return max(sum, vec3(0.0));
            }
            void main() {
                ivec2 size = textureSize(uCurrent, 0);
                ivec2 p = ivec2(gl_FragCoord.xy);
                vec3 cur = texelFetch(uCurrent, p, 0).rgb;
                vec2 vel = texelFetch(uVelocity, p, 0).rg;
                vec3 hist = sampleCubic(uHistory, vec2(p) + 0.5 - vel, size);
                vec3 c = toYCoCg(cur);
                vec3 h = toYCoCg(hist);
                if (uClipping != 0) {
                    vec3 m1 = vec3(0.0);
                    vec3 m2 = vec3(0.0);
                    for (int dy = -1; dy <= 1; ++dy) {
                        for (int dx = -1; dx <= 1; ++dx) {
                            vec3 n = toYCoCg(fetchClamped(uCurrent, p + ivec2(dx, dy), size));
                            m1 += n;
                            m2 += n * n;
                        }
                    }
                    m1 /= 9.0;
                    vec3 sigma = sqrt(max(m2 / 9.0 - m1 * m1, vec3(0.0)));
                    vec3 e = max(uGamma * sigma, vec3(1e-4));
                    vec3 d = h - m1;
                    float scale = max(max(abs(d.x) / e.x, abs(d.y) / e.y), abs(d.z) / e.z);
                    if (scale > 1.0) {
                        h = m1 + d / scale;
                    }
                }
                float k = clamp(length(vel) / uVelocityRange, 0.0, 1.0);
                float feedback = mix(uFeedbackMax, uFeedbackMin, k);
                fragColor = vec4(max(fromYCoCg(mix(c, h, feedback)), vec3(0.0)), 1.0);
            }
            """;

    /**
     * Parameter des Resolve-Schritts.
     *
     * @param feedbackMin    Historiengewicht bei schneller Bewegung
     * @param feedbackMax    Historiengewicht bei Stillstand
     * @param gamma          Breite der Varianz-Box in Standardabweichungen
     * @param velocityRange  Bewegungslänge in Pixeln, ab der {@code feedbackMin} gilt
     * @param clipping       {@code true} für YCoCg-Variance-Clipping (aus nur für Kontrollmessungen)
     */
    public record Params(double feedbackMin, double feedbackMax, double gamma, double velocityRange,
                         boolean clipping) {

        /**
         * Liefert die Standardparameter.
         *
         * @return Standardwerte (0,90 … 0,96 Rückkopplung, γ = 1,25, Bewegungsbereich 16 px)
         */
        public static Params defaults() {
            return new Params(0.90, 0.96, 1.25, 16.0, true);
        }

        /**
         * Liefert diese Parameter mit umgeschaltetem Clipping.
         *
         * @param enabled {@code true} für Variance-Clipping
         * @return neue Parameter
         */
        public Params withClipping(boolean enabled) {
            return new Params(feedbackMin, feedbackMax, gamma, velocityRange, enabled);
        }
    }

    private TemporalAntiAliasing() {
    }

    /**
     * Liefert den Wert der Halton-Folge (radikale Inverse) zu einem Index.
     *
     * @param index Index ({@code >= 1} für Werte ungleich 0)
     * @param base  Basis ({@code >= 2})
     * @return Wert in {@code [0, 1)}
     */
    public static double halton(int index, int base) {
        double result = 0.0;
        double fraction = 1.0;
        int i = index;
        while (i > 0) {
            fraction /= base;
            result += fraction * (i % base);
            i /= base;
        }
        return result;
    }

    /**
     * Berechnet den Subpixel-Jitter eines Bildes aus der Halton-(2,3)-Folge.
     *
     * @param frame       Bildzähler
     * @param sampleCount Länge der Jitter-Sequenz (z. B. 8 oder 16)
     * @return {@code {dx, dy}} in Pixeln, jeweils in {@code (-0.5, 0.5)}
     */
    public static double[] jitter(int frame, int sampleCount) {
        int i = Math.floorMod(frame, sampleCount) + 1;
        return new double[]{halton(i, 2) - 0.5, halton(i, 3) - 0.5};
    }

    /**
     * Verschiebt eine spaltenweise gespeicherte Perspektivmatrix um den Jitter (NDC-Offset
     * {@code 2·jitter/Auflösung}).
     *
     * @param projection Projektionsmatrix (16 Floats, column-major), wird verändert
     * @param jitterX    Jitter in Pixeln (x)
     * @param jitterY    Jitter in Pixeln (y)
     * @param width      Auflösung (Breite)
     * @param height     Auflösung (Höhe)
     */
    public static void applyJitter(float[] projection, double jitterX, double jitterY, int width, int height) {
        projection[8] += (float) (2.0 * jitterX / width);
        projection[9] += (float) (2.0 * jitterY / height);
    }

    /**
     * Führt den Resolve-Schritt auf der CPU aus (GPU-Gegenstück: {@link #FRAGMENT_SHADER_GLSL}).
     *
     * @param current  aktuelles, gejittertes Bild (RGB)
     * @param history  Ergebnis des Vorbildes (RGB) oder {@code null} im ersten Bild
     * @param velocity Bewegungsvektoren in Pixeln ({@code aktuell − vorher}, 2 Floats je Pixel)
     * @param width    Breite
     * @param height   Höhe
     * @param params   Parameter
     * @return aufgelöstes Bild (RGB)
     */
    public static float[] resolve(float[] current, float[] history, float[] velocity, int width, int height,
                                  Params params) {
        if (history == null) {
            return current.clone();
        }
        float[] out = new float[width * height * 3];
        double[] c = new double[3];
        double[] h = new double[3];
        double[] m1 = new double[3];
        double[] m2 = new double[3];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int pi = y * width + x;
                toYCoCg(current[pi * 3], current[pi * 3 + 1], current[pi * 3 + 2], c);
                double vx = velocity[pi * 2];
                double vy = velocity[pi * 2 + 1];
                sampleCubic(history, width, height, x + 0.5 - vx, y + 0.5 - vy, h);
                toYCoCg(h[0], h[1], h[2], h);
                if (params.clipping()) {
                    Arrays.fill(m1, 0.0);
                    Arrays.fill(m2, 0.0);
                    double[] n = new double[3];
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            int nx = Math.min(Math.max(x + dx, 0), width - 1);
                            int ny = Math.min(Math.max(y + dy, 0), height - 1);
                            int ni = (ny * width + nx) * 3;
                            toYCoCg(current[ni], current[ni + 1], current[ni + 2], n);
                            for (int k = 0; k < 3; k++) {
                                m1[k] += n[k];
                                m2[k] += n[k] * n[k];
                            }
                        }
                    }
                    double scale = 0.0;
                    double[] d = new double[3];
                    for (int k = 0; k < 3; k++) {
                        m1[k] /= 9.0;
                        double sigma = Math.sqrt(Math.max(m2[k] / 9.0 - m1[k] * m1[k], 0.0));
                        double e = Math.max(params.gamma() * sigma, 1e-4);
                        d[k] = h[k] - m1[k];
                        scale = Math.max(scale, Math.abs(d[k]) / e);
                    }
                    if (scale > 1.0) {
                        for (int k = 0; k < 3; k++) {
                            h[k] = m1[k] + d[k] / scale;
                        }
                    }
                }
                double speed = Math.sqrt(vx * vx + vy * vy);
                double kv = Math.min(Math.max(speed / params.velocityRange(), 0.0), 1.0);
                double feedback = params.feedbackMax() + (params.feedbackMin() - params.feedbackMax()) * kv;
                double yy = c[0] + (h[0] - c[0]) * feedback;
                double co = c[1] + (h[1] - c[1]) * feedback;
                double cg = c[2] + (h[2] - c[2]) * feedback;
                out[pi * 3] = (float) Math.max(yy + co - cg, 0.0);
                out[pi * 3 + 1] = (float) Math.max(yy + cg, 0.0);
                out[pi * 3 + 2] = (float) Math.max(yy - co - cg, 0.0);
            }
        }
        return out;
    }

    /**
     * Wandelt RGB in YCoCg.
     *
     * @param r   Rot
     * @param g   Grün
     * @param b   Blau
     * @param out Ausgabe {@code {Y, Co, Cg}} (darf auf die Eingabe zeigen, wenn diese bereits kopiert wurde)
     */
    public static void toYCoCg(double r, double g, double b, double[] out) {
        out[0] = 0.25 * r + 0.5 * g + 0.25 * b;
        out[1] = 0.5 * r - 0.5 * b;
        out[2] = -0.25 * r + 0.5 * g - 0.25 * b;
    }

    private static void sampleCubic(float[] image, int width, int height, double px, double py, double[] out) {
        double fx = px - 0.5;
        double fy = py - 0.5;
        int x0 = (int) Math.floor(fx);
        int y0 = (int) Math.floor(fy);
        double[] wx = cubicWeights(fx - x0);
        double[] wy = cubicWeights(fy - y0);
        double r = 0.0;
        double g = 0.0;
        double b = 0.0;
        for (int j = 0; j < 4; j++) {
            double rr = 0.0;
            double rg = 0.0;
            double rb = 0.0;
            int yy = Math.min(Math.max(y0 + j - 1, 0), height - 1);
            for (int i = 0; i < 4; i++) {
                int xx = Math.min(Math.max(x0 + i - 1, 0), width - 1);
                int idx = (yy * width + xx) * 3;
                rr += wx[i] * image[idx];
                rg += wx[i] * image[idx + 1];
                rb += wx[i] * image[idx + 2];
            }
            r += wy[j] * rr;
            g += wy[j] * rg;
            b += wy[j] * rb;
        }
        out[0] = Math.max(r, 0.0);
        out[1] = Math.max(g, 0.0);
        out[2] = Math.max(b, 0.0);
    }

    private static double[] cubicWeights(double t) {
        double t2 = t * t;
        double t3 = t2 * t;
        double w0 = -0.5 * t3 + t2 - 0.5 * t;
        double w1 = 1.5 * t3 - 2.5 * t2 + 1.0;
        double w2 = -1.5 * t3 + 2.0 * t2 + 0.5 * t;
        double w3 = 0.5 * t3 - 0.5 * t2;
        return new double[]{w0, w1, w2, w3};
    }

    /**
     * GPU-Ausführung des Resolve-Schritts (verlangt einen aktuellen GL-Kontext). Alle Eingaben sind
     * {@code NEAREST}-gefilterte Texturen gleicher Größe; das Ziel ist ein FBO.
     */
    public static final class GlPass implements AutoCloseable {

        private static final String VERTEX = """
                #version 330 core
                out vec2 vUv;
                void main() {
                    vec2 p = vec2(float((gl_VertexID << 1) & 2), float(gl_VertexID & 2));
                    vUv = p;
                    gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
                }
                """;

        private final ShaderProgram program = new ShaderProgram(VERTEX, FRAGMENT_SHADER_GLSL);
        private final int vao = GL30.glGenVertexArrays();

        /** Legt Shader-Programm und Vertex-Array an (verlangt einen aktuellen GL-Kontext). */
        public GlPass() {
            // Initialisierung erfolgt in den Feldern.
        }

        /**
         * Rendert den Resolve-Schritt in das Ziel-FBO.
         *
         * @param currentTex  aktuelles Bild
         * @param historyTex  Historie
         * @param velocityTex Bewegungsvektoren ({@code RG}, Pixel)
         * @param width       Breite
         * @param height      Höhe
         * @param params      Parameter
         * @param targetFbo   Ziel-FBO
         */
        public void render(int currentTex, int historyTex, int velocityTex, int width, int height, Params params,
                           int targetFbo) {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFbo);
            GL11.glViewport(0, 0, width, height);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            program.bind();
            program.setUniformInt("uCurrent", 0);
            program.setUniformInt("uHistory", 1);
            program.setUniformInt("uVelocity", 2);
            program.setUniformFloat("uFeedbackMin", (float) params.feedbackMin());
            program.setUniformFloat("uFeedbackMax", (float) params.feedbackMax());
            program.setUniformFloat("uGamma", (float) params.gamma());
            program.setUniformFloat("uVelocityRange", (float) params.velocityRange());
            program.setUniformInt("uClipping", params.clipping() ? 1 : 0);
            int[] textures = {currentTex, historyTex, velocityTex};
            for (int i = 0; i < textures.length; i++) {
                GL13.glActiveTexture(GL13.GL_TEXTURE0 + i);
                GL11.glBindTexture(GL11.GL_TEXTURE_2D, textures[i]);
            }
            GL30.glBindVertexArray(vao);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            GL30.glBindVertexArray(0);
            program.unbind();
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        }

        @Override
        public void close() {
            program.dispose();
            GL30.glDeleteVertexArrays(vao);
            GL20.glUseProgram(0);
        }
    }
}

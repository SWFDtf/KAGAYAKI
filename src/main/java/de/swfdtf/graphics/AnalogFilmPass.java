package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/**
 * Analogfilm-Look ({@code #1501}): Körnung, rote Halation und Bildstand-Zittern (Gate-Weave).
 *
 * <p>Halation entsteht nur an starken Kanten: ein Pixel erhält sie, wenn im Umkreis {@value #RADIUS} ein
 * Kantenpixel liegt (Helligkeitssprung zum direkten Nachbarn über dem Schwellwert), das um mehr als den
 * Schwellwert heller ist. Flächen, weiche Verläufe und schwache Kanten bleiben unverändert.</p>
 */
public final class AnalogFilmPass {

    /** Reichweite des Lichthofs in Pixeln. */
    public static final int RADIUS = 4;

    /**
     * Einstellungen.
     *
     * @param threshold Kontrastschwelle (Luminanzdifferenz)
     * @param halation Stärke des roten Lichthofs
     * @param grain Kornamplitude
     * @param weave maximaler Bildversatz in Pixeln
     * @param seed Startwert für Korn und Zittern
     */
    public record Settings(float threshold, float halation, float grain, float weave, int seed) {
    }

    private AnalogFilmPass() {
    }

    private static float noise(int x, int y, int frame, int seed) {
        int h = x * 374761393 + y * 668265263 + frame * 1274126177 + seed * 1103515245;
        h = (h ^ (h >>> 13)) * 1274126177;
        h ^= h >>> 16;
        return (h & 0xFFFF) / 65535f - 0.5f;
    }

    /**
     * Versatz des Bildes in Pixeln (deterministisch je Bild).
     *
     * @param frame Bildzähler
     * @param s Einstellungen
     * @return {@code {dx, dy}}, betragsmäßig höchstens {@code weave}
     */
    public static float[] weaveOffset(int frame, Settings s) {
        return new float[]{2f * s.weave() * noise(1, 0, frame, s.seed()), 2f * s.weave() * noise(0, 1, frame,
                s.seed())};
    }

    private static float lum(float[] rgb, int w, int h, int x, int y) {
        int i = (Math.min(Math.max(y, 0), h - 1) * w + Math.min(Math.max(x, 0), w - 1)) * 3;
        return 0.2126f * rgb[i] + 0.7152f * rgb[i + 1] + 0.0722f * rgb[i + 2];
    }

    /**
     * Halation-Maske.
     *
     * @param rgb Bild
     * @param w Breite
     * @param h Höhe
     * @param s Einstellungen
     * @return Maske je Pixel in {@code [0, 1]}
     */
    public static float[] halationMask(float[] rgb, int w, int h, Settings s) {
        boolean[] edge = new boolean[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float l = lum(rgb, w, h, x, y);
                float min = Math.min(Math.min(lum(rgb, w, h, x - 1, y), lum(rgb, w, h, x + 1, y)),
                        Math.min(lum(rgb, w, h, x, y - 1), lum(rgb, w, h, x, y + 1)));
                edge[y * w + x] = l - min > s.threshold();
            }
        }
        float[] mask = new float[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float l = lum(rgb, w, h, x, y);
                for (int qy = Math.max(0, y - RADIUS); qy <= Math.min(h - 1, y + RADIUS); qy++) {
                    for (int qx = Math.max(0, x - RADIUS); qx <= Math.min(w - 1, x + RADIUS); qx++) {
                        float d = (float) Math.hypot(qx - x, qy - y);
                        if (d <= RADIUS && edge[qy * w + qx] && lum(rgb, w, h, qx, qy) - l > s.threshold()) {
                            mask[y * w + x] = Math.max(mask[y * w + x], 1f - d / (RADIUS + 1f));
                        }
                    }
                }
            }
        }
        return mask;
    }

    /**
     * CPU-Referenz des Passes (Zittern mit ganzzahligem Versatz gerundet).
     *
     * @param rgb Bild
     * @param w Breite
     * @param h Höhe
     * @param frame Bildzähler
     * @param s Einstellungen
     * @return neues Bild
     */
    public static float[] apply(float[] rgb, int w, int h, int frame, Settings s) {
        float[] offset = weaveOffset(frame, s);
        int ox = Math.round(offset[0]);
        int oy = Math.round(offset[1]);
        float[] shifted = new float[rgb.length];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int src = (Math.min(Math.max(y + oy, 0), h - 1) * w + Math.min(Math.max(x + ox, 0), w - 1)) * 3;
                System.arraycopy(rgb, src, shifted, (y * w + x) * 3, 3);
            }
        }
        float[] mask = halationMask(shifted, w, h, s);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int i = (y * w + x) * 3;
                float grain = s.grain() == 0f ? 0f : s.grain() * noise(x, y, frame, s.seed());
                shifted[i] += grain + s.halation() * mask[y * w + x];
                shifted[i + 1] += grain + 0.15f * s.halation() * mask[y * w + x];
                shifted[i + 2] += grain;
            }
        }
        return shifted;
    }

    /** GPU-Variante (verlangt einen aktuellen GL-Kontext). */
    public static final class GlPass implements AutoCloseable {

        private static final String FRAGMENT = """
                #version 330 core
                uniform sampler2D uImage;
                uniform float uThreshold;
                uniform float uHalation;
                uniform float uGrain;
                uniform ivec2 uOffset;
                uniform int uFrame;
                uniform int uSeed;
                out vec4 color;
                vec3 at(ivec2 p) {
                    return texelFetch(uImage, clamp(p + uOffset, ivec2(0), textureSize(uImage, 0) - 1), 0).rgb;
                }
                float lum(ivec2 p) {
                    ivec2 s = textureSize(uImage, 0);
                    return dot(at(clamp(p, ivec2(0), s - 1)), vec3(0.2126, 0.7152, 0.0722));
                }
                float noise(int x, int y) {
                    int h = x * 374761393 + y * 668265263 + uFrame * 1274126177 + uSeed * 1103515245;
                    h = (h ^ int(uint(h) >> 13u)) * 1274126177;
                    h ^= int(uint(h) >> 16u);
                    return float(h & 65535) / 65535.0 - 0.5;
                }
                void main() {
                    ivec2 p = ivec2(gl_FragCoord.xy);
                    ivec2 size = textureSize(uImage, 0);
                    float l = lum(p);
                    float mask = 0.0;
                    for (int dy = -4; dy <= 4; dy++) {
                        for (int dx = -4; dx <= 4; dx++) {
                            ivec2 q = p + ivec2(dx, dy);
                            float d = length(vec2(dx, dy));
                            if (d > 4.0 || any(lessThan(q, ivec2(0))) || any(greaterThanEqual(q, size))) {
                                continue;
                            }
                            float lq = lum(q);
                            if (lq - l <= uThreshold) {
                                continue;
                            }
                            float m = min(min(lum(q - ivec2(1, 0)), lum(q + ivec2(1, 0))),
                                    min(lum(q - ivec2(0, 1)), lum(q + ivec2(0, 1))));
                            if (lq - m > uThreshold) {
                                mask = max(mask, 1.0 - d / 5.0);
                            }
                        }
                    }
                    float g = uGrain == 0.0 ? 0.0 : uGrain * noise(p.x, p.y);
                    color = vec4(at(p) + vec3(g) + uHalation * mask * vec3(1.0, 0.15, 0.0), 1.0);
                }
                """;

        private final int program = VfxGlSupport.program(VfxGlSupport.FULLSCREEN_VERTEX, FRAGMENT);
        private final int vao = GL30.glGenVertexArrays();

        /** Legt Shader und Vertex-Array an. */
        public GlPass() {
            // Initialisierung erfolgt in den Feldern.
        }

        /**
         * Rendert den Effekt.
         *
         * @param imageTex Eingabe
         * @param targetFbo Ziel
         * @param width Breite
         * @param height Höhe
         * @param frame Bildzähler
         * @param s Einstellungen
         */
        public void render(int imageTex, int targetFbo, int width, int height, int frame, Settings s) {
            float[] offset = weaveOffset(frame, s);
            PassGl.target(targetFbo, width, height);
            GL11.glDisable(GL11.GL_BLEND);
            GL20.glUseProgram(program);
            PassGl.uniformInt(program, "uImage", 0);
            PassGl.uniform(program, "uThreshold", s.threshold());
            PassGl.uniform(program, "uHalation", s.halation());
            PassGl.uniform(program, "uGrain", s.grain());
            GL20.glUniform2i(GL20.glGetUniformLocation(program, "uOffset"), Math.round(offset[0]),
                    Math.round(offset[1]));
            PassGl.uniformInt(program, "uFrame", frame);
            PassGl.uniformInt(program, "uSeed", s.seed());
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, imageTex);
            GL30.glBindVertexArray(vao);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            GL30.glBindVertexArray(0);
            GL20.glUseProgram(0);
        }

        @Override
        public void close() {
            GL30.glDeleteVertexArrays(vao);
            GL20.glDeleteProgram(program);
        }
    }
}

package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

/**
 * Ordered-Dithering- und Farbpaletten-Quantisierer ({@code #1440}): quantisiert ein Bild über Bayer-8×8- oder
 * Blue-Noise-Schwellen auf eine beliebige Palette mit 16 bis 256 Farben. Jedes Ausgabepixel ist per Konstruktion
 * ein Eintrag der geladenen Palette (nächste Palettenfarbe zu {@code Pixel + (Schwelle − 0,5) · Streuung},
 * euklidisch in sRGB).
 *
 * <p>Die Klasse enthält die CPU-Referenz ({@link #apply}) und denselben Algorithmus als GLSL-Shader
 * ({@link #FRAGMENT_SHADER_GLSL}); {@link GlPass} führt ihn auf der GPU aus. Die Palette liegt als
 * {@code 256×1}-{@code RGBA8}-Textur ("Paletten-LUT"), die Schwellen als {@code 64×64}-{@code R32F}-Textur.</p>
 */
public final class PaletteDitherPass {

    /** Kleinste zulässige Palettengröße. */
    public static final int MIN_COLORS = 16;
    /** Größte zulässige Palettengröße. */
    public static final int MAX_COLORS = 256;
    /** Kantenlänge der Schwellenkarten (Bayer 8×8 wird gekachelt, Blue Noise ist 64×64). */
    public static final int NOISE_SIZE = 64;

    /** Schwellenverfahren. */
    public enum Threshold {
        /** Bayer-Matrix 8×8 (regelmäßiges Kreuzschraffur-Muster). */
        BAYER_8X8,
        /** Blue-Noise-Schwellenkarte 64×64 (Void-and-Cluster, ohne niederfrequente Muster). */
        BLUE_NOISE
    }

    /** Vertex-Shader: Vollbilddreieck ohne Vertexdaten. */
    public static final String VERTEX_SHADER_GLSL = """
            #version 330 core
            void main() {
                vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    /** Fragment-Shader: geordnetes Dithering mit Suche der nächsten Palettenfarbe (exakter Palettenwert). */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            uniform sampler2D uSource;
            uniform sampler2D uPalette;
            uniform sampler2D uThreshold;
            uniform int uCount;
            uniform float uSpread;
            uniform int uThresholdSize;
            out vec4 fragColor;
            void main() {
                ivec2 p = ivec2(gl_FragCoord.xy);
                vec3 c = texelFetch(uSource, p, 0).rgb;
                float t = texelFetch(uThreshold, p % uThresholdSize, 0).r;
                c = clamp(c + (t - 0.5) * uSpread, 0.0, 1.0);
                vec3 best = vec3(0.0);
                float bestD = 1.0e30;
                for (int i = 0; i < uCount; i++) {
                    vec3 q = texelFetch(uPalette, ivec2(i, 0), 0).rgb;
                    vec3 d = c - q;
                    float dd = d.x * d.x + d.y * d.y + d.z * d.z;
                    if (dd < bestD) {
                        bestD = dd;
                        best = q;
                    }
                }
                fragColor = vec4(best, 1.0);
            }
            """;

    private static final float[] BAYER = buildBayer();
    private static float[] blueNoiseCache;

    private PaletteDitherPass() {
    }

    /**
     * Geladene Farbpalette ({@code 0xRRGGBB}, 16 bis 256 verschiedene Farben).
     */
    public static final class Palette {

        private final int[] colors;

        private Palette(int[] colors) {
            this.colors = colors;
        }

        /**
         * Erzeugt eine Palette aus Farbwerten; Duplikate werden unter Beibehaltung der Reihenfolge entfernt.
         *
         * @param rgb Farben als {@code 0xRRGGBB}
         * @return Palette
         * @throws IllegalArgumentException wenn nach der Duplikatbereinigung weniger als {@value #MIN_COLORS} oder
         *                                  mehr als {@value #MAX_COLORS} Farben bleiben
         */
        public static Palette of(int... rgb) {
            Set<Integer> unique = new LinkedHashSet<>();
            for (int c : rgb) {
                unique.add(c & 0xFFFFFF);
            }
            if (unique.size() < MIN_COLORS || unique.size() > MAX_COLORS) {
                throw new IllegalArgumentException("Palette braucht " + MIN_COLORS + ".." + MAX_COLORS
                        + " verschiedene Farben, gefunden: " + unique.size());
            }
            return new Palette(unique.stream().mapToInt(Integer::intValue).toArray());
        }

        /**
         * Liest eine Hex-Palette: je Zeile eine Farbe als {@code #RRGGBB}, {@code RRGGBB}, {@code 0xRRGGBB} oder
         * {@code #RGB}; leere Zeilen sowie Zeilen mit {@code ;} oder {@code //} am Anfang werden ignoriert (das
         * Lospec-{@code .hex}-Format ist abgedeckt).
         *
         * @param text Dateiinhalt
         * @return Palette
         * @throws IllegalArgumentException bei ungültigen Zeilen oder falscher Farbzahl
         */
        public static Palette parseHex(String text) {
            Objects.requireNonNull(text, "text");
            List<Integer> parsed = new ArrayList<>();
            int lineNo = 0;
            for (String raw : text.split("\\R")) {
                lineNo++;
                String line = raw.strip();
                if (line.isEmpty() || line.startsWith(";") || line.startsWith("//")) {
                    continue;
                }
                String hex = line.toLowerCase(Locale.ROOT);
                if (hex.startsWith("#")) {
                    hex = hex.substring(1);
                } else if (hex.startsWith("0x")) {
                    hex = hex.substring(2);
                }
                if (hex.length() == 3) {
                    hex = "" + hex.charAt(0) + hex.charAt(0) + hex.charAt(1) + hex.charAt(1) + hex.charAt(2)
                            + hex.charAt(2);
                }
                if (hex.length() != 6) {
                    throw new IllegalArgumentException("Zeile " + lineNo + ": keine Hex-Farbe: '" + line + "'");
                }
                try {
                    parsed.add(Integer.parseInt(hex, 16));
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException("Zeile " + lineNo + ": keine Hex-Farbe: '" + line + "'", e);
                }
            }
            return of(parsed.stream().mapToInt(Integer::intValue).toArray());
        }

        /**
         * Liefert die Farbzahl.
         *
         * @return {@code 16..256}
         */
        public int size() {
            return colors.length;
        }

        /**
         * Liefert eine Farbe.
         *
         * @param index Index {@code 0..size-1}
         * @return {@code 0xRRGGBB}
         */
        public int color(int index) {
            return colors[index];
        }

        /**
         * Prüft die Zugehörigkeit einer Farbe zur Palette.
         *
         * @param rgb {@code 0xRRGGBB}
         * @return {@code true}, wenn enthalten
         */
        public boolean contains(int rgb) {
            int c = rgb & 0xFFFFFF;
            for (int p : colors) {
                if (p == c) {
                    return true;
                }
            }
            return false;
        }

        /**
         * Liefert die Standard-Streuung des Ditherings: {@code 1 / ∛Farbzahl}, der mittlere Kanalabstand einer
         * gleichmäßig verteilten Palette.
         *
         * @return Streuung in sRGB-Einheiten
         */
        public float defaultSpread() {
            return (float) (1.0 / Math.cbrt(colors.length));
        }
    }

    /**
     * Liefert die Bayer-8×8-Schwellen ({@code 64} Werte, Zeile für Zeile, je {@code (rang + 0,5) / 64}).
     *
     * @return Schwellenkarte
     */
    public static float[] bayer8x8() {
        return BAYER.clone();
    }

    /**
     * Liefert die Blue-Noise-Schwellenkarte ({@code 64 × 64} Werte, je {@code (rang + 0,5) / 4096}); sie wird per
     * Void-and-Cluster einmalig deterministisch erzeugt.
     *
     * @return Schwellenkarte
     */
    public static synchronized float[] blueNoise64() {
        if (blueNoiseCache == null) {
            int[] ranks = voidAndCluster(NOISE_SIZE, 1440L);
            float[] map = new float[ranks.length];
            for (int i = 0; i < map.length; i++) {
                map[i] = (ranks[i] + 0.5f) / map.length;
            }
            blueNoiseCache = map;
        }
        return blueNoiseCache.clone();
    }

    /**
     * Quantisiert ein Bild (CPU-Referenz).
     *
     * @param argb      Quellpixel {@code 0xAARRGGBB}, Zeile für Zeile (Alpha wird ignoriert)
     * @param width     Breite
     * @param height    Höhe
     * @param palette   Zielpalette
     * @param threshold Schwellenverfahren
     * @param spread    Streuung in sRGB-Einheiten ({@code 0} = reine Nächste-Farbe-Quantisierung)
     * @return Ausgabepixel {@code 0xRRGGBB}, jeder Wert ist ein Palettenwert
     */
    public static int[] apply(int[] argb, int width, int height, Palette palette, Threshold threshold,
                              float spread) {
        float[] map = threshold == Threshold.BAYER_8X8 ? BAYER : blueNoise64();
        int size = threshold == Threshold.BAYER_8X8 ? 8 : NOISE_SIZE;
        float[] pal = new float[palette.size() * 3];
        for (int i = 0; i < palette.size(); i++) {
            int c = palette.color(i);
            pal[3 * i] = ((c >> 16) & 0xFF) / 255.0f;
            pal[3 * i + 1] = ((c >> 8) & 0xFF) / 255.0f;
            pal[3 * i + 2] = (c & 0xFF) / 255.0f;
        }
        int[] out = new int[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int p = argb[y * width + x];
                float off = (map[(y % size) * size + (x % size)] - 0.5f) * spread;
                float r = clamp01(((p >> 16) & 0xFF) / 255.0f + off);
                float g = clamp01(((p >> 8) & 0xFF) / 255.0f + off);
                float b = clamp01((p & 0xFF) / 255.0f + off);
                int best = 0;
                float bestD = Float.MAX_VALUE;
                for (int i = 0; i < palette.size(); i++) {
                    float dr = r - pal[3 * i];
                    float dg = g - pal[3 * i + 1];
                    float db = b - pal[3 * i + 2];
                    float dd = dr * dr + dg * dg + db * db;
                    if (dd < bestD) {
                        bestD = dd;
                        best = i;
                    }
                }
                out[y * width + x] = palette.color(best);
            }
        }
        return out;
    }

    private static float clamp01(float v) {
        return v < 0.0f ? 0.0f : Math.min(v, 1.0f);
    }

    private static float[] buildBayer() {
        int[][] m = {{0}};
        for (int n = 1; n < 8; n *= 2) {
            int[][] next = new int[n * 2][n * 2];
            for (int y = 0; y < n; y++) {
                for (int x = 0; x < n; x++) {
                    int v = 4 * m[y][x];
                    next[y][x] = v;
                    next[y][x + n] = v + 2;
                    next[y + n][x] = v + 3;
                    next[y + n][x + n] = v + 1;
                }
            }
            m = next;
        }
        float[] out = new float[64];
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 8; x++) {
                out[y * 8 + x] = (m[y][x] + 0.5f) / 64.0f;
            }
        }
        return out;
    }

    /**
     * Void-and-Cluster (Ulichney) auf einem Torus; liefert eine Permutation der Ränge {@code 0..size²-1}.
     */
    private static int[] voidAndCluster(int size, long seed) {
        int n = size * size;
        double sigma = 1.5;
        double[] kernel = new double[n];
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int dx = Math.min(x, size - x);
                int dy = Math.min(y, size - y);
                kernel[y * size + x] = Math.exp(-(dx * dx + dy * dy) / (2.0 * sigma * sigma));
            }
        }
        boolean[] pattern = new boolean[n];
        Random random = new Random(seed);
        int ones = n / 10;
        for (int placed = 0; placed < ones; ) {
            int p = random.nextInt(n);
            if (!pattern[p]) {
                pattern[p] = true;
                placed++;
            }
        }
        double[] energy = new double[n];
        for (int p = 0; p < n; p++) {
            if (pattern[p]) {
                splat(energy, kernel, size, p, 1.0);
            }
        }
        // Relaxation: engsten Cluster in die größte Lücke verschieben, bis sich nichts mehr ändert.
        for (int guard = 0; guard < n; guard++) {
            int tight = extreme(energy, pattern, true, true);
            pattern[tight] = false;
            splat(energy, kernel, size, tight, -1.0);
            int gap = extreme(energy, pattern, false, false);
            pattern[gap] = true;
            splat(energy, kernel, size, gap, 1.0);
            if (gap == tight) {
                break;
            }
        }
        int[] rank = new int[n];
        boolean[] work = pattern.clone();
        double[] e = energy.clone();
        for (int r = ones - 1; r >= 0; r--) {
            int p = extreme(e, work, true, true);
            work[p] = false;
            splat(e, kernel, size, p, -1.0);
            rank[p] = r;
        }
        work = pattern.clone();
        e = energy.clone();
        for (int r = ones; r < n; r++) {
            int p = extreme(e, work, false, false);
            work[p] = true;
            splat(e, kernel, size, p, 1.0);
            rank[p] = r;
        }
        return rank;
    }

    /** Sucht unter Pixeln mit {@code pattern == wantSet} das mit höchster ({@code max}) bzw. niedrigster Energie. */
    private static int extreme(double[] energy, boolean[] pattern, boolean wantSet, boolean max) {
        int best = -1;
        for (int p = 0; p < energy.length; p++) {
            if (pattern[p] != wantSet) {
                continue;
            }
            if (best < 0 || (max ? energy[p] > energy[best] : energy[p] < energy[best])) {
                best = p;
            }
        }
        return best;
    }

    private static void splat(double[] energy, double[] kernel, int size, int center, double sign) {
        int cx = center % size;
        int cy = center / size;
        for (int y = 0; y < size; y++) {
            int ky = ((y - cy) % size + size) % size;
            for (int x = 0; x < size; x++) {
                int kx = ((x - cx) % size + size) % size;
                energy[y * size + x] += sign * kernel[ky * size + kx];
            }
        }
    }

    /**
     * GPU-Ausführung des Passes (verlangt einen aktuellen GL-Kontext). Quelle ist eine Textur mit
     * {@code NEAREST}-Filter; das Ziel ist ein FBO gleicher Größe.
     */
    public static final class GlPass implements AutoCloseable {

        private final ShaderProgram program;
        private final int paletteTexture;
        private final int thresholdTexture;
        private final int vao;
        private final int count;
        private final int thresholdSize;
        private final float spread;

        /**
         * Legt Programm, Paletten-LUT und Schwellenkarte an.
         *
         * @param palette   Zielpalette
         * @param threshold Schwellenverfahren
         * @param spread    Streuung in sRGB-Einheiten
         */
        public GlPass(Palette palette, Threshold threshold, float spread) {
            this.program = new ShaderProgram(VERTEX_SHADER_GLSL, FRAGMENT_SHADER_GLSL);
            this.count = palette.size();
            this.spread = spread;
            ByteBuffer lut = MemoryUtil.memAlloc(MAX_COLORS * 4);
            for (int i = 0; i < MAX_COLORS; i++) {
                int c = i < count ? palette.color(i) : 0;
                lut.put((byte) (c >> 16)).put((byte) (c >> 8)).put((byte) c).put((byte) 0xFF);
            }
            lut.flip();
            paletteTexture = texture(MAX_COLORS, 1, GL11.GL_RGBA8, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, lut);
            MemoryUtil.memFree(lut);
            float[] map = threshold == Threshold.BAYER_8X8 ? BAYER : blueNoise64();
            thresholdSize = threshold == Threshold.BAYER_8X8 ? 8 : NOISE_SIZE;
            FloatBuffer fb = MemoryUtil.memAllocFloat(map.length);
            fb.put(map).flip();
            thresholdTexture = texture(thresholdSize, thresholdSize, GL30.GL_R32F, GL11.GL_RED, GL11.GL_FLOAT, fb);
            MemoryUtil.memFree(fb);
            vao = GL30.glGenVertexArrays();
        }

        /**
         * Rendert die Quelltextur quantisiert in das Ziel-FBO.
         *
         * @param sourceTexture {@code RGBA8}-Quelltextur (Filter {@code NEAREST})
         * @param width         Breite
         * @param height        Höhe
         * @param targetFbo     Ziel-Framebuffer (RGBA8)
         */
        public void render(int sourceTexture, int width, int height, int targetFbo) {
            GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, targetFbo);
            GL11.glViewport(0, 0, width, height);
            GL11.glDisable(GL11.GL_BLEND);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            program.bind();
            program.setUniformInt("uSource", 0);
            program.setUniformInt("uPalette", 1);
            program.setUniformInt("uThreshold", 2);
            program.setUniformInt("uCount", count);
            program.setUniformFloat("uSpread", spread);
            program.setUniformInt("uThresholdSize", thresholdSize);
            bind(0, sourceTexture);
            bind(1, paletteTexture);
            bind(2, thresholdTexture);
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
            GL11.glDeleteTextures(new int[]{paletteTexture, thresholdTexture});
            GL30.glDeleteVertexArrays(vao);
        }

        private static void bind(int unit, int texture) {
            GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        }

        private static int texture(int w, int h, int internalFormat, int format, int type, Buffer data) {
            int tex = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
            GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
            if (data instanceof ByteBuffer bytes) {
                GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internalFormat, w, h, 0, format, type, bytes);
            } else {
                GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internalFormat, w, h, 0, format, type, (FloatBuffer) data);
            }
            return tex;
        }
    }
}

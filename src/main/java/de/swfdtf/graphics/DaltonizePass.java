package de.swfdtf.graphics;

import de.swfdtf.graphics.ColorBlindnessFilter.AccessibilityMode;

import org.lwjgl.opengl.GL20;

/**
 * Daltonisierung mit Helligkeitstrennung ({@code #1558}): verschiebt verwechselbare Kontraste auf die
 * Helligkeit, die auch Dichromaten sehen.
 *
 * <p>Die Farbtondifferenz (Rot gegen Grün bzw. Blau gegen Gelb) wird in linearem RGB bestimmt. Die eine Seite wird
 * abgedunkelt, bis ihre <em>simulierte</em> Leuchtdichte höchstens {@link #DARK_LUMINANCE} beträgt, die andere mit
 * Weiß aufgehellt, bis sie mindestens {@link #LIGHT_LUMINANCE} erreicht. Daraus folgt ein WCAG-Kontrast von rund
 * 5:1 zwischen den beiden Seiten. Unbunte Farben bleiben unverändert. Grenze: Paarweise 4,5:1 ist wegen
 * {@code 4,5² ≤ 21 < 4,5³} für höchstens drei Helligkeitsstufen möglich; Farben derselben Seite werden nicht
 * voneinander getrennt.</p>
 */
public final class DaltonizePass {

    /** Höchste simulierte Leuchtdichte der abgedunkelten Seite. */
    public static final double DARK_LUMINANCE = 0.055;

    /** Niedrigste simulierte Leuchtdichte der aufgehellten Seite. */
    public static final double LIGHT_LUMINANCE = 0.52;

    /** Fragment-Shader (Quelle und Ziel in sRGB). */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            uniform sampler2D uSource;
            uniform mat3 uSimulation;
            uniform int uBlueYellow;
            uniform float uIntensity;
            out vec4 fragColor;
            vec3 toLinear(vec3 c) {
                return mix(c / 12.92, pow((c + 0.055) / 1.055, vec3(2.4)), step(vec3(0.04045), c));
            }
            vec3 toSrgb(vec3 c) {
                return mix(c * 12.92, 1.055 * pow(c, vec3(1.0 / 2.4)) - 0.055, step(vec3(0.0031308), c));
            }
            void main() {
                vec4 src = texelFetch(uSource, ivec2(gl_FragCoord.xy), 0);
                vec3 c = toLinear(clamp(src.rgb, 0.0, 1.0));
                float peak = max(c.r, max(c.g, c.b));
                float k = 0.0;
                if (peak > 1.0e-4) {
                    k = (uBlueYellow == 1 ? c.b - 0.5 * (c.r + c.g) : c.r - c.g) / peak;
                }
                float t = clamp((abs(k) - 0.15) / 0.35, 0.0, 1.0);
                float s = uIntensity * t * t * (3.0 - 2.0 * t);
                float lum = dot(clamp(uSimulation * c, 0.0, 1.0), vec3(0.2126, 0.7152, 0.0722));
                vec3 target = c;
                if (k > 0.0 && lum > 0.055) {
                    target = c * (0.055 / lum);
                } else if (k < 0.0 && lum < 0.52) {
                    target = c + (0.52 - lum) / (1.0 - lum) * (1.0 - c);
                }
                fragColor = vec4(toSrgb(mix(c, target, s)), src.a);
            }
            """;

    /** Machado-Matrizen (Schweregrad 1) in linearem RGB: Protan, Deutan, Tritan. */
    private static final double[][] SIMULATION = {
        {0.152286, 1.052583, -0.204868, 0.114503, 0.786281, 0.099216, -0.003882, -0.048116, 1.051998},
        {0.367322, 0.860646, -0.227968, 0.280085, 0.672501, 0.047413, -0.011820, 0.042940, 0.968881},
        {1.255528, -0.076749, -0.178779, -0.078411, 0.930809, 0.147602, 0.004733, 0.691367, 0.303900}
    };

    private DaltonizePass() {
    }

    /**
     * Simuliert die Wahrnehmung eines Dichromaten.
     *
     * @param mode {@code PROTANOPIA}, {@code DEUTERANOPIA} oder {@code TRITANOPIA}
     * @param srgb Farbe {@code r,g,b} in sRGB {@code 0..1}
     * @return wahrgenommene Farbe in linearem RGB
     */
    public static double[] simulateLinear(AccessibilityMode mode, float[] srgb) {
        double[] m = SIMULATION[type(mode)];
        double[] c = {toLinear(srgb[0]), toLinear(srgb[1]), toLinear(srgb[2])};
        double[] out = new double[3];
        for (int i = 0; i < 3; i++) {
            out[i] = clamp(m[3 * i] * c[0] + m[3 * i + 1] * c[1] + m[3 * i + 2] * c[2]);
        }
        return out;
    }

    /**
     * WCAG-Kontrastverhältnis zweier linearer Farben.
     *
     * @param a erste Farbe
     * @param b zweite Farbe
     * @return Verhältnis {@code 1..21}
     */
    public static double contrastRatio(double[] a, double[] b) {
        double la = luminance(a);
        double lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    /**
     * Korrigiert eine Farbe (CPU-Referenz des Shaders).
     *
     * @param mode      Sehschwäche
     * @param intensity Stärke {@code 0..1}
     * @param srgb      Farbe in sRGB
     * @return korrigierte Farbe in sRGB
     */
    public static float[] correct(AccessibilityMode mode, float intensity, float[] srgb) {
        int type = type(mode);
        double[] c = {toLinear(srgb[0]), toLinear(srgb[1]), toLinear(srgb[2])};
        double peak = Math.max(c[0], Math.max(c[1], c[2]));
        double k = 0.0;
        if (peak > 1e-4) {
            k = (type == 2 ? c[2] - 0.5 * (c[0] + c[1]) : c[0] - c[1]) / peak;
        }
        double t = clamp((Math.abs(k) - 0.15) / 0.35);
        double s = intensity * t * t * (3.0 - 2.0 * t);
        double lum = luminance(simulateLinear(mode, srgb));
        float[] out = new float[3];
        for (int i = 0; i < 3; i++) {
            double target = c[i];
            if (k > 0.0 && lum > DARK_LUMINANCE) {
                target = c[i] * (DARK_LUMINANCE / lum);
            } else if (k < 0.0 && lum < LIGHT_LUMINANCE) {
                target = c[i] + (LIGHT_LUMINANCE - lum) / (1.0 - lum) * (1.0 - c[i]);
            }
            double v = c[i] + (target - c[i]) * s;
            out[i] = (float) (v <= 0.0031308 ? v * 12.92 : 1.055 * Math.pow(v, 1.0 / 2.4) - 0.055);
        }
        return out;
    }

    private static int type(AccessibilityMode mode) {
        return switch (mode) {
            case PROTANOPIA -> 0;
            case DEUTERANOPIA -> 1;
            case TRITANOPIA -> 2;
            case NONE, HIGH_CONTRAST, GRAYSCALE -> throw new IllegalArgumentException("Keine Dichromasie: " + mode);
        };
    }

    private static double luminance(double[] c) {
        return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2];
    }

    private static double toLinear(double v) {
        double c = clamp(v);
        return c <= 0.04045 ? c / 12.92 : Math.pow((c + 0.055) / 1.055, 2.4);
    }

    private static double clamp(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }

    /** GPU-Ausführung. */
    public static final class GlPass implements AutoCloseable {

        private final FullscreenProgram pass = new FullscreenProgram(FRAGMENT_SHADER_GLSL);

        /** Legt das Programm an (verlangt einen aktuellen GL-Kontext). */
        public GlPass() {
        }

        /**
         * Rendert die Korrektur.
         *
         * @param sourceTexture Quelltextur
         * @param mode          Sehschwäche
         * @param intensity     Stärke
         * @param targetFbo     Ziel
         * @param width         Breite
         * @param height        Höhe
         */
        public void render(int sourceTexture, AccessibilityMode mode, float intensity, int targetFbo, int width,
                           int height) {
            double[] m = SIMULATION[type(mode)];
            ShaderProgram p = pass.begin(targetFbo, width, height);
            float[] columns = new float[9];
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 3; col++) {
                    columns[col * 3 + row] = (float) m[row * 3 + col];
                }
            }
            GL20.glUniformMatrix3fv(p.getUniformLocation("uSimulation"), false, columns);
            p.setUniformInt("uBlueYellow", type(mode) == 2 ? 1 : 0);
            p.setUniformFloat("uIntensity", intensity);
            pass.texture(0, "uSource", sourceTexture);
            pass.draw();
        }

        @Override
        public void close() {
            pass.close();
        }
    }
}

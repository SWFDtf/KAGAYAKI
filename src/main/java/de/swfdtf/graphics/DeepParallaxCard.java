package de.swfdtf.graphics;

/**
 * Tiefenparallaxe innerhalb eines Portraits per Steep-Parallax-Raymarching ({@code #1551}).
 *
 * <p>Die Höhenkarte ({@code 1} = vorne) beschreibt ein Höhenfeld. Der Sichtstrahl eines Pixels läuft mit wachsender
 * Tiefe {@code d} durch die Textur ({@code uv(d) = uv + shift·d}); die erste Stelle, an der er unter die Oberfläche
 * taucht, bestimmt die Farbe und wird per Intervallhalbierung verfeinert. Die Schrittzahl ist so gewählt, dass ein
 * Schritt höchstens einen halben Texel weit wandert, damit auch dünne Strähnen nicht übersprungen werden.</p>
 */
public final class DeepParallaxCard {

    /** Fragment-Shader. */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            uniform sampler2D uColor;
            uniform sampler2D uHeight;
            uniform vec2 uShift;
            uniform int uSteps;
            out vec4 fragColor;
            ivec2 texel(vec2 p) {
                return clamp(ivec2(floor(p)), ivec2(0), textureSize(uColor, 0) - 1);
            }
            float depthAt(vec2 p) {
                return 1.0 - texelFetch(uHeight, texel(p), 0).r;
            }
            void main() {
                vec2 p = gl_FragCoord.xy;
                float lo = 0.0;
                float hi = 1.0;
                for (int i = 0; i <= uSteps; ++i) {
                    float d = float(i) / float(uSteps);
                    if (d >= depthAt(p + uShift * d) - 1.0e-4) {
                        hi = d;
                        break;
                    }
                    lo = d;
                }
                for (int i = 0; i < 6; ++i) {
                    float mid = 0.5 * (lo + hi);
                    if (mid >= depthAt(p + uShift * mid) - 1.0e-4) {
                        hi = mid;
                    } else {
                        lo = mid;
                    }
                }
                fragColor = texelFetch(uColor, texel(p + uShift * hi), 0);
            }
            """;

    private DeepParallaxCard() {
    }

    /**
     * Versatz in Texeln aus der Zeigerposition über der Karte.
     *
     * @param pointerX  Zeiger X relativ zur Kartenmitte, {@code -1..1}
     * @param pointerY  Zeiger Y relativ zur Kartenmitte, {@code -1..1}
     * @param maxTexels größter Versatz zwischen vorderster und hinterster Tiefe
     * @return Versatz {@code x,y}
     */
    public static float[] shiftFor(float pointerX, float pointerY, float maxTexels) {
        return new float[]{Math.max(-1.0f, Math.min(1.0f, pointerX)) * maxTexels,
            Math.max(-1.0f, Math.min(1.0f, pointerY)) * maxTexels};
    }

    /**
     * Schrittzahl zum Versatz.
     *
     * @param shiftX Versatz X in Texeln
     * @param shiftY Versatz Y in Texeln
     * @return Schritte
     */
    public static int steps(float shiftX, float shiftY) {
        return Math.max(16, (int) Math.ceil(Math.hypot(shiftX, shiftY) * 2.0));
    }

    /**
     * CPU-Referenz.
     *
     * @param rgb     Farbe, {@code 3·w·h}
     * @param heights Höhe, {@code w·h} in {@code 0..1}
     * @param width   Breite
     * @param height  Höhe
     * @param shiftX  Versatz X in Texeln
     * @param shiftY  Versatz Y in Texeln
     * @return Ausgabe
     */
    public static float[] render(float[] rgb, float[] heights, int width, int height, float shiftX, float shiftY) {
        int steps = steps(shiftX, shiftY);
        float[] out = new float[rgb.length];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float px = x + 0.5f;
                float py = y + 0.5f;
                float lo = 0.0f;
                float hi = 1.0f;
                for (int i = 0; i <= steps; i++) {
                    float d = (float) i / steps;
                    if (below(heights, width, height, px + shiftX * d, py + shiftY * d, d)) {
                        hi = d;
                        break;
                    }
                    lo = d;
                }
                for (int i = 0; i < 6; i++) {
                    float mid = 0.5f * (lo + hi);
                    if (below(heights, width, height, px + shiftX * mid, py + shiftY * mid, mid)) {
                        hi = mid;
                    } else {
                        lo = mid;
                    }
                }
                int from = texel(width, height, px + shiftX * hi, py + shiftY * hi);
                System.arraycopy(rgb, from * 3, out, (y * width + x) * 3, 3);
            }
        }
        return out;
    }

    private static int texel(int width, int height, float x, float y) {
        int tx = Math.max(0, Math.min(width - 1, (int) Math.floor(x)));
        int ty = Math.max(0, Math.min(height - 1, (int) Math.floor(y)));
        return ty * width + tx;
    }

    private static boolean below(float[] heights, int width, int height, float x, float y, float depth) {
        return depth >= 1.0f - heights[texel(width, height, x, y)] - 1.0e-4f;
    }

    /** GPU-Ausführung. */
    public static final class GlPass implements AutoCloseable {

        private final FullscreenProgram pass = new FullscreenProgram(FRAGMENT_SHADER_GLSL);

        /** Legt das Programm an (verlangt einen aktuellen GL-Kontext). */
        public GlPass() {
        }

        /**
         * Rendert die Karte.
         *
         * @param colorTexture  Farbe
         * @param heightTexture Höhe (Rotkanal)
         * @param shiftX        Versatz X in Texeln
         * @param shiftY        Versatz Y in Texeln
         * @param targetFbo     Ziel
         * @param width         Breite
         * @param height        Höhe
         */
        public void render(int colorTexture, int heightTexture, float shiftX, float shiftY, int targetFbo, int width,
                           int height) {
            ShaderProgram p = pass.begin(targetFbo, width, height);
            p.setUniformVec2("uShift", shiftX, shiftY);
            p.setUniformInt("uSteps", steps(shiftX, shiftY));
            pass.texture(0, "uColor", colorTexture);
            pass.texture(1, "uHeight", heightTexture);
            pass.draw();
        }

        @Override
        public void close() {
            pass.close();
        }
    }
}

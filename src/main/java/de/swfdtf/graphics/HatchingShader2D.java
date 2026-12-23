package de.swfdtf.graphics;

/**
 * Schraffur-Schattierung mit sechs verschachtelten Tonstufen ({@code #1540}).
 *
 * <p>Jede Stufe fügt der helleren eine weitere Federstrich-Schar hinzu (verschachtelte Tonal-Art-Map); zwischen zwei
 * Stufen wird linear überblendet, sodass es keine harten Bänder gibt. Strichbreite und -abstand sind in logischen
 * Pixeln angegeben und skalieren mit dem Anzeigefaktor, nicht mit dem Motiv.</p>
 */
public final class HatchingShader2D {

    /** Anzahl der Schraffur-Dichten. */
    public static final int LEVELS = 6;

    /** Winkel (Grad), Phase (Anteil des Abstands) je Strichschar. */
    private static final float[][] FAMILIES = {{45, 0.0f}, {-45, 0.0f}, {45, 0.5f}, {-45, 0.5f}, {0, 0.25f},
        {90, 0.75f}};

    private static final float SPACING = 8.0f;
    private static final float STROKE_WIDTH = 1.4f;

    /** Fragment-Shader; dunkle Quellpixel erhalten dichte Schraffur. */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            uniform sampler2D uSource;
            uniform float uScale;
            uniform vec3 uInk;
            uniform vec3 uPaper;
            out vec4 fragColor;
            const vec2 FAMILIES[6] = vec2[6](vec2(45.0, 0.0), vec2(-45.0, 0.0), vec2(45.0, 0.5), vec2(-45.0, 0.5),
                    vec2(0.0, 0.25), vec2(90.0, 0.75));
            float stroke(vec2 p, vec2 family) {
                float a = radians(family.x);
                float spacing = 8.0 * uScale;
                float d = fract((-sin(a) * p.x + cos(a) * p.y) / spacing - family.y);
                float dist = min(d, 1.0 - d) * spacing;
                return clamp(0.7 * uScale - dist + 0.5, 0.0, 1.0);
            }
            void main() {
                vec3 src = texelFetch(uSource, ivec2(gl_FragCoord.xy), 0).rgb;
                float level = clamp(1.0 - dot(src, vec3(0.2126, 0.7152, 0.0722)), 0.0, 1.0) * 6.0;
                float clear = 1.0;
                float ink = 0.0;
                for (int i = 0; i < 6; ++i) {
                    float previous = 1.0 - clear;
                    clear *= 1.0 - stroke(gl_FragCoord.xy, FAMILIES[i]);
                    ink += clamp(level - float(i), 0.0, 1.0) * ((1.0 - clear) - previous);
                }
                fragColor = vec4(mix(uPaper, uInk, ink), 1.0);
            }
            """;

    private HatchingShader2D() {
    }

    /**
     * Tintendeckung eines Pixels.
     *
     * @param x        Pixelmitte X
     * @param y        Pixelmitte Y
     * @param darkness Dunkelheit {@code 0..1}
     * @param scale    Anzeigefaktor (Gerätepixel je logischem Pixel)
     * @return Deckung {@code 0..1}
     */
    public static float coverage(float x, float y, float darkness, float scale) {
        float level = Math.max(0.0f, Math.min(1.0f, darkness)) * LEVELS;
        float clear = 1.0f;
        float ink = 0.0f;
        float spacing = SPACING * scale;
        for (int i = 0; i < LEVELS; i++) {
            double a = Math.toRadians(FAMILIES[i][0]);
            float d = ((float) -Math.sin(a) * x + (float) Math.cos(a) * y) / spacing - FAMILIES[i][1];
            d -= (float) Math.floor(d);
            float dist = Math.min(d, 1.0f - d) * spacing;
            float stroke = Math.max(0.0f, Math.min(1.0f, STROKE_WIDTH * 0.5f * scale - dist + 0.5f));
            float previous = 1.0f - clear;
            clear *= 1.0f - stroke;
            ink += Math.max(0.0f, Math.min(1.0f, level - i)) * (1.0f - clear - previous);
        }
        return ink;
    }

    /** GPU-Ausführung. */
    public static final class GlPass implements AutoCloseable {

        private final FullscreenProgram pass = new FullscreenProgram(FRAGMENT_SHADER_GLSL);

        /** Legt das Programm an (verlangt einen aktuellen GL-Kontext). */
        public GlPass() {
        }

        /**
         * Rendert die Schraffur (schwarze Tinte auf weißem Papier).
         *
         * @param sourceTexture Quelle
         * @param scale         Anzeigefaktor
         * @param targetFbo     Ziel
         * @param width         Breite
         * @param height        Höhe
         */
        public void render(int sourceTexture, float scale, int targetFbo, int width, int height) {
            ShaderProgram p = pass.begin(targetFbo, width, height);
            p.setUniformFloat("uScale", scale);
            org.lwjgl.opengl.GL20.glUniform3f(p.getUniformLocation("uInk"), 0.0f, 0.0f, 0.0f);
            org.lwjgl.opengl.GL20.glUniform3f(p.getUniformLocation("uPaper"), 1.0f, 1.0f, 1.0f);
            pass.texture(0, "uSource", sourceTexture);
            pass.draw();
        }

        @Override
        public void close() {
            pass.close();
        }
    }
}

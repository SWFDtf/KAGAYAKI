package de.swfdtf.graphics;

/**
 * Stochastische Transparenz für Schattenwerfer und Laub ({@code #1543}): Fragmente werden gegen eine je Bild
 * wechselnde Schwelle verworfen, sodass der Tiefentest ohne Sortierung stimmt; {@link TemporalAntiAliasing} mittelt
 * das Muster zu glatten Verläufen.
 *
 * <p>Im Raum liegen neun Stufen gekachelt, sodass jedes 3×3-Fenster alle enthält (das Varianz-Clipping des TAA sieht
 * dann beide Werte), in der Zeit läuft eine Goldene-Schnitt-Folge. Die Rechnung ist ganzzahlig und damit auf CPU und
 * GPU bitgleich. Nahe Deckung {@code 0} und {@code 1} (unter {@code 1/9}) bleibt durch das Clipping eine kleine
 * Verschiebung.</p>
 */
public final class StochasticAlphaPass {

    /** Fragment-Shader des Werfers: Deckung aus dem Rotkanal, verworfene Fragmente schreiben keine Tiefe. */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            uniform sampler2D uAlpha;
            uniform int uFrame;
            out vec4 fragColor;
            void main() {
                uvec2 p = uvec2(gl_FragCoord.xy);
                uint h = (p.x % 3u + 3u * (p.y % 3u)) * 477218588u + uint(uFrame) * 2654435769u;
                if (texelFetch(uAlpha, ivec2(p), 0).r <= float(h >> 8u) / 16777216.0) {
                    discard;
                }
                fragColor = vec4(1.0);
            }
            """;

    private StochasticAlphaPass() {
    }

    /**
     * Schwelle eines Pixels.
     *
     * @param x     Spalte
     * @param y     Zeile
     * @param frame Bildnummer
     * @return Schwelle in {@code [0, 1)}
     */
    public static float threshold(int x, int y, int frame) {
        int h = (x % 3 + 3 * (y % 3)) * 477218588 + frame * (int) 2654435769L;
        return (h >>> 8) / 16777216.0f;
    }

    /**
     * Deckungstest.
     *
     * @param alpha Deckung
     * @param x     Spalte
     * @param y     Zeile
     * @param frame Bildnummer
     * @return ob das Fragment geschrieben wird
     */
    public static boolean covers(float alpha, int x, int y, int frame) {
        return alpha > threshold(x, y, frame);
    }

    /** GPU-Ausführung. */
    public static final class GlPass implements AutoCloseable {

        private final FullscreenProgram pass = new FullscreenProgram(FRAGMENT_SHADER_GLSL);

        /** Legt das Programm an (verlangt einen aktuellen GL-Kontext). */
        public GlPass() {
        }

        /**
         * Zeichnet die geditherte Deckung weiß auf den vorhandenen Zielinhalt.
         *
         * @param alphaTexture Deckung
         * @param frame        Bildnummer
         * @param targetFbo    Ziel
         * @param width        Breite
         * @param height       Höhe
         */
        public void render(int alphaTexture, int frame, int targetFbo, int width, int height) {
            pass.begin(targetFbo, width, height).setUniformInt("uFrame", frame);
            pass.texture(0, "uAlpha", alphaTexture);
            pass.draw();
        }

        @Override
        public void close() {
            pass.close();
        }
    }
}

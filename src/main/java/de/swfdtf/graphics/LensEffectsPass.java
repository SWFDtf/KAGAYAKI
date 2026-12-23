package de.swfdtf.graphics;

/**
 * Objektiv-Nachbearbeitung: Verzeichnung, chromatische Aberration und Vignette, an die Brennweite gekoppelt
 * ({@code #1689}).
 *
 * <p>Divisionsmodell: {@code quelle = ausgabe / (1 + k·r²)} mit {@code r} in halben Bildhöhen. Die Umkehrung ist
 * geschlossen lösbar. Picking bildet den Mauspunkt mit {@link #toSource} auf die unverzerrte Szene ab, also mit
 * derselben Abbildung wie der Shader; {@link #toOutput} platziert Overlays. Grün ist der Referenzkanal.</p>
 */
public final class LensEffectsPass implements AutoCloseable {

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uScene;
            uniform vec2 uViewport;
            uniform vec4 uLens;
            out vec4 fragColor;
            void main() {
                float aspect = uViewport.x / uViewport.y;
                vec2 p = (gl_FragCoord.xy / uViewport * 2.0 - 1.0) * vec2(aspect, 1.0);
                vec2 s = p / (1.0 + uLens.x * dot(p, p));
                vec2 toUv = vec2(0.5 / aspect, 0.5);
                float shift = uLens.y * dot(s, s);
                float r = texture(uScene, s * (1.0 + shift) * toUv + 0.5).r;
                vec4 g = texture(uScene, s * toUv + 0.5);
                float b = texture(uScene, s * (1.0 - shift) * toUv + 0.5).b;
                float fall = 1.0 + dot(p, p) * uLens.z * uLens.z;
                fragColor = vec4(vec3(r, g.g, b) / mix(1.0, fall * fall, uLens.w), g.a);
            }
            """;

    /**
     * Objektivparameter.
     *
     * @param k Verzeichnungskoeffizient ({@code < 0} Tonne, {@code > 0} Kissen)
     * @param chroma radialer Farbversatz
     * @param tanHalfFov Tangens des halben vertikalen Bildwinkels
     * @param vignette Stärke der cos⁴-Vignette in {@code [0, 1]}
     */
    public record Lens(double k, double chroma, double tanHalfFov, double vignette) {

        /**
         * Leitet die Werte aus der Brennweite ab (Kleinbild, 24 mm Sensorhöhe; unter 40 mm Tonne).
         *
         * @param focalMm Brennweite in Millimetern
         * @param strength Effektstärke in {@code [0, 1]}
         * @param aspect Breite durch Höhe
         * @return Objektiv mit über das ganze Bild monotoner Verzeichnung
         */
        public static Lens forFocalLength(double focalMm, double strength, double aspect) {
            if (!(focalMm > 0) || !(aspect > 0)) {
                throw new IllegalArgumentException("Brennweite und Seitenverhältnis müssen positiv sein");
            }
            double limit = 0.5 / (1 + aspect * aspect);
            double k = Math.clamp(strength * 0.12 * (focalMm - 40) / focalMm, -limit, limit);
            return new Lens(k, strength * 0.004 * 35 / focalMm, 12 / focalMm, strength);
        }
    }

    private final FullscreenProgram program = new FullscreenProgram(FRAGMENT);

    /** Übersetzt den Shader; benötigt einen GL-Kontext. */
    public LensEffectsPass() {
    }

    /**
     * Ausgabepunkt nach Szenenpunkt (für Picking), Koordinaten in halben Bildhöhen um die Mitte.
     *
     * @param lens Objektiv
     * @param x Ausgabe X
     * @param y Ausgabe Y
     * @return Punkt in der unverzerrten Szene
     */
    public static double[] toSource(Lens lens, double x, double y) {
        double f = 1 / (1 + lens.k() * (x * x + y * y));
        return new double[] {x * f, y * f};
    }

    /**
     * Exakte Umkehrung von {@link #toSource} für alle im Bild sichtbaren Szenenpunkte.
     *
     * @param lens Objektiv
     * @param x Szene X
     * @param y Szene Y
     * @return Punkt im verzerrten Bild
     */
    public static double[] toOutput(Lens lens, double x, double y) {
        double r2 = x * x + y * y;
        double f = 2 / (1 + Math.sqrt(Math.max(0, 1 - 4 * lens.k() * r2)));
        return new double[] {x * f, y * f};
    }

    /**
     * Zeichnet die Szene durch das Objektiv.
     *
     * @param sceneTexture Szene (linear gefiltert)
     * @param targetFbo Ziel
     * @param width Breite
     * @param height Höhe
     * @param lens Objektiv
     */
    public void render(int sceneTexture, int targetFbo, int width, int height, Lens lens) {
        ShaderProgram shader = program.begin(targetFbo, width, height);
        program.texture(0, "uScene", sceneTexture);
        shader.setUniformVec2("uViewport", width, height);
        shader.setUniformVec4("uLens", (float) lens.k(), (float) lens.chroma(), (float) lens.tanHalfFov(),
                (float) lens.vignette());
        program.draw();
    }

    @Override
    public void close() {
        program.close();
    }
}

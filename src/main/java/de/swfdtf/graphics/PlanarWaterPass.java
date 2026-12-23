package de.swfdtf.graphics;

/**
 * Planare Wasserfläche: Brechung, Beer-Lambert-Absorption nach Wassertiefe, Uferschaum und animierte
 * Grund-Kaustiken ({@code #1694}).
 *
 * <p>Eingaben sind die Szene ohne Wasser und je Pixel die Wassertiefe in Metern über dem Grund
 * ({@code 0} = trocken). Der Weg durch das Wasser ist diese Tiefe (senkrechter Blick).</p>
 */
public final class PlanarWaterPass implements AutoCloseable {

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uScene;
            uniform sampler2D uDepth;
            uniform vec2 uViewport;
            uniform vec4 uAbsorption;
            uniform vec4 uDeepColor;
            uniform vec4 uWave;
            out vec4 fragColor;
            void main() {
                vec2 uv = gl_FragCoord.xy / uViewport;
                float depth = texture(uDepth, uv).r;
                if (depth <= 0.0) { fragColor = texture(uScene, uv); return; }
                float t = uWave.x;
                vec2 slope = vec2(cos(uv.x * 40.0 + t * 2.0), sin(uv.y * 34.0 + t * 1.7));
                vec2 ruv = uv + slope * uWave.y * min(depth, 1.0);
                if (texture(uDepth, ruv).r <= 0.0) ruv = uv;
                float d = texture(uDepth, ruv).r;
                vec2 q = ruv * 30.0;
                float c = sin(q.x + sin(q.y + t)) + sin(q.y * 1.3 - t * 1.4 + sin(q.x));
                float caustic = pow(max(1.0 - abs(c), 0.0), 4.0) * uWave.z * exp(-d * 0.5);
                vec3 bed = texture(uScene, ruv).rgb * (1.0 + caustic);
                vec3 trans = exp(-uAbsorption.rgb * d);
                vec3 color = bed * trans + uDeepColor.rgb * (1.0 - trans);
                float foam = (1.0 - smoothstep(0.0, max(uWave.w, 1e-4), depth)) * (0.75 + 0.25 * slope.x);
                fragColor = vec4(mix(color, vec3(0.95), foam), 1.0);
            }
            """;

    /**
     * Wassereigenschaften.
     *
     * @param absorption Absorptionskoeffizient je Meter (RGB)
     * @param deepColor Farbe unendlich tiefen Wassers
     * @param refraction Stärke der Brechung in UV-Einheiten
     * @param caustics Helligkeit der Kaustiken
     * @param foamDepth Wassertiefe in Metern, bis zu der Schaum liegt
     */
    public record Water(float[] absorption, float[] deepColor, float refraction, float caustics, float foamDepth) {
    }

    private final FullscreenProgram program = new FullscreenProgram(FRAGMENT);

    /** Übersetzt den Shader; benötigt einen GL-Kontext. */
    public PlanarWaterPass() {
    }

    /**
     * Beer-Lambert-Farbe ohne Brechung, Kaustik und Schaum.
     *
     * @param water Wasser
     * @param bed Grundfarbe
     * @param depthM Wassertiefe in Metern
     * @return Farbe an der Oberfläche
     */
    public static float[] absorb(Water water, float[] bed, float depthM) {
        float[] out = new float[3];
        for (int i = 0; i < 3; i++) {
            float t = (float) Math.exp(-water.absorption()[i] * depthM);
            out[i] = bed[i] * t + water.deepColor()[i] * (1f - t);
        }
        return out;
    }

    /**
     * Rendert das Wasser über die Szene.
     *
     * @param sceneTexture Szene ohne Wasser
     * @param depthTexture Wassertiefe in Metern (R, Float)
     * @param targetFbo Ziel
     * @param width Breite
     * @param height Höhe
     * @param water Wassereigenschaften
     * @param time Zeit in Sekunden
     */
    public void render(int sceneTexture, int depthTexture, int targetFbo, int width, int height, Water water,
                       float time) {
        ShaderProgram shader = program.begin(targetFbo, width, height);
        program.texture(0, "uScene", sceneTexture);
        program.texture(1, "uDepth", depthTexture);
        shader.setUniformVec2("uViewport", width, height);
        shader.setUniformVec4("uAbsorption", water.absorption()[0], water.absorption()[1],
                water.absorption()[2], 0f);
        shader.setUniformVec4("uDeepColor", water.deepColor()[0], water.deepColor()[1], water.deepColor()[2], 0f);
        shader.setUniformVec4("uWave", time, water.refraction(), water.caustics(), water.foamDepth());
        program.draw();
    }

    @Override
    public void close() {
        program.close();
    }
}

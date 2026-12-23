package de.swfdtf.graphics;

/**
 * Kontrastadaptives Schärfen (Verfahren nach AMD FidelityFX CAS, eigene Umsetzung) beim Hochskalieren vor der
 * UI-Komposition. Das Ergebnis wird auf Minimum und Maximum der Nachbarschaft begrenzt und erzeugt deshalb
 * keine Ringing-Halos ({@code #1732}).
 */
public final class CasSharpenPass implements AutoCloseable {

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uSource;
            uniform vec2 uTargetSize;
            uniform float uSharpness;
            out vec4 fragColor;
            void main() {
                vec2 uv = gl_FragCoord.xy / uTargetSize;
                vec2 t = 1.0 / uTargetSize;
                vec3 c = texture(uSource, uv).rgb;
                vec3 n = texture(uSource, uv + vec2(0.0, t.y)).rgb;
                vec3 s = texture(uSource, uv - vec2(0.0, t.y)).rgb;
                vec3 e = texture(uSource, uv + vec2(t.x, 0.0)).rgb;
                vec3 w = texture(uSource, uv - vec2(t.x, 0.0)).rgb;
                vec3 mn = min(c, min(min(n, s), min(e, w)));
                vec3 mx = max(c, max(max(n, s), max(e, w)));
                vec3 amp = sqrt(clamp(min(mn, 1.0 - mx) / max(mx, vec3(1e-4)), 0.0, 1.0));
                vec3 k = -amp / mix(8.0, 5.0, uSharpness);
                vec3 result = ((n + s + e + w) * k + c) / (1.0 + 4.0 * k);
                fragColor = vec4(clamp(result, mn, mx), 1.0);
            }
            """;

    private final FullscreenProgram pass = new FullscreenProgram(FRAGMENT);

    /** Übersetzt den Shader; braucht einen aktiven GL-Kontext. */
    public CasSharpenPass() {
    }

    /**
     * Skaliert und schärft.
     *
     * @param source niedrig aufgelöstes Bild (linear gefiltert)
     * @param sharpness 0 bis 1
     * @param targetFbo Ziel in nativer Größe
     * @param width Breite
     * @param height Höhe
     */
    public void render(int source, float sharpness, int targetFbo, int width, int height) {
        ShaderProgram p = pass.begin(targetFbo, width, height);
        p.setUniformVec2("uTargetSize", width, height);
        p.setUniformFloat("uSharpness", Math.max(0f, Math.min(1f, sharpness)));
        pass.texture(0, "uSource", source);
        pass.draw();
    }

    @Override
    public void close() {
        pass.close();
    }
}

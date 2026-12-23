package de.swfdtf.graphics;

/**
 * Tiefenunschärfe mit ovalem Bokeh anamorpher Objektive: Zerstreuungskreise sind um {@code squeezeRatio}
 * vertikal gestreckt ({@code #1730}). Horizontale Flares liefert {@link AnamorphicFlarePass}.
 */
public final class AnamorphicBokehPass implements AutoCloseable {

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uSource;
            uniform sampler2D uCoc;
            uniform float uSqueeze;
            out vec4 fragColor;
            void main() {
                ivec2 p = ivec2(gl_FragCoord.xy);
                ivec2 last = textureSize(uSource, 0) - 1;
                float rx = clamp(texelFetch(uCoc, p, 0).r, 0.0, 16.0);
                float ry = rx * uSqueeze;
                if (rx < 0.5) {
                    fragColor = texelFetch(uSource, p, 0);
                    return;
                }
                vec4 sum = vec4(0.0);
                float n = 0.0;
                for (int y = -int(ry); y <= int(ry); ++y) {
                    for (int x = -int(rx); x <= int(rx); ++x) {
                        vec2 e = vec2(float(x) / rx, float(y) / ry);
                        if (dot(e, e) <= 1.0) {
                            sum += texelFetch(uSource, clamp(p + ivec2(x, y), ivec2(0), last), 0);
                            n += 1.0;
                        }
                    }
                }
                fragColor = sum / n;
            }
            """;

    private final FullscreenProgram pass = new FullscreenProgram(FRAGMENT);

    /** Übersetzt den Shader; braucht einen aktiven GL-Kontext. */
    public AnamorphicBokehPass() {
    }

    /**
     * Rendert die Unschärfe.
     *
     * @param source Szenenfarbe
     * @param coc Zerstreuungsradius in Pixeln (Rotkanal, bis 16)
     * @param squeezeRatio vertikale Streckung, z. B. 2,0
     * @param targetFbo Ziel
     * @param width Breite
     * @param height Höhe
     */
    public void render(int source, int coc, float squeezeRatio, int targetFbo, int width, int height) {
        if (!(squeezeRatio > 0)) {
            throw new IllegalArgumentException("squeezeRatio must be > 0");
        }
        ShaderProgram p = pass.begin(targetFbo, width, height);
        p.setUniformFloat("uSqueeze", squeezeRatio);
        pass.texture(0, "uSource", source);
        pass.texture(1, "uCoc", coc);
        pass.draw();
    }

    @Override
    public void close() {
        pass.close();
    }
}

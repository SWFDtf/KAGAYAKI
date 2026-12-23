package de.swfdtf.graphics;

/**
 * Tuschelinien konstanter Pixelbreite per Sobel-Kantenerkennung auf linearer Tiefe und Normalen
 * ({@code #1737}). Eingabe ist eine Textur mit Normale in RGB und linearer Tiefe in A.
 */
public final class DepthNormalOutlinePass implements AutoCloseable {

    private static final String FRAGMENT = """
            #version 330 core
            uniform sampler2D uNormalDepth;
            uniform sampler2D uColor;
            uniform int uWidth;
            out vec4 fragColor;
            vec4 at(ivec2 p) {
                return texelFetch(uNormalDepth, clamp(p, ivec2(0), textureSize(uNormalDepth, 0) - 1), 0);
            }
            bool differs(vec4 a, vec4 b) {
                return distance(a.xyz, b.xyz) > 0.3 || abs(a.a - b.a) > 0.05 * min(a.a, b.a);
            }
            bool edge(ivec2 q) {
                vec4 gx = vec4(0.0), gy = vec4(0.0);
                for (int y = -1; y <= 1; ++y) {
                    for (int x = -1; x <= 1; ++x) {
                        vec4 v = at(q + ivec2(x, y));
                        gx += v * float(x * (2 - abs(y)));
                        gy += v * float(y * (2 - abs(x)));
                    }
                }
                vec4 c = at(q);
                bool sobel = length(vec2(length(gx.xyz), length(gy.xyz))) > 0.3
                        || length(vec2(gx.a, gy.a)) > 0.05 * c.a;
                // Nur eine Seite der Sobel-Antwort markieren, damit die Grundlinie genau 1 px breit ist.
                return sobel && (differs(c, at(q + ivec2(1, 0))) || differs(c, at(q + ivec2(0, 1))));
            }
            void main() {
                ivec2 p = ivec2(gl_FragCoord.xy);
                bool ink = false;
                for (int y = -((uWidth - 1) / 2); y <= uWidth / 2 && !ink; ++y) {
                    for (int x = -((uWidth - 1) / 2); x <= uWidth / 2 && !ink; ++x) {
                        ink = edge(p + ivec2(x, y));
                    }
                }
                fragColor = ink ? vec4(0.0, 0.0, 0.0, 1.0) : texelFetch(uColor, p, 0);
            }
            """;

    private final FullscreenProgram pass = new FullscreenProgram(FRAGMENT);

    /** Übersetzt den Shader; braucht einen aktiven GL-Kontext. */
    public DepthNormalOutlinePass() {
    }

    /**
     * Zeichnet die Linien über das Farbbild.
     *
     * @param normalDepth Normale und lineare Tiefe
     * @param color Farbbild
     * @param lineWidth Breite in Pixeln, 1 bis 3
     * @param targetFbo Ziel
     * @param width Breite
     * @param height Höhe
     */
    public void render(int normalDepth, int color, int lineWidth, int targetFbo, int width, int height) {
        if (lineWidth < 1 || lineWidth > 3) {
            throw new IllegalArgumentException("lineWidth 1..3");
        }
        ShaderProgram p = pass.begin(targetFbo, width, height);
        p.setUniformInt("uWidth", lineWidth);
        pass.texture(0, "uNormalDepth", normalDepth);
        pass.texture(1, "uColor", color);
        pass.draw();
    }

    @Override
    public void close() {
        pass.close();
    }
}

package de.swfdtf.graphics;

/**
 * Konturen, Neon-Glow und Bevel aus Distanzfeldern ({@code #1465}). Alle Breiten sind Bildschirmpixel: der Abstand
 * wird über den SDF-Gradienten und {@code dFdx}/{@code dFdy} umgerechnet und bleibt bei jeder (auch
 * nicht-uniformen) Skalierung konstant. Form ist ein abgerundetes Rechteck oder, mit {@code uUseField = 1}, ein
 * beliebiges Distanzfeld in lokalen Einheiten. Ausgabe vormultipliziert.
 */
public final class SdfStylePass {

    /** Maximale Anzahl Konturbänder. */
    public static final int MAX_BANDS = 4;

    /** Fragment-Shader; {@code vLocal} sind lokale Koordinaten um die Formmitte. */
    public static final String FRAGMENT_GLSL = """
            #version 330 core
            in vec2 vLocal;
            uniform int uUseField;
            uniform sampler2D uField;
            uniform vec2 uFieldSize;
            uniform vec2 uHalfSize;
            uniform float uCorner;
            uniform vec4 uFill;
            uniform int uBandCount;
            uniform float uBandWidth[4];
            uniform vec4 uBandColor[4];
            uniform float uGlowRadius;
            uniform vec4 uGlowColor;
            uniform float uBevelWidth;
            uniform vec2 uLightDir;
            out vec4 fragColor;
            float fieldAt(vec2 p) {
                return textureLod(uField, p / uFieldSize + 0.5, 0.0).r;
            }
            float boxSdf(vec2 p) {
                vec2 q = abs(p) - uHalfSize + uCorner;
                return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - uCorner;
            }
            vec2 boxGradient(vec2 p) {
                vec2 q = abs(p) - uHalfSize + uCorner;
                vec2 s = vec2(p.x < 0.0 ? -1.0 : 1.0, p.y < 0.0 ? -1.0 : 1.0);
                if (q.x > 0.0 && q.y > 0.0) {
                    return s * normalize(q);
                }
                return q.x > q.y ? vec2(s.x, 0.0) : vec2(0.0, s.y);
            }
            void main() {
                float d;
                vec2 n;
                if (uUseField == 1) {
                    vec2 e = uFieldSize / vec2(textureSize(uField, 0));
                    d = fieldAt(vLocal);
                    n = vec2(fieldAt(vLocal + vec2(e.x, 0.0)) - fieldAt(vLocal - vec2(e.x, 0.0)),
                             fieldAt(vLocal + vec2(0.0, e.y)) - fieldAt(vLocal - vec2(0.0, e.y)));
                    n = length(n) > 1e-6 ? normalize(n) : vec2(1.0, 0.0);
                } else {
                    d = boxSdf(vLocal);
                    n = boxGradient(vLocal);
                }
                vec2 screen = vec2(dot(n, dFdx(vLocal)), dot(n, dFdy(vLocal)));
                float unit = max(length(screen), 1e-6);
                float px = d / unit;
                vec4 color = uFill * clamp(0.5 - px, 0.0, 1.0);
                if (uBevelWidth > 0.0 && px < 0.0 && px > -uBevelWidth) {
                    float light = dot(screen / unit, uLightDir) * (1.0 + px / uBevelWidth);
                    color.rgb = clamp(color.rgb + light * color.a, 0.0, color.a);
                }
                float start = 0.0;
                for (int i = 0; i < uBandCount; i++) {
                    float end = start + uBandWidth[i];
                    float cover = clamp(px - start + 0.5, 0.0, 1.0) - clamp(px - end + 0.5, 0.0, 1.0);
                    color += vec4(uBandColor[i].rgb, 1.0) * uBandColor[i].a * cover;
                    start = end;
                }
                if (uGlowRadius > 0.0) {
                    float glow = exp(-max(px - start, 0.0) / uGlowRadius) * clamp(px - start + 0.5, 0.0, 1.0);
                    color += vec4(uGlowColor.rgb, 1.0) * uGlowColor.a * glow;
                }
                fragColor = color;
            }
            """;

    private SdfStylePass() {
    }

    /**
     * CPU-Referenz der Band-Deckung.
     *
     * @param distancePx Bildschirmabstand zur Kontur (außen positiv)
     * @param startPx    Bandbeginn
     * @param widthPx    Bandbreite
     * @return Deckung in {@code [0, 1]}
     */
    public static double bandCoverage(double distancePx, double startPx, double widthPx) {
        return clamp(distancePx - startPx + 0.5) - clamp(distancePx - startPx - widthPx + 0.5);
    }

    private static double clamp(double v) {
        return Math.max(0.0, Math.min(1.0, v));
    }
}

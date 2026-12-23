package de.swfdtf.graphics;

/**
 * Prozedurale UI-Muster ohne Assets ({@code #1471}): Karo, Guilloche, Marmor und Pergament. Alle Funktionen sind in
 * der Kachel periodisch (ganzzahlige Frequenzen, Rauschgitter modulo Periode), Wiederholungen haben keine Naht.
 */
public final class ProceduralPatternFill {

    /** Mustertyp; {@code ordinal()} ist der Wert von {@code uPattern}. */
    public enum Pattern {
        /** Karo. */
        CHECK,
        /** Guilloche-Linien. */
        GUILLOCHE,
        /** Marmor. */
        MARBLE,
        /** Pergament. */
        PARCHMENT
    }

    /** Fragment-Shader; {@code uTile} ist die Kachelgröße in Pixeln, die Farben mischt das Muster. */
    public static final String FRAGMENT_GLSL = """
            #version 330 core
            uniform int uPattern;
            uniform float uTile;
            uniform vec4 uColorA;
            uniform vec4 uColorB;
            uniform uint uSeed;
            out vec4 fragColor;
            const float TAU = 6.28318530718;
            float lattice(ivec2 c, int period) {
                uvec2 w = uvec2(c % period);
                uint h = (w.x * 1597334673u) ^ (w.y * 3812015801u) ^ (uSeed * 2654435761u);
                h *= 1274126177u;
                return float((h ^ (h >> 16u)) & 0xFFFFu) / 65535.0;
            }
            float noise(vec2 uv, int period) {
                vec2 p = uv * float(period);
                ivec2 i = ivec2(floor(p));
                vec2 f = fract(p);
                f = f * f * (3.0 - 2.0 * f);
                return mix(mix(lattice(i, period), lattice(i + ivec2(1, 0), period), f.x),
                           mix(lattice(i + ivec2(0, 1), period), lattice(i + ivec2(1, 1), period), f.x), f.y);
            }
            float fbm(vec2 uv) {
                return 0.5 * noise(uv, 4) + 0.25 * noise(uv, 8) + 0.125 * noise(uv, 16) + 0.125 * noise(uv, 32);
            }
            void main() {
                vec2 uv = mod(gl_FragCoord.xy, uTile) / uTile;
                float k;
                if (uPattern == 0) {
                    ivec2 c = ivec2(floor(uv * 8.0));
                    k = float((c.x + c.y) % 2);
                } else if (uPattern == 1) {
                    float a = sin(TAU * (8.0 * uv.y + 0.5 * sin(TAU * 3.0 * uv.x)));
                    float b = sin(TAU * (8.0 * uv.x + 0.5 * sin(TAU * 3.0 * uv.y)));
                    k = 1.0 - smoothstep(0.0, 0.2, min(abs(a), abs(b)));
                } else if (uPattern == 2) {
                    k = pow(abs(sin(TAU * (2.0 * uv.x + uv.y) + 6.0 * fbm(uv))), 0.5);
                } else {
                    k = clamp(0.8 * fbm(uv) + 0.2 * noise(uv, 128), 0.0, 1.0);
                }
                fragColor = mix(uColorA, uColorB, k);
            }
            """;

    private ProceduralPatternFill() {
    }
}

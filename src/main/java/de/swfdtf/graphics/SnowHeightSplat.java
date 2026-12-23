package de.swfdtf.graphics;

/**
 * 4-Schicht-Terrain-Splatting mit Höhenmaske ({@code #1681}): Gras, Schnee, Fels und Matsch.
 *
 * <p>Die RGBA-Splatmap trägt die Gewichte {@code R} = Gras, {@code G} = Schnee, {@code B} = Fels,
 * {@code A} = Matsch. Gras, Fels und Matsch werden höhenbasiert gemischt (scharfe Steinkanten). Schnee füllt
 * danach von unten: Sein Gewicht ist ein Füllstand, der zuerst die Stellen mit kleinem Height-Channel (Fugen)
 * bedeckt und erst bei höherem Füllstand die Steinkuppen.</p>
 */
public final class SnowHeightSplat {

    /** Halbe Breite der Schneekante im Height-Channel. */
    public static final float SNOW_EDGE = 0.04f;

    /**
     * Fragment-Shader: {@code uAlbedoHeight} (Array mit 4 Ebenen in der Reihenfolge Gras, Schnee, Fels, Matsch;
     * Höhe in {@code a}), {@code uSplat}, {@code uDepth}. {@code uMode} 1 liefert die Schneedeckung statt Albedo.
     */
    public static final String FRAGMENT_GLSL = """
            #version 330 core
            uniform sampler2DArray uAlbedoHeight;
            uniform sampler2D uSplat;
            uniform vec2 uViewport;
            uniform float uDepth;
            uniform int uMode;
            out vec4 fragColor;
            void main() {
                vec2 uv = gl_FragCoord.xy / uViewport;
                vec4 s = texture(uSplat, uv);
                vec4 g = texture(uAlbedoHeight, vec3(uv, 0.0));
                vec4 r = texture(uAlbedoHeight, vec3(uv, 2.0));
                vec4 m = texture(uAlbedoHeight, vec3(uv, 3.0));
                vec3 w = vec3(s.r, s.b, s.a);
                w /= max(w.x + w.y + w.z, 1e-5);
                vec3 a = vec3(g.a, r.a, m.a) + w;
                float top = max(max(w.x > 0.0 ? a.x : -1.0, w.y > 0.0 ? a.y : -1.0), w.z > 0.0 ? a.z : -1.0);
                vec3 b = max(a - top + uDepth, 0.0) * step(vec3(1e-6), w);
                b /= max(b.x + b.y + b.z, 1e-5);
                vec3 base = g.rgb * b.x + r.rgb * b.y + m.rgb * b.z;
                float ground = g.a * b.x + r.a * b.y + m.a * b.z;
                const float E = 0.04;
                float level = s.g * (1.0 + 2.0 * E) - E;
                float snow = 1.0 - smoothstep(level - E, level + E, ground);
                vec3 snowAlbedo = texture(uAlbedoHeight, vec3(uv, 1.0)).rgb;
                fragColor = uMode == 1 ? vec4(snow, snow, snow, 1.0) : vec4(mix(base, snowAlbedo, snow), 1.0);
            }
            """;

    private SnowHeightSplat() {
    }

    /**
     * Schneedeckung an einer Stelle (CPU-Referenz zum Shader).
     *
     * @param snowWeight Schneegewicht der Splatmap in {@code [0, 1]}
     * @param ground Wert des Height-Channels in {@code [0, 1]}
     * @return Deckung in {@code [0, 1]}
     */
    public static float snowCoverage(float snowWeight, float ground) {
        float level = snowWeight * (1f + 2f * SNOW_EDGE) - SNOW_EDGE;
        float t = Math.clamp((ground - (level - SNOW_EDGE)) / (2f * SNOW_EDGE), 0f, 1f);
        return 1f - t * t * (3f - 2f * t);
    }
}

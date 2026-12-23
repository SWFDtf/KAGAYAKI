package de.swfdtf.graphics;

import de.swfdtf.math.Vec3;

import java.util.Objects;

/**
 * Lineare Überblendung benachbarter Shadow-Kaskaden und weiches Ausblenden am Maximalradius ({@code #1666}).
 * Im Band vor jeder Grenze wird die Sichtbarkeit beider Kaskaden gemischt, am Ende der letzten Kaskade gegen
 * „beleuchtet“. Die Kaskaden brauchen dafür {@link CascadedShadowMaps#blendOverlap} {@code >= blendFraction}.
 */
public final class CascadeFade {

    /** GLSL: Überblendgewicht und gefilterter Vergleich; {@code bias} ist auf die Tiefe normiert. */
    public static final String GLSL = """
            float cascadeBlend(float viewDepth, float splitFar, float blendFraction) {
                float start = splitFar * (1.0 - blendFraction);
                return smoothstep(start, splitFar, viewDepth);
            }
            float cascadeLit(sampler2DArray maps, mat4 light, int layer, vec3 p, float bias) {
                vec3 q = (light * vec4(p, 1.0)).xyz;
                vec2 size = vec2(textureSize(maps, 0).xy);
                vec2 t = q.xy * size - 0.5;
                ivec2 i = ivec2(floor(t));
                if (any(lessThan(i, ivec2(0))) || any(greaterThanEqual(i + 1, ivec2(size)))) {
                    return 1.0;
                }
                vec2 f = t - vec2(i);
                float r = q.z - bias;
                float a = r > texelFetch(maps, ivec3(i, layer), 0).r ? 0.0 : 1.0;
                float b = r > texelFetch(maps, ivec3(i + ivec2(1, 0), layer), 0).r ? 0.0 : 1.0;
                float c = r > texelFetch(maps, ivec3(i + ivec2(0, 1), layer), 0).r ? 0.0 : 1.0;
                float d = r > texelFetch(maps, ivec3(i + 1, layer), 0).r ? 0.0 : 1.0;
                return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
            }
            """;

    private final CascadedShadowMaps maps;
    private final double blendFraction;

    /**
     * Erzeugt die Überblendung.
     *
     * @param maps          Kaskaden
     * @param blendFraction Bandbreite als Anteil der Grenztiefe ({@code 0..<1})
     */
    public CascadeFade(CascadedShadowMaps maps, double blendFraction) {
        this.maps = Objects.requireNonNull(maps, "maps");
        if (!(blendFraction > 0.0 && blendFraction < 1.0)) {
            throw new IllegalArgumentException("Anteil in (0, 1) erwartet: " + blendFraction);
        }
        this.blendFraction = blendFraction;
    }

    /**
     * Gewicht wie im Shader.
     *
     * @param viewDepth View-Tiefe
     * @param splitFar  Grenze der Kaskade
     * @return {@code 0} vor dem Band, {@code 1} ab der Grenze
     */
    public double weight(double viewDepth, double splitFar) {
        double start = splitFar * (1.0 - blendFraction);
        double t = Math.clamp((viewDepth - start) / (splitFar - start), 0.0, 1.0);
        return t * t * (3.0 - 2.0 * t);
    }

    /**
     * Überblendete Sichtbarkeit.
     *
     * @param worldPos  Empfänger
     * @param viewDepth View-Tiefe
     * @param bias      Tiefen-Bias
     * @return {@code 0} verschattet bis {@code 1} beleuchtet
     */
    public double visibility(Vec3 worldPos, double viewDepth, double bias) {
        int i = maps.selectCascade(viewDepth);
        if (i < 0) {
            return 1.0;
        }
        double own = lit(maps.visibility(i, worldPos, bias));
        double w = weight(viewDepth, maps.cascade(i).splitFar());
        if (w <= 0.0) {
            return own;
        }
        double next = i + 1 < CascadedShadowMaps.CASCADE_COUNT ? lit(maps.visibility(i + 1, worldPos, bias)) : 1.0;
        return own + (next - own) * w;
    }

    private static double lit(double v) {
        return v < 0.0 ? 1.0 : v;
    }
}

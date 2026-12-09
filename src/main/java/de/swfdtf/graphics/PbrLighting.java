package de.swfdtf.graphics;

import java.util.List;

/**
 * Gemeinsame PBR-Beleuchtung ({@code #1631}): Cook-Torrance mit GGX-Verteilung, Smith-Schlick-Geometrie und
 * Schlick-Fresnel für Metallic/Roughness-Materialien und Punktlichter (Radiusabfall wie bei
 * {@link ClusteredForwardPlus}). Forward+ und Deferred-Hybrid benutzen <em>dieselbe</em> Funktion — in Java als
 * CPU-Referenz ({@link #shade}) und als GLSL-Baustein ({@link #GLSL}) —, deshalb unterscheiden sich beide Pfade nur
 * durch die Herkunft der Oberflächenwerte (Vertex-Attribute bzw. G-Buffer).
 *
 * <p>Alle Positionen und Richtungen liegen im View-Space, die Kamera sitzt im Ursprung.</p>
 */
public final class PbrLighting {

    /** Konstante Umgebungsbeleuchtung (Anteil von {@code albedo · ao}). */
    public static final float AMBIENT = 0.03f;
    /** Untere Roughness-Grenze (verhindert Singularitäten der GGX-Verteilung). */
    public static final float MIN_ROUGHNESS = 0.04f;

    /**
     * GLSL-Baustein (GLSL 4.10, ohne {@code #version}): deklariert die Cluster-Puffer ({@code uLights},
     * {@code uClusters}, {@code uIndices}), {@code uViewport}, {@code uNear}, {@code uLogFarOverNear} und liefert
     * {@code vec3 shadePbr(vec3 viewPos, vec3 n, vec3 albedo, float roughness, float metallic, float ao, vec3
     * emissive)}; die Lichter werden über die Clustergitter-Suche von {@link ClusteredForwardPlus} gefunden.
     */
    public static final String GLSL = """
            uniform samplerBuffer uLights;
            uniform usamplerBuffer uClusters;
            uniform usamplerBuffer uIndices;
            uniform vec2 uViewport;
            uniform float uNear;
            uniform float uLogFarOverNear;
            const float PBR_PI = 3.14159265358979;
            const uvec3 PBR_GRID = uvec3(16u, 9u, 24u);
            vec3 pbrLight(int li, vec3 p, vec3 v, vec3 n, vec3 albedo, float roughness, float metallic, vec3 f0) {
                vec4 positionRadius = texelFetch(uLights, li * 4);
                vec3 toLight = positionRadius.xyz - p;
                float dist = length(toLight);
                if (dist >= positionRadius.w || dist == 0.0) {
                    return vec3(0.0);
                }
                vec3 color = texelFetch(uLights, li * 4 + 1).rgb;
                vec3 l = toLight / dist;
                float x = dist / positionRadius.w;
                float att = (1.0 - x * x) * (1.0 - x * x);
                float nl = max(dot(n, l), 0.0);
                if (nl <= 0.0) {
                    return vec3(0.0);
                }
                vec3 h = normalize(v + l);
                float nv = max(dot(n, v), 1.0e-4);
                float nh = max(dot(n, h), 0.0);
                float vh = max(dot(v, h), 0.0);
                float a = roughness * roughness;
                float a2 = a * a;
                float dd = nh * nh * (a2 - 1.0) + 1.0;
                float distribution = a2 / (PBR_PI * dd * dd);
                float k = (roughness + 1.0) * (roughness + 1.0) / 8.0;
                float geometry = (nv / (nv * (1.0 - k) + k)) * (nl / (nl * (1.0 - k) + k));
                vec3 fresnel = f0 + (1.0 - f0) * pow(1.0 - vh, 5.0);
                vec3 specular = distribution * geometry * fresnel / (4.0 * nv * nl + 1.0e-4);
                vec3 kd = (1.0 - fresnel) * (1.0 - metallic);
                return (kd * albedo / PBR_PI + specular) * color * (att * nl);
            }
            vec3 shadePbr(vec3 p, vec3 n, vec3 albedo, float roughness, float metallic, float ao, vec3 emissive) {
                roughness = max(roughness, 0.04);
                vec3 v = normalize(-p);
                vec3 f0 = mix(vec3(0.04), albedo, metallic);
                float depth = -p.z;
                uint slice = uint(clamp(floor(log(depth / uNear) / uLogFarOverNear * float(PBR_GRID.z)),
                        0.0, float(PBR_GRID.z - 1u)));
                uvec2 tile = uvec2(clamp(gl_FragCoord.xy / uViewport * vec2(PBR_GRID.xy), vec2(0.0),
                        vec2(PBR_GRID.xy) - 1.0));
                int cluster = int(tile.x + PBR_GRID.x * (tile.y + PBR_GRID.y * slice));
                uvec2 oc = texelFetch(uClusters, cluster).xy;
                vec3 sum = vec3(0.0);
                for (uint i = 0u; i < oc.y; ++i) {
                    sum += pbrLight(int(texelFetch(uIndices, int(oc.x + i)).x), p, v, n, albedo, roughness,
                            metallic, f0);
                }
                return sum + albedo * (0.03 * ao) + emissive;
            }
            """;

    private PbrLighting() {
    }

    /**
     * Oberflächenwerte eines Punkts (Metallic/Roughness-Workflow).
     *
     * @param albedo    Basisfarbe {@code (r, g, b)} in {@code 0..1}
     * @param normal    Normale (View-Space, normalisiert)
     * @param roughness Rauheit {@code 0..1}
     * @param metallic  Metallizität {@code 0..1}
     * @param ao        Umgebungsverdeckung {@code 0..1}
     * @param emissive  Eigenleuchten {@code (r, g, b)} (HDR)
     */
    public record Surface(float[] albedo, float[] normal, float roughness, float metallic, float ao,
                          float[] emissive) {
    }

    /**
     * Punktlicht im View-Space.
     *
     * @param x      Position X
     * @param y      Position Y
     * @param z      Position Z
     * @param radius Reichweite (der Abfall endet bei {@code radius})
     * @param r      Farbe rot (inklusive Intensität)
     * @param g      Farbe grün
     * @param b      Farbe blau
     */
    public record Light(float x, float y, float z, float radius, float r, float g, float b) {
    }

    /**
     * Beleuchtet einen Punkt (CPU-Referenz, {@code float}-Arithmetik wie im Shader).
     *
     * @param surface Oberfläche
     * @param pos     View-Space-Position des Punkts
     * @param lights  Lichter
     * @return Radianz {@code (r, g, b)} (HDR, linear)
     */
    public static float[] shade(Surface surface, float[] pos, List<Light> lights) {
        float roughness = Math.max(surface.roughness(), MIN_ROUGHNESS);
        float len = (float) Math.sqrt(pos[0] * pos[0] + pos[1] * pos[1] + pos[2] * pos[2]);
        float[] v = {-pos[0] / len, -pos[1] / len, -pos[2] / len};
        float[] n = surface.normal();
        float[] albedo = surface.albedo();
        float[] f0 = new float[3];
        for (int c = 0; c < 3; c++) {
            f0[c] = 0.04f + (albedo[c] - 0.04f) * surface.metallic();
        }
        float[] sum = new float[3];
        for (Light light : lights) {
            float tx = light.x() - pos[0];
            float ty = light.y() - pos[1];
            float tz = light.z() - pos[2];
            float dist = (float) Math.sqrt(tx * tx + ty * ty + tz * tz);
            if (dist >= light.radius() || dist == 0.0f) {
                continue;
            }
            float[] l = {tx / dist, ty / dist, tz / dist};
            float x = dist / light.radius();
            float att = (1.0f - x * x) * (1.0f - x * x);
            float nl = Math.max(dot(n, l), 0.0f);
            if (nl <= 0.0f) {
                continue;
            }
            float[] h = {v[0] + l[0], v[1] + l[1], v[2] + l[2]};
            float hl = (float) Math.sqrt(dot(h, h));
            h[0] /= hl;
            h[1] /= hl;
            h[2] /= hl;
            float nv = Math.max(dot(n, v), 1.0e-4f);
            float nh = Math.max(dot(n, h), 0.0f);
            float vh = Math.max(dot(v, h), 0.0f);
            float a = roughness * roughness;
            float a2 = a * a;
            float dd = nh * nh * (a2 - 1.0f) + 1.0f;
            float distribution = a2 / ((float) Math.PI * dd * dd);
            float k = (roughness + 1.0f) * (roughness + 1.0f) / 8.0f;
            float geometry = (nv / (nv * (1.0f - k) + k)) * (nl / (nl * (1.0f - k) + k));
            float fw = (float) Math.pow(1.0f - vh, 5.0);
            float[] color = {light.r(), light.g(), light.b()};
            for (int c = 0; c < 3; c++) {
                float fresnel = f0[c] + (1.0f - f0[c]) * fw;
                float specular = distribution * geometry * fresnel / (4.0f * nv * nl + 1.0e-4f);
                float kd = (1.0f - fresnel) * (1.0f - surface.metallic());
                sum[c] += (kd * albedo[c] / (float) Math.PI + specular) * color[c] * (att * nl);
            }
        }
        float[] out = new float[3];
        for (int c = 0; c < 3; c++) {
            out[c] = sum[c] + albedo[c] * (AMBIENT * surface.ao()) + surface.emissive()[c];
        }
        return out;
    }

    private static float dot(float[] a, float[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }
}

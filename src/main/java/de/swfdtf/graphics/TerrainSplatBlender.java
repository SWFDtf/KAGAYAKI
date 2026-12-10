package de.swfdtf.graphics;

/**
 * 8-Layer-Splatmap-Height-Blending für Terrain-Materialien ({@code #3835}): CPU-Referenz und GLSL-Shader.
 *
 * <p>Jede Terrain-Fläche mischt bis zu {@link #LAYERS} Materialien (Albedo, Normale, Roughness/AO). Statt eines
 * weichen Alpha-Blendings entscheiden die Material-Höhen: Aus Splat-Gewicht {@code w} und Höhe {@code h} der
 * Material-Heightmap wird {@code a = h + w} gebildet, {@code m = max(a)} bestimmt die oberste Schicht, und jede
 * Schicht behält {@code b = max(a − m + depth, 0)} (nur Schichten mit {@code w > 0}). Eine Schicht, die um mehr als
 * {@code depth} unter der obersten liegt, verschwindet vollständig — Stein ragt scharf aus dem Gras, statt
 * matschig zu verlaufen. Die normierten {@code b} sind die Mischgewichte aller drei Material-Texturen.</p>
 *
 * <p><b>Texturlayout</b> ({@code GL_TEXTURE_2D_ARRAY}, eine Ebene je Schicht): {@code uAlbedoHeight} =
 * {@code RGBA8} mit Albedo in {@code rgb} und Höhe in {@code a}; {@code uNormalRA} = {@code RGBA8} mit
 * Tangent-Space-Normale {@code (x, y)} in {@code rg} (auf {@code [0, 1]} kodiert), Roughness in {@code b} und
 * Ambient-Occlusion in {@code a}. Die Splat-Gewichte liegen in zwei {@code RGBA8}-Texturen
 * ({@code uSplat0}: Schichten 0–3, {@code uSplat1}: Schichten 4–7). Der Shader wertet nur Schichten mit
 * {@code w > }{@link #MIN_WEIGHT} aus (Early-out), Normal/Roughness/AO nur für Schichten mit {@code b > 0}.</p>
 */
public final class TerrainSplatBlender {

    /** Anzahl der Material-Schichten. */
    public static final int LAYERS = 8;

    /** Gewichte bis zu diesem Wert gelten als 0 (halbe 8-Bit-Stufe). */
    public static final float MIN_WEIGHT = 0.5f / 255f;

    /** GLSL-330-Vertex-Shader: Attribut 0 = Weltposition, 1 = Normale. */
    public static final String VERTEX_SHADER_GLSL = """
            #version 330 core
            layout(location = 0) in vec3 aPos;
            layout(location = 1) in vec3 aNormal;
            uniform mat4 uViewProjection;
            out vec3 vWorld;
            out vec3 vNormal;
            void main() {
                vWorld = aPos;
                vNormal = aNormal;
                gl_Position = uViewProjection * vec4(aPos, 1.0);
            }
            """;

    /**
     * GLSL-330-Fragment-Shader. {@code uMode}: 0 = PBR-beleuchtet, 1 = nur Albedo, 2/3 = normierte Mischgewichte der
     * Schichten 0–3 / 4–7 (für Tests). Der Quelltext ist je Schicht abgerollt (skalare Variablen statt Arrays), und
     * alle Texturabtastungen stehen in gleichförmigem Kontrollfluss (kein {@code if} um {@code texture}): Gemessen auf
     * Apple M3 ist das mehr als doppelt so schnell wie verzweigte Abtastungen mit expliziter Mip-Stufe. Schichten mit
     * Gewicht 0 werden trotz Abtastung nie gemischt ({@code b = 0}).
     */
    public static final String FRAGMENT_SHADER_GLSL = buildFragmentShader();

    private static String buildFragmentShader() {
        StringBuilder splatMask = new StringBuilder();
        StringBuilder fetchHeights = new StringBuilder();
        StringBuilder weights = new StringBuilder();
        StringBuilder blend = new StringBuilder();
        for (int i = 0; i < LAYERS; i++) {
            splatMask.append("    w$ = w$ > MIN_W ? w$ : 0.0;\n    total += w$;\n".replace("$", Integer.toString(i)));
            fetchHeights.append("""
                        w$ *= inv;
                        vec4 ah$ = texture(uAlbedoHeight, vec3(baseUv * uLayerScale[$], $.0));
                        top = w$ > 0.0 ? max(top, ah$.a + w$) : top;
                    """.replace("$", Integer.toString(i)));
            weights.append("""
                        float b$ = w$ > 0.0 ? max(ah$.a + w$ - top + uBlendDepth, 0.0) : 0.0;
                        sum += b$;
                    """.replace("$", Integer.toString(i)));
            blend.append("""
                        float k$ = b$ * norm;
                        albedo += ah$.rgb * k$;
                        nra += texture(uNormalRA, vec3(baseUv * uLayerScale[$], $.0)) * k$;
                    """.replace("$", Integer.toString(i)));
        }
        return """
                #version 330 core
                in vec3 vWorld;
                in vec3 vNormal;
                uniform sampler2DArray uAlbedoHeight;
                uniform sampler2DArray uNormalRA;
                uniform sampler2D uSplat0;
                uniform sampler2D uSplat1;
                uniform float uLayerScale[8];
                uniform float uBlendDepth;
                uniform vec2 uTerrainSize;
                uniform vec3 uCamera;
                uniform vec3 uLightDir;
                uniform int uMode;
                out vec4 fragColor;

                const float MIN_W = 0.5 / 255.0;
                const float PI = 3.14159265;

                vec3 shade(vec3 albedo, vec3 n, float rough, float ao, vec3 v) {
                    vec3 l = normalize(uLightDir);
                    vec3 h = normalize(l + v);
                    float nl = max(dot(n, l), 0.0);
                    float nh = max(dot(n, h), 0.0);
                    float nv = max(dot(n, v), 1e-3);
                    float a = max(rough * rough, 0.002);
                    float a2 = a * a;
                    float d = nh * nh * (a2 - 1.0) + 1.0;
                    float ndf = a2 / (PI * d * d);
                    float k = (rough + 1.0) * (rough + 1.0) / 8.0;
                    float g = (nl / (nl * (1.0 - k) + k)) * (nv / (nv * (1.0 - k) + k));
                    float f = 0.04 + 0.96 * pow(1.0 - max(dot(h, v), 0.0), 5.0);
                    vec3 spec = vec3(ndf * g * f / max(4.0 * nl * nv, 1e-3));
                    return (albedo / PI * (1.0 - f) + spec) * nl * 3.0 + albedo * (0.25 * ao);
                }

                void main() {
                    vec2 baseUv = vWorld.xz;
                    vec2 splatUv = baseUv / uTerrainSize;
                    vec4 s0 = texture(uSplat0, splatUv);
                    vec4 s1 = texture(uSplat1, splatUv);
                    float w0 = s0.r;
                    float w1 = s0.g;
                    float w2 = s0.b;
                    float w3 = s0.a;
                    float w4 = s1.r;
                    float w5 = s1.g;
                    float w6 = s1.b;
                    float w7 = s1.a;
                    float total = 0.0;
                %s
                    float inv = total > 0.0 ? 1.0 / total : 0.0;
                    float top = -1.0;
                %s
                    float sum = 0.0;
                %s
                    float norm = sum > 0.0 ? 1.0 / sum : 0.0;
                    if (uMode >= 2) {
                        fragColor = uMode == 2 ? vec4(b0, b1, b2, b3) * norm : vec4(b4, b5, b6, b7) * norm;
                        return;
                    }
                    vec3 albedo = vec3(0.0);
                    vec4 nra = vec4(0.0);
                %s
                    if (uMode == 1) {
                        fragColor = vec4(albedo, 1.0);
                        return;
                    }
                    vec3 up = normalize(vNormal);
                    vec3 t = normalize(vec3(1.0, 0.0, 0.0) - up * up.x);
                    vec3 bt = cross(up, t);
                    vec2 nxy = nra.rg * 2.0 - 1.0;
                    vec3 n = normalize(t * nxy.x + bt * nxy.y + up * sqrt(max(1.0 - dot(nxy, nxy), 0.0)));
                    vec3 v = normalize(uCamera - vWorld);
                    fragColor = vec4(shade(albedo, n, nra.b, nra.a, v), 1.0);
                }
                """.formatted(splatMask, fetchHeights, weights, blend);
    }

    private TerrainSplatBlender() {
    }

    /**
     * CPU-Referenz der Höhen-Mischung (identisch zum Shader).
     *
     * @param splat  Splat-Gewichte der acht Schichten (beliebige nicht negative Werte; sie werden normiert)
     * @param height Material-Höhen der acht Schichten in {@code [0, 1]}
     * @param depth  Übergangstiefe ({@code >= 0}); kleiner = schärfere Kanten
     * @return normierte Mischgewichte (Summe 1) oder lauter Nullen, wenn alle Splat-Gewichte {@code 0} sind
     * @throws IllegalArgumentException bei falscher Feldgröße oder negativer {@code depth}
     */
    public static float[] blendWeights(float[] splat, float[] height, float depth) {
        if (splat.length != LAYERS || height.length != LAYERS || depth < 0f) {
            throw new IllegalArgumentException("acht Schichten und depth >= 0 erwartet");
        }
        float[] w = new float[LAYERS];
        float total = 0f;
        for (int i = 0; i < LAYERS; i++) {
            w[i] = splat[i] > MIN_WEIGHT ? splat[i] : 0f;
            total += w[i];
        }
        float[] out = new float[LAYERS];
        if (total <= 0f) {
            return out;
        }
        float top = -1f;
        for (int i = 0; i < LAYERS; i++) {
            w[i] /= total;
            if (w[i] > 0f) {
                top = Math.max(top, height[i] + w[i]);
            }
        }
        float sum = 0f;
        for (int i = 0; i < LAYERS; i++) {
            out[i] = w[i] > 0f ? Math.max(height[i] + w[i] - top + depth, 0f) : 0f;
            sum += out[i];
        }
        for (int i = 0; i < LAYERS; i++) {
            out[i] /= sum;
        }
        return out;
    }
}

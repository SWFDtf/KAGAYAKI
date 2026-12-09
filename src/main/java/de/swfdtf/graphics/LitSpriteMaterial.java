package de.swfdtf.graphics;

/**
 * 2D-PBR-Sprite-Material mit Normal-, Specular- und Emissionsanteil ({@code #1433}).
 *
 * <p>Das Specular-Modell ist Cook-Torrance mit GGX-Verteilung {@code D}, höhenkorrelierter Smith-Sichtbarkeit
 * {@code V} und Schlick-Fresnel {@code F}; der Diffusanteil ist Lambert mit
 * {@code (1−F(n·v))(1−metallic)}-Gewichtung (blickwinkelabhängig, damit Diffus und Specular zusammen nie mehr
 * Energie liefern als einfällt). Die Emission wird als HDR-Wert (auch {@code > 1}) unbeleuchtet addiert. Die
 * Rauheit wird auf {@code [}{@value #MIN_ROUGHNESS}{@code , 1]} geklemmt, damit {@code D} endlich bleibt.</p>
 *
 * <p>{@link #shade} ist die CPU-Referenz; {@link #LIT_FUNCTIONS_GLSL} enthält dieselbe Mathematik als GLSL, und
 * {@link #FRAGMENT_GLSL} wendet sie auf Albedo-, Normal-, Material- und Emissionstextur an.</p>
 */
public final class LitSpriteMaterial {

    /** Kleinste zulässige Rauheit. */
    public static final float MIN_ROUGHNESS = 0.045f;

    /** Basis-Reflexionsgrad dielektrischer Oberflächen. */
    public static final float DIELECTRIC_F0 = 0.04f;

    /** GLSL-Funktionen {@code shadeLit(...)} mit derselben Mathematik wie {@link #shade}. */
    public static final String LIT_FUNCTIONS_GLSL = """
            const float PI = 3.14159265358979;
            float ggxD(float nh, float sin2, float a2) {
                float d = sin2 + nh * nh * a2;
                return a2 / (PI * d * d);
            }
            float smithV(float nl, float nv, float a2) {
                float gv = nl * sqrt(nv * nv * (1.0 - a2) + a2);
                float gl = nv * sqrt(nl * nl * (1.0 - a2) + a2);
                return 0.5 / max(gv + gl, 1e-5);
            }
            vec3 shadeLit(vec3 n, vec3 l, vec3 v, vec3 albedo, float rough, float metal, vec3 emission,
                          vec3 irradiance) {
                float r = clamp(rough, 0.045, 1.0);
                float a2 = r * r * r * r;
                vec3 h = normalize(l + v);
                float nl = clamp(dot(n, l), 0.0, 1.0);
                float nv = max(dot(n, v), 1e-4);
                float nh = clamp(dot(n, h), 0.0, 1.0);
                float vh = clamp(dot(v, h), 0.0, 1.0);
                vec3 nxh = cross(n, h);
                float sin2 = dot(nxh, nxh);
                vec3 f0 = mix(vec3(0.04), albedo, metal);
                vec3 f = f0 + (1.0 - f0) * pow(1.0 - vh, 5.0);
                vec3 fv = f0 + (1.0 - f0) * pow(1.0 - clamp(nv, 0.0, 1.0), 5.0);
                vec3 spec = f * (ggxD(nh, sin2, a2) * smithV(nl, nv, a2));
                vec3 diff = (1.0 - fv) * (1.0 - metal) * albedo / PI;
                return (diff + spec) * irradiance * nl + emission;
            }
            """;

    /** Fragment-Shader (GLSL 3.30) für Albedo-/Normal-/Material-/Emissionstextur. */
    public static final String FRAGMENT_GLSL = "#version 330 core\n" + LIT_FUNCTIONS_GLSL + """
            uniform sampler2D uAlbedo;
            uniform sampler2D uNormal;
            uniform sampler2D uMaterial;
            uniform sampler2D uEmission;
            uniform vec3 uLightDir;
            uniform vec3 uIrradiance;
            uniform float uEmissionScale;
            in vec2 vUv;
            out vec4 fragColor;
            void main() {
                vec4 a = texture(uAlbedo, vUv);
                vec3 n = normalize(texture(uNormal, vUv).xyz * 2.0 - 1.0);
                vec2 m = texture(uMaterial, vUv).rg;
                vec3 e = texture(uEmission, vUv).rgb * uEmissionScale;
                vec3 c = shadeLit(n, normalize(uLightDir), vec3(0.0, 0.0, 1.0), a.rgb, m.r, m.g, e, uIrradiance);
                fragColor = vec4(c * a.a, a.a);
            }
            """;

    private final float albedoR;
    private final float albedoG;
    private final float albedoB;
    private final float roughness;
    private final float metallic;
    private final float emissionR;
    private final float emissionG;
    private final float emissionB;

    /**
     * Erzeugt ein Material.
     *
     * @param albedo    Basisfarbe {@code r,g,b} in {@code [0, 1]}
     * @param roughness Rauheit {@code [0, 1]} (wird auf {@link #MIN_ROUGHNESS} geklemmt)
     * @param metallic  Metallizität {@code [0, 1]}
     * @param emission  HDR-Emission {@code r,g,b} (darf {@code > 1} sein)
     */
    public LitSpriteMaterial(float[] albedo, float roughness, float metallic, float[] emission) {
        this.albedoR = albedo[0];
        this.albedoG = albedo[1];
        this.albedoB = albedo[2];
        this.roughness = Math.clamp(roughness, MIN_ROUGHNESS, 1.0f);
        this.metallic = Math.clamp(metallic, 0.0f, 1.0f);
        this.emissionR = emission[0];
        this.emissionG = emission[1];
        this.emissionB = emission[2];
    }

    /**
     * Liefert die wirksame Rauheit.
     *
     * @return Rauheit nach Klemmung
     */
    public float roughness() {
        return roughness;
    }

    /**
     * GGX-Normalenverteilung.
     *
     * @param nDotH     Kosinus zwischen Normale und Halbvektor
     * @param roughness Rauheit (α = Rauheit²)
     * @return {@code D}
     */
    public static double ggxDistribution(double nDotH, double roughness) {
        double a = Math.max(roughness, MIN_ROUGHNESS);
        double a2 = a * a * a * a;
        double nh = Math.clamp(nDotH, 0.0, 1.0);
        double d = nh * nh * (a2 - 1.0) + 1.0;
        return a2 / (Math.PI * d * d);
    }

    /**
     * Höhenkorrelierte Smith-GGX-Sichtbarkeit {@code V = G / (4 n·l n·v)}.
     *
     * @param nDotL     Kosinus zum Licht
     * @param nDotV     Kosinus zum Betrachter
     * @param roughness Rauheit
     * @return {@code V}
     */
    public static double smithVisibility(double nDotL, double nDotV, double roughness) {
        double a = Math.max(roughness, MIN_ROUGHNESS);
        double a2 = a * a * a * a;
        double gv = nDotL * Math.sqrt(nDotV * nDotV * (1.0 - a2) + a2);
        double gl = nDotV * Math.sqrt(nDotL * nDotL * (1.0 - a2) + a2);
        return 0.5 / Math.max(gv + gl, 1e-5);
    }

    /**
     * Schlick-Fresnel.
     *
     * @param vDotH Kosinus zwischen Betrachter und Halbvektor
     * @param f0    Reflexionsgrad bei senkrechtem Einfall
     * @return {@code F}
     */
    public static double fresnelSchlick(double vDotH, double f0) {
        return f0 + (1.0 - f0) * Math.pow(1.0 - Math.clamp(vDotH, 0.0, 1.0), 5.0);
    }

    /**
     * Skalarer Specular-Anteil {@code D·V·F} (ohne {@code n·l}) für den Kanal mit Basis-Reflexionsgrad {@code f0}.
     *
     * @param n         Normale (normiert)
     * @param l         Lichtrichtung (normiert)
     * @param v         Blickrichtung (normiert)
     * @param roughness Rauheit
     * @param f0        Basis-Reflexionsgrad
     * @return BRDF-Wert des Specular-Terms
     */
    public static double specularBrdf(double[] n, double[] l, double[] v, double roughness, double f0) {
        double hx = l[0] + v[0];
        double hy = l[1] + v[1];
        double hz = l[2] + v[2];
        double hl = Math.sqrt(hx * hx + hy * hy + hz * hz);
        if (hl < 1e-12) {
            return 0.0;
        }
        hx /= hl;
        hy /= hl;
        hz /= hl;
        double nl = Math.clamp(dot(n[0], n[1], n[2], l[0], l[1], l[2]), 0.0, 1.0);
        double nv = Math.max(dot(n[0], n[1], n[2], v[0], v[1], v[2]), 1e-4);
        double nh = Math.clamp(dot(n[0], n[1], n[2], hx, hy, hz), 0.0, 1.0);
        double vh = Math.clamp(dot(v[0], v[1], v[2], hx, hy, hz), 0.0, 1.0);
        return ggxDistribution(nh, roughness) * smithVisibility(nl, nv, roughness) * fresnelSchlick(vh, f0);
    }

    private static double dot(double ax, double ay, double az, double bx, double by, double bz) {
        return ax * bx + ay * by + az * bz;
    }

    /**
     * Berechnet die HDR-Farbe eines Sprite-Pixels (CPU-Referenz zu {@link #LIT_FUNCTIONS_GLSL}).
     *
     * @param n          Normale (normiert)
     * @param l          Richtung zum Licht (normiert)
     * @param v          Richtung zum Betrachter (normiert)
     * @param irradiance Lichtfarbe/Bestrahlungsstärke bei senkrechtem Einfall
     * @return linearer HDR-Wert {@code r,g,b}
     */
    public float[] shade(double[] n, double[] l, double[] v, float[] irradiance) {
        double nl = Math.clamp(dot(n[0], n[1], n[2], l[0], l[1], l[2]), 0.0, 1.0);
        double[] albedo = {albedoR, albedoG, albedoB};
        double[] emission = {emissionR, emissionG, emissionB};
        float[] out = new float[3];
        double hx = l[0] + v[0];
        double hy = l[1] + v[1];
        double hz = l[2] + v[2];
        double nv = Math.clamp(Math.max(dot(n[0], n[1], n[2], v[0], v[1], v[2]), 1e-4), 0.0, 1.0);
        for (int c = 0; c < 3; c++) {
            double f0 = DIELECTRIC_F0 * (1.0 - metallic) + albedo[c] * metallic;
            double spec = specularBrdf(n, l, v, roughness, f0);
            double diff = (1.0 - fresnelSchlick(nv, f0)) * (1.0 - metallic) * albedo[c] / Math.PI;
            out[c] = (float) ((diff + spec) * irradiance[c] * nl + emission[c]);
        }
        return out;
    }
}

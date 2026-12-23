package de.swfdtf.graphics;

/**
 * Geschichtetes Material ({@code #1654}): GGX-Basiskeule, darüber Charlie-Sheen und Lack-Keule (Clearcoat); die
 * Fresnel-Farbe der Basis kann durch Dünnschicht-Interferenz (Airy, drei Wellenlängen) ersetzt werden. CPU-Referenz
 * und GLSL-Baustein rechnen identisch. Ergebnis ist BRDF mal {@code NoL} für Licht der Stärke 1.
 */
public final class LayeredPbr {

    /**
     * GLSL-Funktion {@code vec3 layeredBrdf(vec3 n, vec3 v, vec3 l, vec3 albedo, float rough, float metal,
     * float coat, float coatRough, vec3 sheenColor, float sheenRough, float irid, float iridIor,
     * float thickness)}.
     */
    public static final String GLSL = """
            const float LP_PI = 3.14159265358979;
            // sin2 = |n x h|^2 statt 1 - nh^2: vermeidet Auslöschung bei sehr glattem Lack
            float lpGgx(float nh, float sin2, float r) {
                float a2 = r * r * r * r;
                float d = sin2 + nh * nh * a2;
                return a2 / (LP_PI * d * d);
            }
            float lpVis(float nv, float nl, float r) {
                float a2 = r * r * r * r;
                float gv = nl * sqrt(nv * nv * (1.0 - a2) + a2);
                float gl = nv * sqrt(nl * nl * (1.0 - a2) + a2);
                return 0.5 / max(gv + gl, 1.0e-6);
            }
            vec3 lpFilm(float cosT, vec3 f0, float ior, float thickness) {
                float cos2 = sqrt(max(0.0, 1.0 - (1.0 - cosT * cosT) / (ior * ior)));
                float r12 = (1.0 - ior) / (1.0 + ior);
                vec3 sq = sqrt(clamp(f0, 0.0, 0.999));
                vec3 base = (1.0 + sq) / (1.0 - sq);
                vec3 r23 = (ior - base) / (ior + base);
                vec3 phase = 4.0 * LP_PI * ior * thickness * cos2 / vec3(650.0, 532.0, 450.0);
                vec3 cross = 2.0 * r12 * r23 * cos(phase);
                vec3 film = (r12 * r12 + r23 * r23 + cross) / (1.0 + r12 * r12 * r23 * r23 + cross);
                return film + (1.0 - film) * pow(1.0 - cosT, 5.0);
            }
            vec3 layeredBrdf(vec3 n, vec3 v, vec3 l, vec3 albedo, float rough, float metal, float coat,
                    float coatRough, vec3 sheenColor, float sheenRough, float irid, float iridIor, float thickness) {
                float nl = dot(n, l);
                float nv = max(dot(n, v), 1.0e-4);
                if (nl <= 0.0) {
                    return vec3(0.0);
                }
                vec3 h = normalize(v + l);
                float nh = max(dot(n, h), 0.0);
                float vh = max(dot(v, h), 0.0);
                vec3 nxh = cross(n, h);
                float sin2 = dot(nxh, nxh);
                rough = max(rough, 0.04);
                vec3 f0 = mix(vec3(0.04), albedo, metal);
                vec3 f = f0 + (1.0 - f0) * pow(1.0 - vh, 5.0);
                if (irid > 0.0 && thickness > 0.0) {
                    f = mix(f, lpFilm(vh, f0, iridIor, thickness), irid);
                }
                vec3 base = (1.0 - max(f.r, max(f.g, f.b))) * (1.0 - metal) * albedo / LP_PI
                        + f * lpGgx(nh, sin2, rough) * lpVis(nv, nl, rough);
                float sheenMax = max(sheenColor.r, max(sheenColor.g, sheenColor.b));
                if (sheenMax > 0.0) {
                    float inv = 1.0 / max(sheenRough * sheenRough, 1.0e-3);
                    float d = (2.0 + inv) * pow(max(1.0 - nh * nh, 0.0), inv * 0.5) / (2.0 * LP_PI);
                    float vis = 1.0 / max(4.0 * (nl + nv - nl * nv), 1.0e-4);
                    base = base * (1.0 - 0.157 * sheenMax) + sheenColor * d * vis;
                }
                float cr = max(coatRough, 0.04);
                float fc = (0.04 + 0.96 * pow(1.0 - nv, 5.0)) * coat;
                float lobe = lpGgx(nh, sin2, cr) * lpVis(nv, nl, cr);
                return (base * (1.0 - fc) + vec3(fc * lobe)) * nl;
            }
            """;

    private LayeredPbr() {
    }

    /**
     * Schichtparameter.
     *
     * @param coat            Clearcoat-Faktor
     * @param coatRoughness   Lackrauheit
     * @param sheenR          Sheen rot
     * @param sheenG          Sheen grün
     * @param sheenB          Sheen blau
     * @param sheenRoughness  Sheen-Rauheit
     * @param iridescence     Iridescence-Faktor
     * @param iridescenceIor  Film-Brechungsindex
     * @param thickness       Filmdicke in Nanometern
     */
    public record Layers(float coat, float coatRoughness, float sheenR, float sheenG, float sheenB,
                         float sheenRoughness, float iridescence, float iridescenceIor, float thickness) {

        /**
         * Schichten aus den glTF-Faktoren (Filmdicke = Maximum, wie ohne Dickentextur).
         *
         * @param e Erweiterungsdaten
         * @return Schichtparameter
         */
        public static Layers of(GltfMaterialExtensions e) {
            var c = e.clearcoat();
            var s = e.sheen();
            var i = e.iridescence();
            return new Layers(c == null ? 0f : c.factor(), c == null ? 0f : c.roughness(),
                    s == null ? 0f : s.colorR(), s == null ? 0f : s.colorG(), s == null ? 0f : s.colorB(),
                    s == null ? 0f : s.roughness(), i == null ? 0f : i.factor(), i == null ? 1.3f : i.ior(),
                    i == null ? 0f : i.thicknessMaximum());
        }
    }

    /**
     * CPU-Referenz.
     *
     * @param n         Normale (normalisiert)
     * @param v         Richtung zur Kamera
     * @param l         Richtung zum Licht
     * @param albedo    Basisfarbe
     * @param roughness Rauheit
     * @param metallic  Metallizität
     * @param layers    Schichten
     * @return Radianz {@code (r, g, b)}
     */
    public static double[] shade(double[] n, double[] v, double[] l, double[] albedo, double roughness,
                                 double metallic, Layers layers) {
        double nl = dot(n, l);
        double nv = Math.max(dot(n, v), 1e-4);
        double[] out = new double[3];
        if (nl <= 0.0) {
            return out;
        }
        double[] h = {v[0] + l[0], v[1] + l[1], v[2] + l[2]};
        double len = Math.sqrt(dot(h, h));
        for (int c = 0; c < 3; c++) {
            h[c] /= len;
        }
        double nh = Math.max(dot(n, h), 0.0);
        double vh = Math.max(dot(v, h), 0.0);
        double rough = Math.max(roughness, 0.04);
        double[] f = new double[3];
        for (int c = 0; c < 3; c++) {
            double f0 = 0.04 + (albedo[c] - 0.04) * metallic;
            f[c] = f0 + (1.0 - f0) * Math.pow(1.0 - vh, 5.0);
            if (layers.iridescence() > 0f && layers.thickness() > 0f) {
                double film = film(vh, f0, layers.iridescenceIor(), layers.thickness(), c);
                f[c] += (film - f[c]) * layers.iridescence();
            }
        }
        double fMax = Math.max(f[0], Math.max(f[1], f[2]));
        double[] sheen = {layers.sheenR(), layers.sheenG(), layers.sheenB()};
        double sheenMax = Math.max(sheen[0], Math.max(sheen[1], sheen[2]));
        double cr = Math.max(layers.coatRoughness(), 0.04);
        double fc = (0.04 + 0.96 * Math.pow(1.0 - nv, 5.0)) * layers.coat();
        double lobe = ggx(nh, cr) * visibility(nv, nl, cr);
        for (int c = 0; c < 3; c++) {
            double base = (1.0 - fMax) * (1.0 - metallic) * albedo[c] / Math.PI
                    + f[c] * ggx(nh, rough) * visibility(nv, nl, rough);
            if (sheenMax > 0.0) {
                double inv = 1.0 / Math.max(layers.sheenRoughness() * layers.sheenRoughness(), 1e-3);
                double d = (2.0 + inv) * Math.pow(Math.max(1.0 - nh * nh, 0.0), inv * 0.5) / (2.0 * Math.PI);
                double vis = 1.0 / Math.max(4.0 * (nl + nv - nl * nv), 1e-4);
                base = base * (1.0 - 0.157 * sheenMax) + sheen[c] * d * vis;
            }
            out[c] = (base * (1.0 - fc) + fc * lobe) * nl;
        }
        return out;
    }

    private static double ggx(double nh, double r) {
        double a2 = r * r * r * r;
        double d = nh * nh * (a2 - 1.0) + 1.0;
        return a2 / (Math.PI * d * d);
    }

    private static double visibility(double nv, double nl, double r) {
        double a2 = r * r * r * r;
        double gv = nl * Math.sqrt(nv * nv * (1.0 - a2) + a2);
        double gl = nv * Math.sqrt(nl * nl * (1.0 - a2) + a2);
        return 0.5 / Math.max(gv + gl, 1e-6);
    }

    private static double film(double cos, double f0, double ior, double thickness, int channel) {
        double[] wavelength = {650.0, 532.0, 450.0};
        double cos2 = Math.sqrt(Math.max(0.0, 1.0 - (1.0 - cos * cos) / (ior * ior)));
        double r12 = (1.0 - ior) / (1.0 + ior);
        double sq = Math.sqrt(Math.max(0.0, Math.min(0.999, f0)));
        double base = (1.0 + sq) / (1.0 - sq);
        double r23 = (ior - base) / (ior + base);
        double cross = 2.0 * r12 * r23 * Math.cos(4.0 * Math.PI * ior * thickness * cos2 / wavelength[channel]);
        double film = (r12 * r12 + r23 * r23 + cross) / (1.0 + r12 * r12 * r23 * r23 + cross);
        return film + (1.0 - film) * Math.pow(1.0 - cos, 5.0);
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }
}

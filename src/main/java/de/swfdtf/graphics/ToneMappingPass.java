package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Tone-Mapping für lineare HDR-Framebuffers ({@code GL_RGBA16F}) mit Farbtonerhalt ({@code #1435}).
 *
 * <p>Zwei Operatoren stehen zur Wahl:</p>
 * <ul>
 *   <li>{@link Operator#AGX}: AgX nach Sobotka/Blender/Filament (Rec.-2020-Inset, Log2-Kodierung über
 *       {@code [−12,47393; 4,026069]} EV, Sigmoid-Kontrastpolynom, Outset, Gamma 2,2).</li>
 *   <li>{@link Operator#ACES2_APPROX}: <b>Näherung</b> an ACES 2.0 — dessen Tonescale-Form
 *       {@code (x/(x+s))^g} auf der Maximumsnorm (Verhältnisse bleiben erhalten) mit Pfad zu Weiß ab
 *       Intensität {@code > 1}. Die Hellwig-JMh-Farberscheinung, Chroma-Kompression und Gamut-Cusp-Tabellen des
 *       echten ACES-2.0-Output-Transforms sind <i>nicht</i> enthalten.</li>
 * </ul>
 * <p>Beide laufen über denselben Farbtonerhalt: Nach der Kurve wird der OKLab-Farbtonwinkel des (belichteten)
 * Eingangs auf das Ergebnis übertragen (Helligkeit und Chroma des Ergebnisses bleiben, bei Überschreiten des
 * sRGB-Gamuts wird die Chroma bei konstantem Farbton und konstanter Helligkeit reduziert). Eingang und Ausgang
 * sind lineares sRGB/Rec.&nbsp;709; die Ausgabe liegt in {@code [0, 1]}.</p>
 */
public final class ToneMappingPass {

    /** Tone-Mapping-Operator. */
    public enum Operator {
        /** AgX. */
        AGX,
        /** Näherung an ACES 2.0 (siehe Klassenbeschreibung). */
        ACES2_APPROX
    }

    private static final double[][] SRGB_TO_REC2020 = {
        {0.6274038959, 0.3292830384, 0.0433130657},
        {0.0690972894, 0.9195403951, 0.0113623156},
        {0.0163914389, 0.0880133079, 0.8955952532}};
    private static final double[][] REC2020_TO_SRGB = {
        {1.6604910021, -0.5876411388, -0.0728498633},
        {-0.1245504745, 1.1328998971, -0.0083494226},
        {-0.0181507634, -0.1005788979, 1.1187296613}};
    private static final double[][] AGX_INSET = {
        {0.856627153315983, 0.0951212405381588, 0.0482516061458583},
        {0.137318972929847, 0.761241990602591, 0.101439036467562},
        {0.11189821299995, 0.0767994186031903, 0.811302368396859}};
    private static final double[][] AGX_OUTSET = {
        {1.1271005818144368, -0.11060664309660323, -0.016493938717834573},
        {-0.1413297634984383, 1.157823702216272, -0.016493938717834257},
        {-0.14132976349843826, -0.11060664309660294, 1.2519364065950405}};
    private static final double AGX_MIN_EV = -12.47393;
    private static final double AGX_MAX_EV = 4.026069;
    private static final double[][] OKLAB_M1 = {
        {0.4122214708, 0.5363325363, 0.0514459929},
        {0.2119034982, 0.6806995451, 0.1073969566},
        {0.0883024619, 0.2817188376, 0.6299787005}};
    private static final double[][] OKLAB_M2 = {
        {0.2104542553, 0.7936177850, -0.0040720468},
        {1.9779984951, -2.4285922050, 0.4505937099},
        {0.0259040371, 0.7827717662, -0.8086757660}};
    private static final double[][] OKLAB_M2_INV = {
        {1.0, 0.3963377774, 0.2158037573},
        {1.0, -0.1055613458, -0.0638541728},
        {1.0, -0.0894841775, -1.2914855480}};
    private static final double[][] OKLAB_M1_INV = {
        {4.0767416621, -3.3077115913, 0.2309699292},
        {-1.2684380046, 2.6097574011, -0.3413193965},
        {-0.0041960863, -0.7034186147, 1.7076147010}};
    private static final double ACES_GAMMA = 1.15;
    private static final double ACES_SHOULDER = 0.18 / Math.pow(0.10, 1.0 / ACES_GAMMA) - 0.18;
    private static final double GAMUT_EPS = 1e-9;

    /** Fragment-Shader (GLSL 3.30): liest {@code uHdr}, wendet Belichtung, Operator und Farbtonerhalt an. */
    public static final String FRAGMENT_GLSL = """
            #version 330 core
            uniform sampler2D uHdr;
            uniform float uExposure;
            uniform int uOperator;
            uniform int uHueRestore;
            uniform int uEncodeSrgb;
            in vec2 vUv;
            out vec4 fragColor;
            const mat3 SRGB_TO_2020 = transpose(mat3(
                vec3(0.6274038959, 0.3292830384, 0.0433130657),
                vec3(0.0690972894, 0.9195403951, 0.0113623156),
                vec3(0.0163914389, 0.0880133079, 0.8955952532)));
            const mat3 R2020_TO_SRGB = transpose(mat3(
                vec3(1.6604910021, -0.5876411388, -0.0728498633),
                vec3(-0.1245504745, 1.1328998971, -0.0083494226),
                vec3(-0.0181507634, -0.1005788979, 1.1187296613)));
            const mat3 AGX_INSET = transpose(mat3(
                vec3(0.856627153315983, 0.0951212405381588, 0.0482516061458583),
                vec3(0.137318972929847, 0.761241990602591, 0.101439036467562),
                vec3(0.11189821299995, 0.0767994186031903, 0.811302368396859)));
            const mat3 AGX_OUTSET = transpose(mat3(
                vec3(1.1271005818144368, -0.11060664309660323, -0.016493938717834573),
                vec3(-0.1413297634984383, 1.157823702216272, -0.016493938717834257),
                vec3(-0.14132976349843826, -0.11060664309660294, 1.2519364065950405)));
            const mat3 OK_M1 = transpose(mat3(
                vec3(0.4122214708, 0.5363325363, 0.0514459929),
                vec3(0.2119034982, 0.6806995451, 0.1073969566),
                vec3(0.0883024619, 0.2817188376, 0.6299787005)));
            const mat3 OK_M2 = transpose(mat3(
                vec3(0.2104542553, 0.7936177850, -0.0040720468),
                vec3(1.9779984951, -2.4285922050, 0.4505937099),
                vec3(0.0259040371, 0.7827717662, -0.8086757660)));
            const mat3 OK_M2_INV = transpose(mat3(
                vec3(1.0, 0.3963377774, 0.2158037573),
                vec3(1.0, -0.1055613458, -0.0638541728),
                vec3(1.0, -0.0894841775, -1.2914855480)));
            const mat3 OK_M1_INV = transpose(mat3(
                vec3(4.0767416621, -3.3077115913, 0.2309699292),
                vec3(-1.2684380046, 2.6097574011, -0.3413193965),
                vec3(-0.0041960863, -0.7034186147, 1.7076147010)));
            vec3 agxContrast(vec3 x) {
                vec3 x2 = x * x;
                vec3 x4 = x2 * x2;
                return 15.5 * x4 * x2 - 40.14 * x4 * x + 31.96 * x4 - 6.868 * x2 * x + 0.4298 * x2
                    + 0.1191 * x - 0.00232;
            }
            vec3 agx(vec3 c) {
                c = AGX_INSET * (SRGB_TO_2020 * c);
                c = log2(max(c, 1e-10));
                c = clamp((c + 12.47393) / (4.026069 + 12.47393), 0.0, 1.0);
                c = AGX_OUTSET * agxContrast(c);
                c = pow(max(c, 0.0), vec3(2.2));
                return clamp(R2020_TO_SRGB * c, 0.0, 1.0);
            }
            vec3 acesApprox(vec3 c) {
                float n = max(c.r, max(c.g, c.b));
                if (n <= 0.0) {
                    return vec3(0.0);
                }
                float tone = pow(n / (n + ACES_SHOULDER), 1.15);
                float d = 1.0 - 1.0 / (1.0 + 0.06 * max(n - 1.0, 0.0));
                return clamp(mix(c * (tone / n), vec3(tone), d), 0.0, 1.0);
            }
            vec3 toOklab(vec3 c) {
                return OK_M2 * pow(max(OK_M1 * c, 0.0), vec3(1.0 / 3.0));
            }
            vec3 fromOklab(vec3 l) {
                vec3 q = OK_M2_INV * l;
                return OK_M1_INV * (q * q * q);
            }
            bool inGamut(vec3 c) {
                return all(greaterThanEqual(c, vec3(-1e-9))) && all(lessThanEqual(c, vec3(1.0 + 1e-9)));
            }
            vec3 restoreHue(vec3 inRgb, vec3 outRgb) {
                vec3 li = toOklab(inRgb);
                float ci = length(li.yz);
                if (ci < 1e-6) {
                    return outRgb;
                }
                vec3 lo = toOklab(outRgb);
                float co = length(lo.yz);
                vec2 dir = li.yz / ci;
                vec3 full = fromOklab(vec3(lo.x, dir * co));
                if (inGamut(full)) {
                    return clamp(full, 0.0, 1.0);
                }
                float a = 0.0;
                float b = 1.0;
                for (int i = 0; i < 30; i++) {
                    float m = 0.5 * (a + b);
                    if (inGamut(fromOklab(vec3(lo.x, dir * co * m)))) {
                        a = m;
                    } else {
                        b = m;
                    }
                }
                return clamp(fromOklab(vec3(lo.x, dir * co * a)), 0.0, 1.0);
            }
            vec3 srgbEncode(vec3 c) {
                return mix(c * 12.92, 1.055 * pow(c, vec3(1.0 / 2.4)) - 0.055, step(0.0031308, c));
            }
            void main() {
                vec4 src = texture(uHdr, vUv);
                vec3 c = max(src.rgb * uExposure, 0.0);
                vec3 o = uOperator == 0 ? agx(c) : acesApprox(c);
                if (uHueRestore != 0) {
                    o = restoreHue(c, o);
                }
                fragColor = vec4(uEncodeSrgb != 0 ? srgbEncode(o) : o, src.a);
            }
            """.replace("ACES_SHOULDER", Double.toString(ACES_SHOULDER));

    private final Operator operator;
    private final boolean hueRestore;

    /**
     * Erzeugt den Pass.
     *
     * @param operator   Operator
     * @param hueRestore {@code true} überträgt den OKLab-Farbtonwinkel des Eingangs auf das Ergebnis
     */
    public ToneMappingPass(Operator operator, boolean hueRestore) {
        this.operator = Objects.requireNonNull(operator, "operator");
        this.hueRestore = hueRestore;
    }

    /**
     * Liefert den Operator.
     *
     * @return Operator
     */
    public Operator operator() {
        return operator;
    }

    /**
     * Bildet einen linearen HDR-Wert ab.
     *
     * @param r Rot (linear, {@code ≥ 0}, bereits belichtet)
     * @param g Grün
     * @param b Blau
     * @return lineares sRGB in {@code [0, 1]}
     */
    public double[] map(double r, double g, double b) {
        double[] in = {Math.max(r, 0.0), Math.max(g, 0.0), Math.max(b, 0.0)};
        double[] out = operator == Operator.AGX ? agx(in) : acesApprox(in);
        return hueRestore ? restoreHue(in, out) : out;
    }

    private static double[] mul(double[][] m, double[] v) {
        return new double[]{
            m[0][0] * v[0] + m[0][1] * v[1] + m[0][2] * v[2],
            m[1][0] * v[0] + m[1][1] * v[1] + m[1][2] * v[2],
            m[2][0] * v[0] + m[2][1] * v[1] + m[2][2] * v[2]};
    }

    private static double[] agx(double[] in) {
        double[] c = mul(AGX_INSET, mul(SRGB_TO_REC2020, in));
        for (int i = 0; i < 3; i++) {
            double t = (Math.log(Math.max(c[i], 1e-10)) / Math.log(2.0) - AGX_MIN_EV) / (AGX_MAX_EV - AGX_MIN_EV);
            double x = Math.clamp(t, 0.0, 1.0);
            double x2 = x * x;
            double x4 = x2 * x2;
            c[i] = 15.5 * x4 * x2 - 40.14 * x4 * x + 31.96 * x4 - 6.868 * x2 * x + 0.4298 * x2 + 0.1191 * x
                    - 0.00232;
        }
        c = mul(AGX_OUTSET, c);
        for (int i = 0; i < 3; i++) {
            c[i] = Math.pow(Math.max(c[i], 0.0), 2.2);
        }
        c = mul(REC2020_TO_SRGB, c);
        for (int i = 0; i < 3; i++) {
            c[i] = Math.clamp(c[i], 0.0, 1.0);
        }
        return c;
    }

    private static double[] acesApprox(double[] in) {
        double n = Math.max(in[0], Math.max(in[1], in[2]));
        if (n <= 0.0) {
            return new double[3];
        }
        double tone = Math.pow(n / (n + ACES_SHOULDER), ACES_GAMMA);
        double d = 1.0 - 1.0 / (1.0 + 0.06 * Math.max(n - 1.0, 0.0));
        double[] out = new double[3];
        for (int i = 0; i < 3; i++) {
            out[i] = Math.clamp(in[i] * (tone / n) * (1.0 - d) + tone * d, 0.0, 1.0);
        }
        return out;
    }

    /**
     * Wandelt lineares sRGB in OKLab.
     *
     * @param rgb lineares sRGB
     * @return {@code {L, a, b}}
     */
    public static double[] toOklab(double[] rgb) {
        double[] lms = mul(OKLAB_M1, new double[]{Math.max(rgb[0], 0.0), Math.max(rgb[1], 0.0),
            Math.max(rgb[2], 0.0)});
        for (int i = 0; i < 3; i++) {
            lms[i] = Math.cbrt(lms[i]);
        }
        return mul(OKLAB_M2, lms);
    }

    private static double[] fromOklab(double l, double a, double b) {
        double[] q = mul(OKLAB_M2_INV, new double[]{l, a, b});
        return mul(OKLAB_M1_INV, new double[]{q[0] * q[0] * q[0], q[1] * q[1] * q[1], q[2] * q[2] * q[2]});
    }

    private static boolean inGamut(double[] c) {
        for (double v : c) {
            if (v < -GAMUT_EPS || v > 1.0 + GAMUT_EPS) {
                return false;
            }
        }
        return true;
    }

    private static double[] restoreHue(double[] in, double[] out) {
        double[] li = toOklab(in);
        double ci = Math.hypot(li[1], li[2]);
        if (ci < 1e-6) {
            return out;
        }
        double[] lo = toOklab(out);
        double co = Math.hypot(lo[1], lo[2]);
        double ca = li[1] / ci;
        double sa = li[2] / ci;
        double[] full = fromOklab(lo[0], co * ca, co * sa);
        if (inGamut(full)) {
            return clamp01(full);
        }
        double lo01 = 0.0;
        double hi01 = 1.0;
        for (int i = 0; i < 30; i++) {
            double m = 0.5 * (lo01 + hi01);
            if (inGamut(fromOklab(lo[0], co * m * ca, co * m * sa))) {
                lo01 = m;
            } else {
                hi01 = m;
            }
        }
        return clamp01(fromOklab(lo[0], co * lo01 * ca, co * lo01 * sa));
    }

    private static double[] clamp01(double[] c) {
        return new double[]{Math.clamp(c[0], 0.0, 1.0), Math.clamp(c[1], 0.0, 1.0), Math.clamp(c[2], 0.0, 1.0)};
    }

    /**
     * Liefert den OKLab-Farbtonwinkel einer linearen sRGB-Farbe.
     *
     * @param r Rot (linear)
     * @param g Grün
     * @param b Blau
     * @return Winkel in Grad {@code [0, 360)}
     */
    public static double oklabHueDegrees(double r, double g, double b) {
        double[] lab = toOklab(new double[]{r, g, b});
        double h = Math.toDegrees(Math.atan2(lab[2], lab[1]));
        return h < 0 ? h + 360.0 : h;
    }

    /**
     * Liefert die OKLab-Chroma einer linearen sRGB-Farbe.
     *
     * @param r Rot (linear)
     * @param g Grün
     * @param b Blau
     * @return Chroma
     */
    public static double oklabChroma(double r, double g, double b) {
        double[] lab = toOklab(new double[]{r, g, b});
        return Math.hypot(lab[1], lab[2]);
    }

    /**
     * Liefert den kleinsten Winkelabstand zweier Farbtonwinkel.
     *
     * @param a Winkel in Grad
     * @param b Winkel in Grad
     * @return Abstand {@code [0, 180]}
     */
    public static double hueDistanceDegrees(double a, double b) {
        double d = Math.abs(a - b) % 360.0;
        return d > 180.0 ? 360.0 - d : d;
    }
}

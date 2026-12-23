package de.swfdtf.graphics;

/**
 * Analytische 2D-Flächenlichter ({@code #1452}): Segment (Leuchtstoffröhre), Kapsel und Rechteck (Fenster, Portal).
 *
 * <p>Die beleuchtete Ebene liegt in {@code z = 0}, der Betrachter blickt senkrecht darauf, das Licht schwebt in der
 * Höhe {@code height}. Der Diffusanteil ist das geschlossene Integral über die Lichtform (keine Punktlichtkette),
 * der Specular-Anteil nutzt den repräsentativen Punkt (nächster Punkt der Form zum Reflexionsstrahl). Ein
 * Linienlicht erzeugt dadurch einen durchgehenden Streifen ohne Perlen.</p>
 */
public final class AreaLight2D {

    /**
     * Linien- oder Kapsellicht.
     *
     * @param x1     Anfang x
     * @param y1     Anfang y
     * @param x2     Ende x
     * @param y2     Ende y
     * @param height Höhe über der Ebene ({@code > 0})
     * @param radius Kapselradius ({@code 0} = reines Segment)
     */
    public record Segment(double x1, double y1, double x2, double y2, double height, double radius) {
    }

    /**
     * Achsenparalleles Rechtecklicht parallel zur Ebene.
     *
     * @param minX   linke Kante
     * @param minY   untere Kante
     * @param maxX   rechte Kante
     * @param maxY   obere Kante
     * @param height Höhe über der Ebene ({@code > 0})
     */
    public record Rect(double minX, double minY, double maxX, double maxY, double height) {
    }

    /**
     * GLSL-Pendant zu {@link #diffuse(Segment, double, double, double[])}, {@link #diffuse(Rect, double, double,
     * double[])} und den Specular-Funktionen: Ausgabe R = Diffus, G = Specular (Normale {@code +z}).
     */
    public static final String FRAGMENT_GLSL = """
            #version 330 core
            uniform int uType;
            uniform vec4 uShape;
            uniform float uHeight;
            uniform float uRadius;
            uniform float uShininess;
            out vec4 fragColor;
            float segmentDiffuse(vec2 p) {
                vec2 ab = uShape.zw - uShape.xy;
                float len = length(ab);
                vec2 t = ab / len;
                vec2 d = uShape.xy - p;
                float along = dot(d, t);
                float a2 = dot(d, d) - along * along + uHeight * uHeight;
                float s0 = along;
                float s1 = along + len;
                float i = (s1 / sqrt(a2 + s1 * s1) - s0 / sqrt(a2 + s0 * s0)) / a2;
                return 0.5 * uHeight * uHeight * i;
            }
            float rectDiffuse(vec2 p) {
                vec3 v[4];
                v[0] = normalize(vec3(uShape.xy - p, uHeight));
                v[1] = normalize(vec3(vec2(uShape.z, uShape.y) - p, uHeight));
                v[2] = normalize(vec3(uShape.zw - p, uHeight));
                v[3] = normalize(vec3(vec2(uShape.x, uShape.w) - p, uHeight));
                float sum = 0.0;
                for (int i = 0; i < 4; i++) {
                    vec3 a = v[i];
                    vec3 b = v[(i + 1) % 4];
                    vec3 c = cross(a, b);
                    float l = length(c);
                    if (l > 1e-7) {
                        sum += atan(l, dot(a, b)) * c.z / l;
                    }
                }
                return abs(sum) / 6.28318530718;
            }
            void main() {
                vec2 p = gl_FragCoord.xy;
                vec2 q;
                if (uType == 0) {
                    vec2 ab = uShape.zw - uShape.xy;
                    float k = clamp(dot(p - uShape.xy, ab) / dot(ab, ab), 0.0, 1.0);
                    q = uShape.xy + ab * k;
                    float dist = length(q - p);
                    q = dist <= uRadius ? p : q + (p - q) * (uRadius / dist);
                } else {
                    q = clamp(p, uShape.xy, uShape.zw);
                }
                vec3 l = normalize(vec3(q - p, uHeight));
                float spec = pow(max(normalize(l + vec3(0.0, 0.0, 1.0)).z, 0.0), uShininess);
                fragColor = vec4(uType == 0 ? segmentDiffuse(p) : rectDiffuse(p), spec, 0.0, 1.0);
            }
            """;

    private AreaLight2D() {
    }

    /**
     * Diffuse Bestrahlung durch ein Segment (unendlich lange Linie direkt darüber bei Normale {@code +z} = 1).
     *
     * @param light  Linienlicht
     * @param px     Punkt x
     * @param py     Punkt y
     * @param normal Einheitsnormale {@code {x, y, z}}
     * @return Bestrahlung {@code >= 0}
     */
    public static double diffuse(Segment light, double px, double py, double[] normal) {
        double abx = light.x2() - light.x1();
        double aby = light.y2() - light.y1();
        double len = Math.hypot(abx, aby);
        double tx = len > 0.0 ? abx / len : 1.0;
        double ty = len > 0.0 ? aby / len : 0.0;
        double dx = light.x1() - px;
        double dy = light.y1() - py;
        double h = light.height();
        double along = dx * tx + dy * ty;
        double a2 = dx * dx + dy * dy - along * along + h * h;
        double r0 = Math.sqrt(a2 + along * along);
        double r1 = Math.sqrt(a2 + (along + len) * (along + len));
        // Integral von (n·(d + s t)) / r^3 über die Länge; d0 ist der Lotfußpunkt der Trägergeraden.
        double nd0 = normal[0] * (dx - along * tx) + normal[1] * (dy - along * ty) + normal[2] * h;
        double nt = normal[0] * tx + normal[1] * ty;
        double integral = nd0 * ((along + len) / r1 - along / r0) / a2 + nt * (1.0 / r0 - 1.0 / r1);
        return Math.max(0.0, 0.5 * h * integral);
    }

    /**
     * Diffuse Bestrahlung durch ein Rechteck (Lambert-Polygonformel, {@code 1} = den Halbraum füllend).
     *
     * @param light  Rechtecklicht
     * @param px     Punkt x
     * @param py     Punkt y
     * @param normal Einheitsnormale
     * @return Formfaktor in {@code [0, 1]}
     */
    public static double diffuse(Rect light, double px, double py, double[] normal) {
        double[][] corners = {{light.minX(), light.minY()}, {light.maxX(), light.minY()},
            {light.maxX(), light.maxY()}, {light.minX(), light.maxY()}};
        double[][] v = new double[4][];
        for (int i = 0; i < 4; i++) {
            v[i] = normalize(corners[i][0] - px, corners[i][1] - py, light.height());
        }
        double sum = 0.0;
        for (int i = 0; i < 4; i++) {
            double[] a = v[i];
            double[] b = v[(i + 1) % 4];
            double cx = a[1] * b[2] - a[2] * b[1];
            double cy = a[2] * b[0] - a[0] * b[2];
            double cz = a[0] * b[1] - a[1] * b[0];
            double l = Math.sqrt(cx * cx + cy * cy + cz * cz);
            if (l > 1e-12) {
                double angle = Math.atan2(l, a[0] * b[0] + a[1] * b[1] + a[2] * b[2]);
                sum += angle * (cx * normal[0] + cy * normal[1] + cz * normal[2]) / l;
            }
        }
        return Math.min(1.0, Math.abs(sum) / (2.0 * Math.PI));
    }

    /**
     * Specular-Anteil eines Segment- oder Kapsellichts.
     *
     * @param light     Linienlicht
     * @param px        Punkt x
     * @param py        Punkt y
     * @param normal    Einheitsnormale
     * @param shininess Blinn-Phong-Exponent
     * @return Specular in {@code [0, 1]}
     */
    public static double specular(Segment light, double px, double py, double[] normal, double shininess) {
        double[] t = reflectionTarget(px, py, light.height(), normal);
        double abx = light.x2() - light.x1();
        double aby = light.y2() - light.y1();
        double len2 = abx * abx + aby * aby;
        double k = len2 > 0.0 ? Math.clamp(((t[0] - light.x1()) * abx + (t[1] - light.y1()) * aby) / len2, 0, 1) : 0;
        double qx = light.x1() + abx * k;
        double qy = light.y1() + aby * k;
        double dist = Math.hypot(t[0] - qx, t[1] - qy);
        if (dist <= light.radius()) {
            qx = t[0];
            qy = t[1];
        } else {
            qx += (t[0] - qx) * light.radius() / dist;
            qy += (t[1] - qy) * light.radius() / dist;
        }
        return blinn(qx - px, qy - py, light.height(), normal, shininess);
    }

    /**
     * Specular-Anteil eines Rechtecklichts.
     *
     * @param light     Rechtecklicht
     * @param px        Punkt x
     * @param py        Punkt y
     * @param normal    Einheitsnormale
     * @param shininess Blinn-Phong-Exponent
     * @return Specular in {@code [0, 1]}
     */
    public static double specular(Rect light, double px, double py, double[] normal, double shininess) {
        double[] t = reflectionTarget(px, py, light.height(), normal);
        double qx = Math.clamp(t[0], light.minX(), light.maxX());
        double qy = Math.clamp(t[1], light.minY(), light.maxY());
        return blinn(qx - px, qy - py, light.height(), normal, shininess);
    }

    private static double[] reflectionTarget(double px, double py, double height, double[] n) {
        double rz = Math.max(2.0 * n[2] * n[2] - 1.0, 1e-3);
        double s = height / rz;
        return new double[] {px + 2.0 * n[2] * n[0] * s, py + 2.0 * n[2] * n[1] * s};
    }

    private static double blinn(double lx, double ly, double lz, double[] n, double shininess) {
        double[] l = normalize(lx, ly, lz);
        double[] half = normalize(l[0], l[1], l[2] + 1.0);
        double nh = half[0] * n[0] + half[1] * n[1] + half[2] * n[2];
        return Math.pow(Math.max(nh, 0.0), shininess);
    }

    private static double[] normalize(double x, double y, double z) {
        double l = Math.sqrt(x * x + y * y + z * z);
        return new double[] {x / l, y / l, z / l};
    }
}

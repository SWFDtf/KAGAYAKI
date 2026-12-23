package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;

/**
 * Auflösungsunabhängiger Bezier-Pfad-Renderer ({@code #1464}): Kubische und quadratische Segmente werden im
 * Fragment-Shader ohne Zerlegung in Linien ausgewertet (Abstand per Newton-Iteration, Füllung per Bisektion auf
 * y-monotonen Teilkurven, Gerade-Ungerade-Regel). Die Segmente liegen als {@code RGBA32F}-Textur mit zwei Texeln je
 * Segment vor ({@link #toTexels()}).
 */
public final class VectorSdfLayer {

    private static final int COARSE = 24;
    private static final int NEWTON = 6;

    /**
     * Fragment-Shader. Pfadkoordinate = {@code uOrigin + gl_FragCoord.xy / uZoom}; {@code uHalfWidth} ist die halbe
     * Strichbreite in Pfadeinheiten. Ausgabe vormultipliziert.
     */
    public static final String FRAGMENT_GLSL = """
            #version 330 core
            uniform sampler2D uSegments;
            uniform int uCount;
            uniform vec2 uOrigin;
            uniform float uZoom;
            uniform float uHalfWidth;
            uniform vec4 uStroke;
            uniform vec4 uFill;
            out vec4 fragColor;
            vec2 a0, a1, a2, a3;
            vec2 point(float t) {
                float s = 1.0 - t;
                return s * s * s * a0 + 3.0 * s * s * t * a1 + 3.0 * s * t * t * a2 + t * t * t * a3;
            }
            float refine(vec2 p, float t) {
                for (int i = 0; i < 6; i++) {
                    float s = 1.0 - t;
                    vec2 q = point(t) - p;
                    vec2 d1 = 3.0 * (s * s * (a1 - a0) + 2.0 * s * t * (a2 - a1) + t * t * (a3 - a2));
                    vec2 d2 = 6.0 * (s * (a2 - 2.0 * a1 + a0) + t * (a3 - 2.0 * a2 + a1));
                    float slope = dot(d1, d1) + dot(q, d2);
                    if (slope <= 0.0) {
                        slope = max(dot(d1, d1), 1e-12);
                    }
                    t = clamp(t - dot(q, d1) / slope, 0.0, 1.0);
                }
                return distance(point(t), p);
            }
            void main() {
                vec2 p = uOrigin + gl_FragCoord.xy / uZoom;
                float best = 1e30;
                int crossings = 0;
                for (int i = 0; i < uCount; i++) {
                    vec4 x = texelFetch(uSegments, ivec2(2 * i, 0), 0);
                    vec4 y = texelFetch(uSegments, ivec2(2 * i + 1, 0), 0);
                    a0 = x.xy;
                    a1 = x.zw;
                    a2 = y.xy;
                    a3 = y.zw;
                    float before = 1e30;
                    float here = distance(a0, p);
                    for (int k = 1; k <= 24; k++) {
                        float after = distance(point(float(k) / 24.0), p);
                        if (here <= before && here <= after) {
                            best = min(best, min(here, refine(p, float(k - 1) / 24.0)));
                        }
                        before = here;
                        here = after;
                    }
                    if (here <= before) {
                        best = min(best, min(here, refine(p, 1.0)));
                    }
                    if ((a0.y <= p.y) != (a3.y <= p.y)) {
                        float low = 0.0;
                        float high = 1.0;
                        bool rising = a3.y > a0.y;
                        for (int k = 0; k < 24; k++) {
                            float mid = 0.5 * (low + high);
                            if ((point(mid).y <= p.y) == rising) {
                                low = mid;
                            } else {
                                high = mid;
                            }
                        }
                        if (point(0.5 * (low + high)).x > p.x) {
                            crossings++;
                        }
                    }
                }
                float signedDistance = (crossings % 2 == 1 ? -best : best) * uZoom;
                vec4 fill = uFill * clamp(0.5 - signedDistance, 0.0, 1.0);
                float stroke = uHalfWidth > 0.0 ? clamp(0.5 - (best - uHalfWidth) * uZoom, 0.0, 1.0) : 0.0;
                vec4 line = uStroke * stroke;
                fragColor = line + fill * (1.0 - line.a);
            }
            """;

    private final List<double[]> segments = new ArrayList<>();

    /** Erzeugt eine leere Ebene. */
    public VectorSdfLayer() {
    }

    /**
     * Fügt ein quadratisches Segment an (verlustfrei als kubisches).
     *
     * @param x0 Start X
     * @param y0 Start Y
     * @param cx Kontrollpunkt X
     * @param cy Kontrollpunkt Y
     * @param x1 Ende X
     * @param y1 Ende Y
     */
    public void quadratic(double x0, double y0, double cx, double cy, double x1, double y1) {
        cubic(x0, y0, x0 + 2.0 / 3.0 * (cx - x0), y0 + 2.0 / 3.0 * (cy - y0), x1 + 2.0 / 3.0 * (cx - x1),
                y1 + 2.0 / 3.0 * (cy - y1), x1, y1);
    }

    /**
     * Fügt ein kubisches Segment an und teilt es an seinen y-Extrema.
     *
     * @param x0 Start X
     * @param y0 Start Y
     * @param x1 erster Kontrollpunkt X
     * @param y1 erster Kontrollpunkt Y
     * @param x2 zweiter Kontrollpunkt X
     * @param y2 zweiter Kontrollpunkt Y
     * @param x3 Ende X
     * @param y3 Ende Y
     */
    public void cubic(double x0, double y0, double x1, double y1, double x2, double y2, double x3, double y3) {
        double[] curve = {x0, y0, x1, y1, x2, y2, x3, y3};
        double a = -y0 + 3 * y1 - 3 * y2 + y3;
        double b = 2 * (y0 - 2 * y1 + y2);
        double c = y1 - y0;
        List<Double> roots = new ArrayList<>();
        if (Math.abs(a) < 1e-12) {
            if (Math.abs(b) > 1e-12) {
                roots.add(-c / b);
            }
        } else if (b * b - 4 * a * c > 0) {
            double sqrt = Math.sqrt(b * b - 4 * a * c);
            roots.add((-b - sqrt) / (2 * a));
            roots.add((-b + sqrt) / (2 * a));
        }
        roots.sort(Double::compare);
        double done = 0.0;
        for (double t : roots) {
            if (t > done + 1e-9 && t < 1.0 - 1e-9) {
                double[][] parts = split(curve, (t - done) / (1.0 - done));
                segments.add(parts[0]);
                curve = parts[1];
                done = t;
            }
        }
        segments.add(curve);
    }

    /**
     * Anzahl der (y-monotonen) Segmente für {@code uCount}.
     *
     * @return Anzahl
     */
    public int segmentCount() {
        return segments.size();
    }

    /**
     * Texturdaten: {@code 2 * segmentCount()} RGBA-Texel in einer Zeile.
     *
     * @return Floats
     */
    public float[] toTexels() {
        float[] out = new float[segments.size() * 8];
        for (int i = 0; i < segments.size(); i++) {
            for (int k = 0; k < 8; k++) {
                out[i * 8 + k] = (float) segments.get(i)[k];
            }
        }
        return out;
    }

    /**
     * CPU-Referenz des Abstands zum Pfad.
     *
     * @param px Punkt X
     * @param py Punkt Y
     * @return Abstand in Pfadeinheiten
     */
    public double distance(double px, double py) {
        double best = Double.MAX_VALUE;
        for (double[] s : segments) {
            double before = Double.MAX_VALUE;
            double here = Math.hypot(s[0] - px, s[1] - py);
            for (int k = 1; k <= COARSE + 1; k++) {
                double[] q = k <= COARSE ? point(s, (double) k / COARSE) : null;
                double after = q == null ? Double.MAX_VALUE : Math.hypot(q[0] - px, q[1] - py);
                if (here <= before && here <= after) {
                    best = Math.min(best, Math.min(here, refine(s, px, py, (double) (k - 1) / COARSE)));
                }
                before = here;
                here = after;
            }
        }
        return best;
    }

    private static double refine(double[] s, double px, double py, double t) {
        for (int i = 0; i < NEWTON; i++) {
            double u = 1.0 - t;
            double[] q = point(s, t);
            double qx = q[0] - px;
            double qy = q[1] - py;
            double dx = 3 * (u * u * (s[2] - s[0]) + 2 * u * t * (s[4] - s[2]) + t * t * (s[6] - s[4]));
            double dy = 3 * (u * u * (s[3] - s[1]) + 2 * u * t * (s[5] - s[3]) + t * t * (s[7] - s[5]));
            double ex = 6 * (u * (s[4] - 2 * s[2] + s[0]) + t * (s[6] - 2 * s[4] + s[2]));
            double ey = 6 * (u * (s[5] - 2 * s[3] + s[1]) + t * (s[7] - 2 * s[5] + s[3]));
            double slope = dx * dx + dy * dy + qx * ex + qy * ey;
            if (slope <= 0.0) {
                slope = Math.max(dx * dx + dy * dy, 1e-12);
            }
            t = Math.max(0.0, Math.min(1.0, t - (qx * dx + qy * dy) / slope));
        }
        double[] q = point(s, t);
        return Math.hypot(q[0] - px, q[1] - py);
    }

    private static double[] point(double[] s, double t) {
        double u = 1.0 - t;
        double a = u * u * u;
        double b = 3 * u * u * t;
        double c = 3 * u * t * t;
        double d = t * t * t;
        return new double[] {a * s[0] + b * s[2] + c * s[4] + d * s[6], a * s[1] + b * s[3] + c * s[5] + d * s[7]};
    }

    private static double[][] split(double[] s, double t) {
        double[] left = new double[8];
        double[] right = new double[8];
        for (int k = 0; k < 2; k++) {
            double p01 = s[k] + (s[2 + k] - s[k]) * t;
            double p12 = s[2 + k] + (s[4 + k] - s[2 + k]) * t;
            double p23 = s[4 + k] + (s[6 + k] - s[4 + k]) * t;
            double p012 = p01 + (p12 - p01) * t;
            double p123 = p12 + (p23 - p12) * t;
            double mid = p012 + (p123 - p012) * t;
            left[k] = s[k];
            left[2 + k] = p01;
            left[4 + k] = p012;
            left[6 + k] = mid;
            right[k] = mid;
            right[2 + k] = p123;
            right[4 + k] = p23;
            right[6 + k] = s[6 + k];
        }
        return new double[][] {left, right};
    }
}

package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Reine-Java-Erzeugung von Multi-Channel- und Multi-Channel-True-Signed-Distance-Fields (MSDF/MTSDF) aus
 * TrueType-Umrissen ({@code #2625}), angelehnt an Chlumskys {@code msdfgen}:
 *
 * <ol>
 *   <li>Umriss → Kanten (Linien und quadratische Béziers inklusive impliziter On-Curve-Punkte).</li>
 *   <li>Kantenfärbung ({@code edgeColoringSimple}): Ecken (Richtungswechsel über ca. 8°, {@code sin(3 rad)})
 *       wechseln zwischen
 *       {@code CYAN}/{@code MAGENTA}/{@code YELLOW}; Konturen ohne Ecke sind {@code WHITE}; Konturen mit genau einer
 *       Ecke werden in Drittel geteilt.</li>
 *   <li>Je Texel und Kanal: nächstgelegene Kante dieses Kanals (Tiebreak über Orthogonalität),
 *       Wert = vorzeichenbehaftete
 *       Pseudo-Distanz; Alpha (MTSDF) = echte vorzeichenbehaftete Distanz.</li>
 *   <li>Fehlerkorrektur (Clash-Erkennung zwischen Nachbartexeln, Gleichsetzen auf den Median).</li>
 * </ol>
 *
 * <p>Die Felder sind normiert: {@code wert = distanz_px / pxRange + 0.5} (innen &gt; 0.5). Zeile 0 des Bitmaps liegt
 * unten (y nach oben wie im Font); {@link MsdfBitmap#toRgba8TopDown()} liefert die GPU-Upload-Reihenfolge.
 * {@link #FRAGMENT_SHADER_GLSL} enthält den passenden GLSL-3.30-Fragment-Shader mit Outline und Drop-Shadow.</p>
 */
public final class MsdfGlyphGenerator {

    /** Kanalmaske Rot. */
    public static final int RED = 1;
    /** Kanalmaske Grün. */
    public static final int GREEN = 2;
    /** Kanalmaske Blau. */
    public static final int BLUE = 4;
    /** Farbe Cyan (Grün+Blau). */
    public static final int CYAN = GREEN | BLUE;
    /** Farbe Magenta (Rot+Blau). */
    public static final int MAGENTA = RED | BLUE;
    /** Farbe Gelb (Rot+Grün). */
    public static final int YELLOW = RED | GREEN;
    /** Farbe Weiß (alle Kanäle). */
    public static final int WHITE = RED | GREEN | BLUE;

    private static final double CORNER_ANGLE_THRESHOLD = 3.0;
    private static final double EDGE_THRESHOLD = 1.001;

    /**
     * GLSL-3.30-Fragment-Shader für MSDF/MTSDF-Text mit Outline und Drop-Shadow (Uniforms {@code u_msdf},
     * {@code u_pxRange}, {@code u_textColor}, {@code u_outlineColor}, {@code u_outlineWidth},
     * {@code u_shadowColor}, {@code u_shadowOffset}, {@code u_shadowSoftness}).
     */
    public static final String FRAGMENT_SHADER_GLSL = """
            #version 330 core
            in vec2 v_uv;
            out vec4 fragColor;
            uniform sampler2D u_msdf;
            uniform float u_pxRange;
            uniform vec4 u_textColor;
            uniform vec4 u_outlineColor;
            uniform float u_outlineWidth;
            uniform vec4 u_shadowColor;
            uniform vec2 u_shadowOffset;
            uniform float u_shadowSoftness;
            float median(float r, float g, float b) { return max(min(r, g), min(max(r, g), b)); }
            float screenPxRange() {
                vec2 unitRange = vec2(u_pxRange) / vec2(textureSize(u_msdf, 0));
                vec2 screenTexSize = vec2(1.0) / fwidth(v_uv);
                return max(0.5 * dot(unitRange, screenTexSize), 1.0);
            }
            void main() {
                vec4 s = texture(u_msdf, v_uv);
                float spr = screenPxRange();
                float d = median(s.r, s.g, s.b) - 0.5;
                float fill = clamp(spr * d + 0.5, 0.0, 1.0);
                float outline = clamp(spr * (d + u_outlineWidth) + 0.5, 0.0, 1.0);
                float sd = texture(u_msdf, v_uv - u_shadowOffset).a - 0.5;
                float shadow = smoothstep(-u_shadowSoftness, u_shadowSoftness, sd);
                vec4 base = mix(u_shadowColor * shadow, u_outlineColor, outline);
                fragColor = mix(base, u_textColor, fill);
            }
            """;

    /** Kante eines Umrisses (linear oder quadratisch) mit Farbe. */
    private static final class Edge {
        private final double[] p;
        private final boolean quadratic;
        private int color = WHITE;

        Edge(double[] points, boolean quadratic) {
            this.p = points;
            this.quadratic = quadratic;
        }

        double[] point(double t) {
            if (!quadratic) {
                return new double[] {p[0] + (p[2] - p[0]) * t, p[1] + (p[3] - p[1]) * t};
            }
            double u = 1 - t;
            return new double[] {
                u * u * p[0] + 2 * u * t * p[2] + t * t * p[4],
                u * u * p[1] + 2 * u * t * p[3] + t * t * p[5]
            };
        }

        double[] direction(double t) {
            double dx;
            double dy;
            if (!quadratic) {
                dx = p[2] - p[0];
                dy = p[3] - p[1];
            } else {
                dx = 2 * ((1 - t) * (p[2] - p[0]) + t * (p[4] - p[2]));
                dy = 2 * ((1 - t) * (p[3] - p[1]) + t * (p[5] - p[3]));
                if (dx == 0 && dy == 0) {
                    dx = p[4] - p[0];
                    dy = p[5] - p[1];
                }
            }
            double len = Math.hypot(dx, dy);
            return len == 0 ? new double[] {1, 0} : new double[] {dx / len, dy / len};
        }

        Edge[] splitInThirds() {
            if (!quadratic) {
                double[] a = point(1.0 / 3);
                double[] b = point(2.0 / 3);
                return new Edge[] {
                    new Edge(new double[] {p[0], p[1], a[0], a[1]}, false),
                    new Edge(new double[] {a[0], a[1], b[0], b[1]}, false),
                    new Edge(new double[] {b[0], b[1], p[2], p[3]}, false)
                };
            }
            Edge[] out = new Edge[3];
            double[] bounds = {0, 1.0 / 3, 2.0 / 3, 1};
            for (int i = 0; i < 3; i++) {
                double t0 = bounds[i];
                double t1 = bounds[i + 1];
                double[] s = point(t0);
                double[] e = point(t1);
                double tm = (t0 + t1) / 2;
                double[] m = point(tm);
                double cx = 2 * m[0] - 0.5 * (s[0] + e[0]);
                double cy = 2 * m[1] - 0.5 * (s[1] + e[1]);
                out[i] = new Edge(new double[] {s[0], s[1], cx, cy, e[0], e[1]}, true);
            }
            return out;
        }

        /** Liefert {@code {signedDistance, orthogonality, param}} (innen positiv, Außenkonturen im Uhrzeigersinn). */
        double[] signedDistance(double x, double y) {
            if (!quadratic) {
                double abx = p[2] - p[0];
                double aby = p[3] - p[1];
                double len2 = abx * abx + aby * aby;
                double t = len2 == 0 ? 0 : ((x - p[0]) * abx + (y - p[1]) * aby) / len2;
                return finish(x, y, t);
            }
            double qax = p[0] - x;
            double qay = p[1] - y;
            double abx = p[2] - p[0];
            double aby = p[3] - p[1];
            double brx = p[4] - p[2] - abx;
            double bry = p[5] - p[3] - aby;
            double a = brx * brx + bry * bry;
            double b = 3 * (abx * brx + aby * bry);
            double c = 2 * (abx * abx + aby * aby) + (qax * brx + qay * bry);
            double d = qax * abx + qay * aby;
            double[] roots = solveCubic(a, b, c, d);
            double bestT = 0;
            double best = Double.MAX_VALUE;
            List<Double> candidates = new ArrayList<>();
            candidates.add(0.0);
            candidates.add(1.0);
            for (double r : roots) {
                if (r > 0 && r < 1) {
                    candidates.add(r);
                }
            }
            for (double t : candidates) {
                double[] q = point(t);
                double dist = Math.hypot(x - q[0], y - q[1]);
                if (dist < best) {
                    best = dist;
                    bestT = t;
                }
            }
            if (bestT == 0) {
                double[] dir = direction(0);
                if ((x - p[0]) * dir[0] + (y - p[1]) * dir[1] < 0) {
                    bestT = -1e-9;
                }
            } else if (bestT == 1) {
                double[] dir = direction(1);
                if ((x - p[4]) * dir[0] + (y - p[5]) * dir[1] > 0) {
                    bestT = 1 + 1e-9;
                }
            }
            return finish(x, y, bestT);
        }

        private double[] finish(double x, double y, double param) {
            double t = Math.clamp(param, 0, 1);
            double[] q = point(t);
            double[] dir = direction(t);
            double vx = x - q[0];
            double vy = y - q[1];
            double dist = Math.hypot(vx, vy);
            double cross = dir[0] * vy - dir[1] * vx;
            double sign = cross <= 0 ? 1 : -1;
            double ortho = dist == 0 ? 0 : Math.abs((dir[0] * vx + dir[1] * vy) / dist);
            return new double[] {sign * dist, ortho, param};
        }

        double pseudoDistance(double x, double y, double[] sd) {
            double param = sd[2];
            double result = sd[0];
            if (param < 0 || param > 1) {
                double[] origin = param < 0 ? point(0) : point(1);
                double[] dir = direction(param < 0 ? 0 : 1);
                double vx = x - origin[0];
                double vy = y - origin[1];
                double ts = vx * dir[0] + vy * dir[1];
                if (param < 0 ? ts < 0 : ts > 0) {
                    double pseudo = -(dir[0] * vy - dir[1] * vx);
                    if (Math.abs(pseudo) <= Math.abs(result)) {
                        result = pseudo;
                    }
                }
            }
            return result;
        }
    }

    /**
     * MSDF/MTSDF-Ergebnis (Fließkomma, je Texel {@code r, g, b, a}).
     *
     * @param width      Breite in Texeln
     * @param height     Höhe in Texeln
     * @param channels   normierte Kanalwerte (Zeile 0 unten)
     * @param scale      Pixel je Font-Einheit
     * @param translateX Verschiebung x in Font-Einheiten (Texel = (font + translate) · scale)
     * @param translateY Verschiebung y in Font-Einheiten
     * @param pxRange    Distanzbereich in Texeln
     */
    public record MsdfBitmap(int width, int height, float[] channels, double scale, double translateX,
                             double translateY, double pxRange) {
        /**
         * Validiert und kopiert die Kanaldaten.
         *
         * @param width      Breite
         * @param height     Höhe
         * @param channels   Kanaldaten
         * @param scale      Skalierung
         * @param translateX Verschiebung x
         * @param translateY Verschiebung y
         * @param pxRange    Distanzbereich
         */
        public MsdfBitmap {
            if (channels.length != width * height * 4) {
                throw new IllegalArgumentException("Kanallänge passt nicht zu " + width + "x" + height);
            }
            channels = channels.clone();
        }

        /**
         * Liefert eine Kopie der Kanaldaten.
         *
         * @return Kanaldaten
         */
        @Override
        public float[] channels() {
            return channels.clone();
        }

        /**
         * Liest einen Kanal eines Texels (mit Randbegrenzung).
         *
         * @param x       Spalte
         * @param y       Zeile (0 unten)
         * @param channel 0..3
         * @return Kanalwert
         */
        public float texel(int x, int y, int channel) {
            int cx = Math.clamp(x, 0, width - 1);
            int cy = Math.clamp(y, 0, height - 1);
            return channels[(cy * width + cx) * 4 + channel];
        }

        /**
         * Bilineares Sampling wie {@code GL_LINEAR} (Texelzentren bei {@code i + 0.5}).
         *
         * @param tx x in Texeln
         * @param ty y in Texeln
         * @return {@code r, g, b, a}
         */
        public float[] sample(double tx, double ty) {
            double fx = tx - 0.5;
            double fy = ty - 0.5;
            int x0 = (int) Math.floor(fx);
            int y0 = (int) Math.floor(fy);
            double ax = fx - x0;
            double ay = fy - y0;
            float[] out = new float[4];
            for (int c = 0; c < 4; c++) {
                double top = texel(x0, y0, c) * (1 - ax) + texel(x0 + 1, y0, c) * ax;
                double bottom = texel(x0, y0 + 1, c) * (1 - ax) + texel(x0 + 1, y0 + 1, c) * ax;
                out[c] = (float) (top * (1 - ay) + bottom * ay);
            }
            return out;
        }

        /**
         * Rekonstruiert die vorzeichenbehaftete Distanz in Texeln (Median der RGB-Kanäle).
         *
         * @param tx x in Texeln
         * @param ty y in Texeln
         * @return Distanz in Texeln (innen positiv)
         */
        public double medianDistance(double tx, double ty) {
            float[] s = sample(tx, ty);
            return (median(s[0], s[1], s[2]) - 0.5) * pxRange;
        }

        /**
         * Liefert eine auf IEEE-754-Halbgenauigkeit quantisierte Kopie (entspricht einer {@code RGBA16F}-Textur).
         *
         * @return quantisiertes Bitmap
         */
        public MsdfBitmap quantizedToHalfFloat() {
            float[] q = new float[channels.length];
            for (int i = 0; i < q.length; i++) {
                q[i] = Float.float16ToFloat(Float.floatToFloat16(channels[i]));
            }
            return new MsdfBitmap(width, height, q, scale, translateX, translateY, pxRange);
        }

        /**
         * Liefert {@code RGBA8}-Bytes in GPU-Upload-Reihenfolge (oberste Zeile zuerst), Werte auf {@code [0, 1]}
         * begrenzt.
         *
         * @return RGBA8-Daten
         */
        public byte[] toRgba8TopDown() {
            byte[] out = new byte[width * height * 4];
            for (int y = 0; y < height; y++) {
                int srcRow = height - 1 - y;
                for (int x = 0; x < width; x++) {
                    for (int c = 0; c < 4; c++) {
                        float v = channels[(srcRow * width + x) * 4 + c];
                        out[(y * width + x) * 4 + c] = (byte) Math.round(Math.clamp(v, 0f, 1f) * 255f);
                    }
                }
            }
            return out;
        }
    }

    /**
     * Ergebnis der Kantenfehler-Messung gegen die Vektor-Referenz.
     *
     * @param rmsEdgeErrorEm   RMS der Kantenverschiebung (Distanzfehler im Kantenband) relativ zur Em-Größe
     * @param rmsEdgeErrorPx   RMS der Kantenverschiebung in Ausgabepixeln
     * @param rmsCoverageError RMS der Abdeckungsdifferenz im Kantenband (0..1)
     * @param maxCoverageError maximale Abdeckungsdifferenz im Kantenband
     * @param edgePixels       Anzahl Pixel im Kantenband
     * @param magnification    Vergrößerungsfaktor
     */
    public record EdgeErrorReport(double rmsEdgeErrorEm, double rmsEdgeErrorPx, double rmsCoverageError,
                                  double maxCoverageError, int edgePixels, int magnification) {
    }

    private MsdfGlyphGenerator() {
    }

    /**
     * Median dreier Werte ({@code max(min(r, g), min(max(r, g), b))}).
     *
     * @param r Rot
     * @param g Grün
     * @param b Blau
     * @return Median
     */
    public static float median(float r, float g, float b) {
        return Math.max(Math.min(r, g), Math.min(Math.max(r, g), b));
    }

    /**
     * Erzeugt ein MTSDF eines Umrisses mit automatischem Rahmen.
     *
     * @param outline  Glyphumriss (Font-Einheiten)
     * @param scale    Pixel je Font-Einheit
     * @param pxRange  Distanzbereich in Texeln (typisch 4)
     * @return Bitmap mit Rand von {@code ceil(pxRange)} Texeln
     */
    public static MsdfBitmap generate(OpenTypeFontFile.GlyphOutline outline, double scale, double pxRange) {
        Objects.requireNonNull(outline, "outline");
        if (scale <= 0 || pxRange <= 0) {
            throw new IllegalArgumentException("scale und pxRange müssen positiv sein");
        }
        int pad = (int) Math.ceil(pxRange);
        int width = (int) Math.ceil((outline.xMax() - outline.xMin()) * scale) + 2 * pad;
        int height = (int) Math.ceil((outline.yMax() - outline.yMin()) * scale) + 2 * pad;
        double tx = pad / scale - outline.xMin();
        double ty = pad / scale - outline.yMin();
        return generate(outline, Math.max(1, width), Math.max(1, height), scale, tx, ty, pxRange);
    }

    /**
     * Erzeugt ein MTSDF mit expliziter Abbildung {@code texel = (font + translate) · scale}.
     *
     * @param outline    Glyphumriss
     * @param width      Breite in Texeln
     * @param height     Höhe in Texeln
     * @param scale      Pixel je Font-Einheit
     * @param translateX Verschiebung x (Font-Einheiten)
     * @param translateY Verschiebung y (Font-Einheiten)
     * @param pxRange    Distanzbereich in Texeln
     * @return Bitmap
     */
    public static MsdfBitmap generate(OpenTypeFontFile.GlyphOutline outline, int width, int height, double scale,
                                      double translateX, double translateY, double pxRange) {
        List<List<Edge>> contours = buildEdges(outline);
        for (List<Edge> contour : contours) {
            colorEdges(contour);
        }
        List<Edge> edges = new ArrayList<>();
        contours.forEach(edges::addAll);
        float[] channels = new float[width * height * 4];
        double rangeFont = pxRange / scale;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                double fx = (x + 0.5) / scale - translateX;
                double fy = (y + 0.5) / scale - translateY;
                double[] values = distances(edges, fx, fy);
                int base = (y * width + x) * 4;
                for (int c = 0; c < 4; c++) {
                    channels[base + c] = (float) (values[c] / rangeFont + 0.5);
                }
            }
        }
        correctErrors(channels, width, height, pxRange);
        return new MsdfBitmap(width, height, channels, scale, translateX, translateY, pxRange);
    }

    private static double[] distances(List<Edge> edges, double x, double y) {
        double[] bestDist = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
        double[] bestOrtho = {Double.MAX_VALUE, Double.MAX_VALUE, Double.MAX_VALUE};
        Edge[] bestEdge = new Edge[3];
        double[][] bestSd = new double[3][];
        double trueDist = Double.MAX_VALUE;
        double trueOrtho = Double.MAX_VALUE;
        double trueSigned = -Double.MAX_VALUE;
        for (Edge e : edges) {
            double[] sd = e.signedDistance(x, y);
            double abs = Math.abs(sd[0]);
            if (closer(abs, sd[1], trueDist, trueOrtho)) {
                trueDist = abs;
                trueOrtho = sd[1];
                trueSigned = sd[0];
            }
            for (int c = 0; c < 3; c++) {
                if ((e.color & (1 << c)) != 0 && closer(abs, sd[1], bestDist[c], bestOrtho[c])) {
                    bestDist[c] = abs;
                    bestOrtho[c] = sd[1];
                    bestEdge[c] = e;
                    bestSd[c] = sd;
                }
            }
        }
        double[] out = new double[4];
        for (int c = 0; c < 3; c++) {
            out[c] = bestEdge[c] == null ? -Double.MAX_VALUE / 4 : bestEdge[c].pseudoDistance(x, y, bestSd[c]);
        }
        out[3] = edges.isEmpty() ? -1e9 : trueSigned;
        for (int c = 0; c < 4; c++) {
            out[c] = Math.clamp(out[c], -1e6, 1e6);
        }
        return out;
    }

    private static boolean closer(double dist, double ortho, double bestDist, double bestOrtho) {
        double eps = 1e-9 * Math.max(1, dist);
        return dist < bestDist - eps || Math.abs(dist - bestDist) <= eps && ortho < bestOrtho;
    }

    private static List<List<Edge>> buildEdges(OpenTypeFontFile.GlyphOutline outline) {
        List<List<Edge>> result = new ArrayList<>();
        for (OpenTypeFontFile.Contour contour : outline.contours()) {
            int[] xs = contour.x();
            int[] ys = contour.y();
            boolean[] on = contour.onCurve();
            int n = xs.length;
            List<double[]> pts = new ArrayList<>();
            List<Boolean> flags = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                pts.add(new double[] {xs[i], ys[i]});
                flags.add(on[i]);
                if (!on[i] && !on[j]) {
                    pts.add(new double[] {(xs[i] + xs[j]) / 2.0, (ys[i] + ys[j]) / 2.0});
                    flags.add(true);
                }
            }
            int start = flags.indexOf(true);
            if (start < 0) {
                continue;
            }
            int m = pts.size();
            List<Edge> edges = new ArrayList<>();
            int i = 0;
            while (i < m) {
                double[] a = pts.get((start + i) % m);
                int k = (start + i + 1) % m;
                if (flags.get(k)) {
                    double[] b = pts.get(k);
                    if (a[0] != b[0] || a[1] != b[1]) {
                        edges.add(new Edge(new double[] {a[0], a[1], b[0], b[1]}, false));
                    }
                    i++;
                } else {
                    double[] c = pts.get(k);
                    double[] b = pts.get((start + i + 2) % m);
                    edges.add(new Edge(new double[] {a[0], a[1], c[0], c[1], b[0], b[1]}, true));
                    i += 2;
                }
            }
            if (!edges.isEmpty()) {
                result.add(edges);
            }
        }
        return result;
    }

    private static boolean isCorner(double[] a, double[] b, double crossThreshold) {
        double dot = a[0] * b[0] + a[1] * b[1];
        double cross = a[0] * b[1] - a[1] * b[0];
        return dot <= 0 || Math.abs(cross) > crossThreshold;
    }

    private static void colorEdges(List<Edge> contour) {
        double crossThreshold = Math.sin(CORNER_ANGLE_THRESHOLD);
        List<Integer> corners = new ArrayList<>();
        int n = contour.size();
        for (int i = 0; i < n; i++) {
            Edge prev = contour.get((i - 1 + n) % n);
            if (isCorner(prev.direction(1), contour.get(i).direction(0), crossThreshold)) {
                corners.add(i);
            }
        }
        if (corners.isEmpty()) {
            contour.forEach(e -> e.color = WHITE);
            return;
        }
        if (corners.size() == 1) {
            int corner = corners.get(0);
            List<Edge> rotated = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                rotated.add(contour.get((corner + i) % n));
            }
            if (rotated.size() < 3) {
                List<Edge> split = new ArrayList<>();
                for (Edge e : rotated) {
                    split.addAll(List.of(e.splitInThirds()));
                }
                rotated = split;
            }
            int[] colors = {MAGENTA, WHITE, YELLOW};
            int count = rotated.size();
            for (int i = 0; i < count; i++) {
                int trichotomy = (int) (3 + 2.875 * i / (count - 1) - 1.4375 + 0.5) - 3;
                rotated.get(i).color = colors[1 + trichotomy];
            }
            contour.clear();
            contour.addAll(rotated);
            return;
        }
        int[] palette = {CYAN, MAGENTA, YELLOW};
        int colorIndex = 0;
        int firstColor = palette[0];
        int spline = 0;
        int startCorner = corners.get(0);
        for (int i = 0; i < n; i++) {
            int index = (startCorner + i) % n;
            if (i > 0 && corners.contains(index)) {
                spline++;
                colorIndex = (colorIndex + 1) % 3;
                boolean lastSpline = spline == corners.size() - 1;
                if (lastSpline && palette[colorIndex] == firstColor) {
                    colorIndex = (colorIndex + 1) % 3;
                }
            }
            contour.get(index).color = palette[colorIndex];
        }
    }

    private static void correctErrors(float[] ch, int width, int height, double pxRange) {
        double threshold = EDGE_THRESHOLD / pxRange;
        boolean[] clash = new boolean[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int a = (y * width + x) * 4;
                if (x > 0 && detectClash(ch, a, a - 4, threshold)
                        || x < width - 1 && detectClash(ch, a, a + 4, threshold)
                        || y > 0 && detectClash(ch, a, a - width * 4, threshold)
                        || y < height - 1 && detectClash(ch, a, a + width * 4, threshold)) {
                    clash[y * width + x] = true;
                }
            }
        }
        for (int i = 0; i < clash.length; i++) {
            if (clash[i]) {
                int a = i * 4;
                float m = median(ch[a], ch[a + 1], ch[a + 2]);
                ch[a] = m;
                ch[a + 1] = m;
                ch[a + 2] = m;
            }
        }
    }

    private static boolean detectClash(float[] ch, int ia, int ib, double threshold) {
        float a0 = ch[ia];
        float a1 = ch[ia + 1];
        float a2 = ch[ia + 2];
        float b0 = ch[ib];
        float b1 = ch[ib + 1];
        float b2 = ch[ib + 2];
        float tmp;
        if (Math.abs(b0 - a0) < Math.abs(b1 - a1)) {
            tmp = a0;
            a0 = a1;
            a1 = tmp;
            tmp = b0;
            b0 = b1;
            b1 = tmp;
        }
        if (Math.abs(b1 - a1) < Math.abs(b2 - a2)) {
            tmp = a1;
            a1 = a2;
            a2 = tmp;
            tmp = b1;
            b1 = b2;
            b2 = tmp;
            if (Math.abs(b0 - a0) < Math.abs(b1 - a1)) {
                tmp = a0;
                a0 = a1;
                a1 = tmp;
                tmp = b0;
                b0 = b1;
                b1 = tmp;
            }
        }
        return Math.abs(b1 - a1) >= threshold && !(b0 == b1 && b0 == b2) && Math.abs(a2 - 0.5f) >= Math.abs(b2 - 0.5f);
    }

    private static double[] roots(double a, double b, double c) {
        if (Math.abs(a) < 1e-14) {
            if (Math.abs(b) < 1e-14) {
                return new double[0];
            }
            return new double[] {-c / b};
        }
        double disc = b * b - 4 * a * c;
        if (disc < 0) {
            return new double[0];
        }
        double s = Math.sqrt(disc);
        return new double[] {(-b + s) / (2 * a), (-b - s) / (2 * a)};
    }

    private static double[] solveCubic(double a, double b, double c, double d) {
        if (Math.abs(a) < 1e-12 * (Math.abs(b) + Math.abs(c) + Math.abs(d) + 1e-300)) {
            return roots(b, c, d);
        }
        double bn = b / a;
        double cn = c / a;
        double dn = d / a;
        double a2 = bn * bn;
        double q = (a2 - 3 * cn) / 9;
        double r = (bn * (2 * a2 - 9 * cn) + 27 * dn) / 54;
        double r2 = r * r;
        double q3 = q * q * q;
        double shift = bn / 3;
        if (r2 < q3) {
            double t = Math.acos(Math.clamp(r / Math.sqrt(q3), -1, 1));
            double m = -2 * Math.sqrt(q);
            return new double[] {
                m * Math.cos(t / 3) - shift,
                m * Math.cos((t + 2 * Math.PI) / 3) - shift,
                m * Math.cos((t - 2 * Math.PI) / 3) - shift
            };
        }
        double aa = -Math.signum(r) * Math.cbrt(Math.abs(r) + Math.sqrt(r2 - q3));
        double bb = aa == 0 ? 0 : q / aa;
        return new double[] {aa + bb - shift};
    }

    // ------------------------------------------------------------------ Vektor-Referenz und Messung

    /**
     * Exakte vorzeichenbehaftete Distanz zum Umriss (Font-Einheiten, innen positiv nach Nonzero-Windungsregel).
     *
     * @param outline Umriss
     * @param x       x (Font-Einheiten)
     * @param y       y (Font-Einheiten)
     * @return Distanz
     */
    public static double referenceSignedDistance(OpenTypeFontFile.GlyphOutline outline, double x, double y) {
        List<List<Edge>> contours = buildEdges(outline);
        return referenceSignedDistance(contours, x, y);
    }

    private static double referenceSignedDistance(List<List<Edge>> contours, double x, double y) {
        double best = Double.MAX_VALUE;
        int winding = 0;
        for (List<Edge> contour : contours) {
            for (Edge e : contour) {
                double[] sd = e.signedDistance(x, y);
                best = Math.min(best, Math.abs(sd[0]));
                winding += windingContribution(e, x, y);
            }
        }
        return winding != 0 ? best : -best;
    }

    private static int windingContribution(Edge e, double x, double y) {
        int steps = e.quadratic ? 64 : 1;
        int w = 0;
        double[] prev = e.point(0);
        for (int s = 1; s <= steps; s++) {
            double[] cur = e.point(s / (double) steps);
            if (prev[1] <= y) {
                if (cur[1] > y && cross(prev, cur, x, y) > 0) {
                    w++;
                }
            } else if (cur[1] <= y && cross(prev, cur, x, y) < 0) {
                w--;
            }
            prev = cur;
        }
        return w;
    }

    private static double cross(double[] a, double[] b, double x, double y) {
        return (b[0] - a[0]) * (y - a[1]) - (x - a[0]) * (b[1] - a[1]);
    }

    /**
     * Misst den Kantenfehler eines MSDF bei Vergrößerung gegen die exakte Vektor-Referenz: Beide Seiten werden mit
     * demselben 1-Pixel-Antialiasing-Filter ({@code clamp(d + 0.5, 0, 1)}) gerastert; ausgewertet wird das
     * Kantenband ({@code |d_ref| < 1.5} Ausgabepixel). Zusätzlich wird die Kantenverschiebung
     * ({@code |d_msdf - d_ref|}) als RMS in Ausgabepixeln und relativ zur Em-Größe ausgewiesen.
     *
     * @param outline       Umriss
     * @param bitmap        MSDF (z. B. {@link MsdfBitmap#quantizedToHalfFloat()})
     * @param magnification Vergrößerungsfaktor (z. B. 8)
     * @param unitsPerEm    Em-Größe der Schrift in Font-Einheiten
     * @return Fehlerbericht
     */
    public static EdgeErrorReport measureEdgeError(OpenTypeFontFile.GlyphOutline outline, MsdfBitmap bitmap,
                                                   int magnification, int unitsPerEm) {
        List<List<Edge>> contours = buildEdges(outline);
        int w = bitmap.width() * magnification;
        int h = bitmap.height() * magnification;
        double sum = 0;
        double displacementSum = 0;
        double max = 0;
        int count = 0;
        double outPxPerFont = bitmap.scale() * magnification;
        for (int oy = 0; oy < h; oy++) {
            for (int ox = 0; ox < w; ox++) {
                double tx = (ox + 0.5) / magnification;
                double ty = (oy + 0.5) / magnification;
                double fx = tx / bitmap.scale() - bitmap.translateX();
                double fy = ty / bitmap.scale() - bitmap.translateY();
                double ref = referenceSignedDistance(contours, fx, fy) * outPxPerFont;
                if (Math.abs(ref) >= 1.5) {
                    continue;
                }
                double msdf = bitmap.medianDistance(tx, ty) * magnification;
                double covRef = Math.clamp(ref + 0.5, 0, 1);
                double covMsdf = Math.clamp(msdf + 0.5, 0, 1);
                double diff = covMsdf - covRef;
                sum += diff * diff;
                displacementSum += (msdf - ref) * (msdf - ref);
                max = Math.max(max, Math.abs(diff));
                count++;
            }
        }
        double rmsPx = count == 0 ? 0 : Math.sqrt(displacementSum / count);
        double emPx = unitsPerEm * outPxPerFont;
        return new EdgeErrorReport(rmsPx / emPx, rmsPx, count == 0 ? 0 : Math.sqrt(sum / count), max, count,
                magnification);
    }
}

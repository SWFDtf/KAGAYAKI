package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 2D-Soft-Shadows aus konvexen Polygon-Occludern für Punkt- und Richtungslichter ({@code #1432}).
 *
 * <p>Zwei Verfahren liefern einen Sichtbarkeitswert {@code 0..1} (1 = voll beleuchtet) je Empfängerpunkt:</p>
 * <ul>
 *   <li><b>Analytisch</b> ({@link #visibility}): Der Occluder wird auf den Bereich zwischen Empfänger und
 *       Lichtebene zugeschnitten; sein vom Empfänger aus gesehenes Winkelintervall wird auf die Lichtscheibe
 *       projiziert, der verdeckte Flächenanteil der Scheibe ergibt sich exakt über den Kreissegment-Anteil
 *       {@code F(t)}. Dadurch wächst die Penumbra linear mit dem Lichtradius und läuft an der Occluder-Kante
 *       exakt auf Breite 0 zu (nahtloser Anschluss).</li>
 *   <li><b>Raymarching</b> ({@link #raymarchedVisibility}): Sphere-Tracing im vorzeichenbehafteten
 *       Jump-Flooding-Distanzfeld ({@link DistanceField}); Minimum von {@code F(k·d/t)} mit
 *       {@code k = 1/tan(Halbwinkel des Lichts)}.</li>
 * </ul>
 * <p>Lichtmodell: Die Lichtscheibe wird auf die Ebene durch ihren Mittelpunkt senkrecht zur Blickrichtung des
 * Empfängers projiziert (Näherung für {@code R ≪ Abstand}).</p>
 */
public final class ShadowCaster2D {

    /**
     * Lichtquelle.
     *
     * @param directional {@code true} für ein Richtungslicht
     * @param x           Punktlicht: Position X; Richtungslicht: Richtung zum Licht hin (X)
     * @param y           Punktlicht: Position Y; Richtungslicht: Richtung zum Licht hin (Y)
     * @param radius      Punktlicht: Lichtradius in Weltmaßen; Richtungslicht: Halbwinkel in Radiant
     */
    public record Light(boolean directional, double x, double y, double radius) {

        /**
         * Erzeugt ein Punktlicht mit Flächenradius.
         *
         * @param x      Position X
         * @param y      Position Y
         * @param radius Lichtradius in Weltmaßen ({@code 0} = harter Schatten)
         * @return Licht
         */
        public static Light point(double x, double y, double radius) {
            return new Light(false, x, y, radius);
        }

        /**
         * Erzeugt ein Richtungslicht.
         *
         * @param towardsX         X der Richtung zum Licht hin (wird normiert)
         * @param towardsY         Y der Richtung zum Licht hin (wird normiert)
         * @param angularRadiusRad Halbwinkel der Lichtquelle in Radiant ({@code 0} = hart)
         * @return Licht
         */
        public static Light directional(double towardsX, double towardsY, double angularRadiusRad) {
            double len = Math.hypot(towardsX, towardsY);
            return new Light(true, towardsX / len, towardsY / len, angularRadiusRad);
        }
    }

    /**
     * Jump-Flooding-Distanzfeld der Occluder (vorzeichenbehafteter Abstand zum Occluder-Rand).
     */
    public static final class DistanceField {
        private final int width;
        private final int height;
        private final double cell;
        private final float[] dist;

        private DistanceField(int width, int height, double cell, float[] dist) {
            this.width = width;
            this.height = height;
            this.cell = cell;
            this.dist = dist;
        }

        /**
         * Liefert die Rasterbreite.
         *
         * @return Zellen in X
         */
        public int width() {
            return width;
        }

        /**
         * Liefert die Rasterhöhe.
         *
         * @return Zellen in Y
         */
        public int height() {
            return height;
        }

        /**
         * Liefert den Abstand an einer Zelle.
         *
         * @param cx Zellspalte
         * @param cy Zellzeile
         * @return vorzeichenbehafteter Abstand in Weltmaßen (negativ im Occluder)
         */
        public float cellDistance(int cx, int cy) {
            return dist[cy * width + cx];
        }

        /**
         * Tastet das Feld bilinear ab; außerhalb des Rasters wird geklemmt.
         *
         * @param x Weltposition X
         * @param y Weltposition Y
         * @return vorzeichenbehafteter Abstand zum nächsten Occluder-Rand
         */
        public double distance(double x, double y) {
            double fx = Math.clamp(x / cell - 0.5, 0, width - 1);
            double fy = Math.clamp(y / cell - 0.5, 0, height - 1);
            int x0 = (int) fx;
            int y0 = (int) fy;
            int x1 = Math.min(x0 + 1, width - 1);
            int y1 = Math.min(y0 + 1, height - 1);
            double tx = fx - x0;
            double ty = fy - y0;
            double top = dist[y0 * width + x0] * (1 - tx) + dist[y0 * width + x1] * tx;
            double bottom = dist[y1 * width + x0] * (1 - tx) + dist[y1 * width + x1] * tx;
            return top * (1 - ty) + bottom * ty;
        }
    }

    private final List<double[]> occluders = new ArrayList<>();

    /** Erzeugt einen leeren Schattenwerfer. */
    public ShadowCaster2D() {
    }

    /**
     * Fügt einen konvexen Occluder hinzu.
     *
     * @param xy Eckpunkte als {@code x0,y0,x1,y1,...} (beliebige Windungsrichtung, mindestens 3 Ecken)
     * @return dieser Schattenwerfer
     * @throws IllegalArgumentException bei weniger als 3 Ecken oder nichtkonvexem Polygon
     */
    public ShadowCaster2D addOccluder(double... xy) {
        int n = xy.length / 2;
        if (xy.length % 2 != 0 || n < 3) {
            throw new IllegalArgumentException("Occluder braucht mindestens 3 Ecken");
        }
        double sign = 0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            int k = (i + 2) % n;
            double cross = (xy[2 * j] - xy[2 * i]) * (xy[2 * k + 1] - xy[2 * j + 1])
                    - (xy[2 * j + 1] - xy[2 * i + 1]) * (xy[2 * k] - xy[2 * j]);
            if (Math.abs(cross) > 1e-12) {
                if (sign != 0 && Math.signum(cross) != sign) {
                    throw new IllegalArgumentException("Occluder ist nicht konvex");
                }
                sign = Math.signum(cross);
            }
        }
        occluders.add(xy.clone());
        return this;
    }

    /**
     * Liefert die Anzahl der Occluder.
     *
     * @return Anzahl
     */
    public int occluderCount() {
        return occluders.size();
    }

    /**
     * Liefert den Winkel der Penumbra, den ein Occluder-Silhouettenpunkt aufspannt.
     *
     * @param light Licht
     * @param vx    Silhouettenpunkt X
     * @param vy    Silhouettenpunkt Y
     * @return Öffnungswinkel in Radiant ({@code 2·atan(R/d)} bzw. {@code 2ρ})
     */
    public static double penumbraAngle(Light light, double vx, double vy) {
        if (light.directional()) {
            return 2 * light.radius();
        }
        return 2 * Math.atan2(light.radius(), Math.hypot(light.x() - vx, light.y() - vy));
    }

    /** Anteil der Einheitsscheibe mit {@code x < t} (Kreissegment). */
    static double discFractionBelow(double t) {
        double c = Math.clamp(t, -1.0, 1.0);
        return 0.5 + (c * Math.sqrt(1 - c * c) + Math.asin(c)) / Math.PI;
    }

    /**
     * Berechnet die analytische Sichtbarkeit des Lichts am Empfängerpunkt.
     *
     * @param light Licht
     * @param qx    Empfänger X
     * @param qy    Empfänger Y
     * @return Sichtbarkeit {@code 0..1}; im Inneren eines Occluders {@code 0}
     */
    public double visibility(Light light, double qx, double qy) {
        double ux;
        double uy;
        double depth;
        double scale;
        if (light.directional()) {
            ux = light.x();
            uy = light.y();
            depth = Double.POSITIVE_INFINITY;
            scale = light.radius() > 0 ? 1.0 / Math.tan(light.radius()) : Double.POSITIVE_INFINITY;
        } else {
            double dx = light.x() - qx;
            double dy = light.y() - qy;
            depth = Math.hypot(dx, dy);
            if (depth <= light.radius()) {
                return 1.0;
            }
            ux = dx / depth;
            uy = dy / depth;
            scale = light.radius() > 0 ? depth / light.radius() : Double.POSITIVE_INFINITY;
        }
        List<double[]> intervals = new ArrayList<>();
        for (double[] poly : occluders) {
            if (contains(poly, qx, qy)) {
                return 0.0;
            }
            double[] clipped = clipToSlab(poly, qx, qy, ux, uy, depth);
            if (clipped.length < 4) {
                continue;
            }
            double lo = Double.POSITIVE_INFINITY;
            double hi = Double.NEGATIVE_INFINITY;
            for (int i = 0; i < clipped.length; i += 2) {
                double vx = clipped[i] - qx;
                double vy = clipped[i + 1] - qy;
                double phi = Math.atan2(ux * vy - uy * vx, ux * vx + uy * vy);
                lo = Math.min(lo, phi);
                hi = Math.max(hi, phi);
            }
            intervals.add(new double[]{toT(lo, scale), toT(hi, scale)});
        }
        return 1.0 - unionOccludedFraction(intervals);
    }

    private static double toT(double phi, double scale) {
        if (Double.isInfinite(scale)) {
            return phi > 0 ? 1.0 : phi < 0 ? -1.0 : 0.0;
        }
        return Math.clamp(scale * Math.tan(phi), -1.0, 1.0);
    }

    private static double unionOccludedFraction(List<double[]> intervals) {
        if (intervals.isEmpty()) {
            return 0.0;
        }
        intervals.sort((a, b) -> Double.compare(a[0], b[0]));
        double total = 0;
        double curLo = intervals.get(0)[0];
        double curHi = intervals.get(0)[1];
        for (int i = 1; i < intervals.size(); i++) {
            double[] iv = intervals.get(i);
            if (iv[0] <= curHi) {
                curHi = Math.max(curHi, iv[1]);
            } else {
                total += discFractionBelow(curHi) - discFractionBelow(curLo);
                curLo = iv[0];
                curHi = iv[1];
            }
        }
        total += discFractionBelow(curHi) - discFractionBelow(curLo);
        return Math.clamp(total, 0.0, 1.0);
    }

    /** Punkt-in-konvexem-Polygon (Randpunkte zählen als außen). */
    private static boolean contains(double[] poly, double px, double py) {
        int n = poly.length / 2;
        double sign = 0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double cross = (poly[2 * j] - poly[2 * i]) * (py - poly[2 * i + 1])
                    - (poly[2 * j + 1] - poly[2 * i + 1]) * (px - poly[2 * i]);
            if (Math.abs(cross) < 1e-12) {
                return false;
            }
            if (sign == 0) {
                sign = Math.signum(cross);
            } else if (Math.signum(cross) != sign) {
                return false;
            }
        }
        return true;
    }

    /** Schneidet das Polygon auf {@code eps ≤ (x−q)·u ≤ depth} zu (Sutherland-Hodgman). */
    private static double[] clipToSlab(double[] poly, double qx, double qy, double ux, double uy, double depth) {
        double[] cur = clipHalf(poly, qx, qy, ux, uy, 1e-9, true);
        if (!Double.isInfinite(depth) && cur.length >= 4) {
            cur = clipHalf(cur, qx, qy, ux, uy, depth, false);
        }
        return cur;
    }

    private static double[] clipHalf(double[] poly, double qx, double qy, double ux, double uy, double limit,
                                     boolean keepAbove) {
        int n = poly.length / 2;
        double[] out = new double[poly.length * 2 + 4];
        int count = 0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double ai = ((poly[2 * i] - qx) * ux + (poly[2 * i + 1] - qy) * uy - limit) * (keepAbove ? 1 : -1);
            double aj = ((poly[2 * j] - qx) * ux + (poly[2 * j + 1] - qy) * uy - limit) * (keepAbove ? 1 : -1);
            if (ai >= 0) {
                out[count++] = poly[2 * i];
                out[count++] = poly[2 * i + 1];
            }
            if ((ai >= 0) != (aj >= 0)) {
                double s = ai / (ai - aj);
                out[count++] = poly[2 * i] + s * (poly[2 * j] - poly[2 * i]);
                out[count++] = poly[2 * i + 1] + s * (poly[2 * j + 1] - poly[2 * i + 1]);
            }
        }
        return Arrays.copyOf(out, count);
    }

    /**
     * Rasterisiert die Occluder und erzeugt per Jump-Flooding (JFA + 1) ein vorzeichenbehaftetes Distanzfeld
     * (positiv außerhalb, negativ im Occluder; die Grenze liegt zwischen belegten und freien Zellmittelpunkten).
     *
     * @param width  Zellen in X
     * @param height Zellen in Y
     * @param cell   Zellgröße in Weltmaßen
     * @return Distanzfeld
     */
    public DistanceField buildDistanceField(int width, int height, double cell) {
        int n = width * height;
        boolean[] solid = new boolean[n];
        boolean[] empty = new boolean[n];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                for (double[] poly : occluders) {
                    if (containsInclusive(poly, (x + 0.5) * cell, (y + 0.5) * cell)) {
                        solid[y * width + x] = true;
                        break;
                    }
                }
                empty[y * width + x] = !solid[y * width + x];
            }
        }
        float[] toSolid = jumpFlood(solid, width, height);
        float[] toEmpty = jumpFlood(empty, width, height);
        float[] dist = new float[n];
        for (int i = 0; i < n; i++) {
            dist[i] = solid[i] ? (float) (-(toEmpty[i] - 0.5) * cell) : (float) ((toSolid[i] - 0.5) * cell);
        }
        return new DistanceField(width, height, cell, dist);
    }

    /** Jump Flooding (Schrittweiten {@code N/2 … 1} plus ein Schritt 1): Abstand in Zellen zum nächsten Seed. */
    private static float[] jumpFlood(boolean[] seeds, int width, int height) {
        int n = width * height;
        int[] seed = new int[n];
        for (int i = 0; i < n; i++) {
            seed[i] = seeds[i] ? i : -1;
        }
        int[] next = new int[n];
        int[] steps = new int[40];
        int count = 0;
        for (int s = Integer.highestOneBit(Math.max(width, height)); s >= 1; s >>= 1) {
            steps[count++] = s;
        }
        steps[count++] = 1;
        for (int si = 0; si < count; si++) {
            int step = steps[si];
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int idx = y * width + x;
                    int best = seed[idx];
                    double bestD = best < 0 ? Double.MAX_VALUE : sq(best % width - x, best / width - y);
                    for (int oy = -1; oy <= 1; oy++) {
                        for (int ox = -1; ox <= 1; ox++) {
                            int nx = x + ox * step;
                            int ny = y + oy * step;
                            if (nx < 0 || ny < 0 || nx >= width || ny >= height) {
                                continue;
                            }
                            int cand = seed[ny * width + nx];
                            if (cand < 0) {
                                continue;
                            }
                            double d = sq(cand % width - x, cand / width - y);
                            if (d < bestD) {
                                bestD = d;
                                best = cand;
                            }
                        }
                    }
                    next[idx] = best;
                }
            }
            System.arraycopy(next, 0, seed, 0, n);
        }
        float[] dist = new float[n];
        for (int i = 0; i < n; i++) {
            dist[i] = seed[i] < 0 ? 1e6f
                    : (float) Math.sqrt(sq(seed[i] % width - i % width, seed[i] / width - i / width));
        }
        return dist;
    }

    private static double sq(int dx, int dy) {
        return (double) dx * dx + (double) dy * dy;
    }

    private static boolean containsInclusive(double[] poly, double px, double py) {
        int n = poly.length / 2;
        double sign = 0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            double cross = (poly[2 * j] - poly[2 * i]) * (py - poly[2 * i + 1])
                    - (poly[2 * j + 1] - poly[2 * i + 1]) * (px - poly[2 * i]);
            if (cross != 0) {
                if (sign == 0) {
                    sign = Math.signum(cross);
                } else if (Math.signum(cross) != sign) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Berechnet die Sichtbarkeit per Sphere-Tracing im vorzeichenbehafteten Distanzfeld. Je Probe geht der
     * Kreissegment-Anteil {@code F(k·d/t)} der Lichtscheibe ein ({@code d} = Randabstand, {@code t} = Strahllänge
     * vom Empfänger, {@code k = 1/tan(Halbwinkel des Lichts)}); das Minimum über den Strahl ist die Sichtbarkeit.
     *
     * @param field    Distanzfeld aus {@link #buildDistanceField}
     * @param light    Licht
     * @param qx       Empfänger X
     * @param qy       Empfänger Y
     * @param maxSteps maximale Schrittzahl (Iterationsgrenze)
     * @return Sichtbarkeit {@code 0..1}
     */
    public double raymarchedVisibility(DistanceField field, Light light, double qx, double qy, int maxSteps) {
        double ux;
        double uy;
        double limit;
        double k;
        if (light.directional()) {
            ux = light.x();
            uy = light.y();
            limit = field.width() * field.cell * 2;
            k = light.radius() > 0 ? 1.0 / Math.tan(light.radius()) : 1e9;
        } else {
            double dx = light.x() - qx;
            double dy = light.y() - qy;
            double d = Math.hypot(dx, dy);
            if (d <= light.radius()) {
                return 1.0;
            }
            ux = dx / d;
            uy = dy / d;
            limit = d;
            k = light.radius() > 0 ? d / light.radius() : 1e9;
        }
        double res = 1.0;
        double t = field.cell;
        for (int i = 0; i < maxSteps && t < limit && res > 0.0; i++) {
            double h = field.distance(qx + ux * t, qy + uy * t);
            res = Math.min(res, discFractionBelow(k * h / t));
            t += Math.max(Math.abs(h), field.cell * 0.5);
        }
        return Math.clamp(res, 0.0, 1.0);
    }
}

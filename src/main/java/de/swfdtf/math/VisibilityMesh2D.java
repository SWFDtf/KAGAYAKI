package de.swfdtf.math;

import java.util.Arrays;

/**
 * Sichtbarkeitspolygon (Fächer) aus einer Lichtquelle und Liniensegment-Wänden ({@code #1534}).
 *
 * <p>Für jeden Endpunkt wird je ein Strahl knapp davor und knapp dahinter sowie der Strahl genau auf den
 * Endpunkt geschossen. Jeder Strahl liefert den nächsten Schnitt mit den Wänden. Die Schnittpunkte liegen
 * winkelsortiert vor und bilden den Sichtbarkeitsfächer. Spitze Mauerecken werden dadurch exakt getroffen, ohne
 * Rasterabtastung und ohne Zittern.</p>
 *
 * <p>Hinweis zur Laufzeit: Der Strahlschuss je Winkel ist linear in der Wandzahl, daher ist die Gesamtlaufzeit
 * {@code O(N²)} mit {@code N} Wänden, nicht {@code O(N log N)}. Eine balancierte Sweep-Struktur ist noch offen.</p>
 */
public final class VisibilityMesh2D {

    private static final double ANGLE_EPSILON = 1e-7;
    private static final double SEGMENT_TOLERANCE = 1e-12;

    private VisibilityMesh2D() {
    }

    /**
     * Berechnet den Sichtbarkeitsfächer.
     *
     * @param ox    x-Koordinate der Lichtquelle
     * @param oy    y-Koordinate der Lichtquelle
     * @param walls Wände als {@code [x1, y1, x2, y2, …]}, je vier Werte pro Segment
     * @return Fächerecken als {@code [x, y, …]} in aufsteigender Winkelreihenfolge; leer, wenn keine Wand existiert
     * @throws IllegalArgumentException bei unvollständigen Segmentwerten
     */
    public static double[] compute(double ox, double oy, double[] walls) {
        if (walls.length % 4 != 0) {
            throw new IllegalArgumentException("Wandwerte müssen Vielfache von vier sein");
        }
        int segments = walls.length / 4;
        if (segments == 0) {
            return new double[0];
        }
        double[] angles = new double[segments * 6];
        int ai = 0;
        for (int i = 0; i < segments * 4; i += 2) {
            double a = Math.atan2(walls[i + 1] - oy, walls[i] - ox);
            angles[ai++] = a - ANGLE_EPSILON;
            angles[ai++] = a;
            angles[ai++] = a + ANGLE_EPSILON;
        }
        Arrays.sort(angles, 0, ai);
        double[] out = new double[2 * ai];
        int count = 0;
        for (int k = 0; k < ai; k++) {
            if (k > 0 && angles[k] == angles[k - 1]) {
                continue;
            }
            double t = nearestHit(ox, oy, Math.cos(angles[k]), Math.sin(angles[k]), walls);
            if (Double.isFinite(t)) {
                out[2 * count] = ox + t * Math.cos(angles[k]);
                out[2 * count + 1] = oy + t * Math.sin(angles[k]);
                count++;
            }
        }
        return Arrays.copyOf(out, 2 * count);
    }

    /**
     * Liefert den Abstand zum nächsten Wandschnitt entlang eines Strahls.
     *
     * @param ox     Startpunkt x
     * @param oy     Startpunkt y
     * @param dx     Richtung x (Einheitsvektor)
     * @param dy     Richtung y (Einheitsvektor)
     * @param walls  Wände als {@code [x1, y1, x2, y2, …]}
     * @return Parameter {@code t ≥ 0} mit {@code O + t·d} am nächsten Schnitt, sonst {@link Double#POSITIVE_INFINITY}
     */
    static double nearestHit(double ox, double oy, double dx, double dy, double[] walls) {
        double best = Double.POSITIVE_INFINITY;
        for (int i = 0; i < walls.length; i += 4) {
            double ex = walls[i + 2] - walls[i];
            double ey = walls[i + 3] - walls[i + 1];
            double denom = cross(dx, dy, ex, ey);
            if (Math.abs(denom) < SEGMENT_TOLERANCE) {
                continue;
            }
            double rx = walls[i] - ox;
            double ry = walls[i + 1] - oy;
            double t = cross(rx, ry, ex, ey) / denom;
            double s = cross(rx, ry, dx, dy) / denom;
            if (t >= 0 && s >= -SEGMENT_TOLERANCE && s <= 1 + SEGMENT_TOLERANCE && t < best) {
                best = t;
            }
        }
        return best;
    }

    private static double cross(double ax, double ay, double bx, double by) {
        return ax * by - ay * bx;
    }
}

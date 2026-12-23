package de.swfdtf.math;

/**
 * Culling rotierter und skalierter 2D-Sprites gegen ein achsenparalleles Kamera-Rechteck per
 * Separating-Axis-Theorem ({@code #1555}).
 *
 * <p>Ein Körper gilt als getrennt (und wird verworfen), wenn es eine Achse gibt, auf der die Projektionen
 * echt disjunkt sind. Berührung zählt als Überlappung, damit das Culling nie ein sichtbares Sprite verwirft.
 * Die Achsen sind die beiden Rechteckachsen und die Kantennormalen des Polygons. Polygone müssen konvex sein
 * und mindestens drei Ecken haben; nicht konvexe Eingaben liefert der Aufrufer vorher über
 * {@link ConvexHull2D} als konvexe Hülle.</p>
 */
public final class ObbCuller2D {

    private ObbCuller2D() {
    }

    /**
     * Prüft, ob ein konvexes Polygon das Kamera-Rechteck überlappt oder berührt.
     *
     * @param xy     Eckpunkte als {@code [x0, y0, x1, y1, …]}, konvex, mindestens drei Ecken
     * @param count  Anzahl der Ecken
     * @param viewX0 linke Kante des Kamera-Rechtecks
     * @param viewY0 untere Kante des Kamera-Rechtecks
     * @param viewX1 rechte Kante des Kamera-Rechtecks (größer als {@code viewX0})
     * @param viewY1 obere Kante des Kamera-Rechtecks (größer als {@code viewY0})
     * @return {@code true}, wenn das Polygon sicher außerhalb liegt und verworfen werden darf
     * @throws IllegalArgumentException bei weniger als drei Ecken oder ungültigem Rechteck
     */
    public static boolean isCulled(double[] xy, int count, double viewX0, double viewY0,
                                   double viewX1, double viewY1) {
        if (count < 3 || xy.length < 2 * count) {
            throw new IllegalArgumentException("Polygon braucht mindestens drei Ecken");
        }
        if (!(viewX1 > viewX0) || !(viewY1 > viewY0)) {
            throw new IllegalArgumentException("Kamera-Rechteck ist leer oder ungültig");
        }
        if (separatedOnAxis(xy, count, 1, 0, viewX0, viewX1)
                || separatedOnAxis(xy, count, 0, 1, viewY0, viewY1)) {
            return true;
        }
        double[] rect = {viewX0, viewY0, viewX1, viewY0, viewX1, viewY1, viewX0, viewY1};
        for (int i = 0; i < count; i++) {
            int j = (i + 1) % count;
            double nx = -(xy[2 * j + 1] - xy[2 * i + 1]);
            double ny = xy[2 * j] - xy[2 * i];
            if (nx == 0 && ny == 0) {
                continue;
            }
            if (projectionsDisjoint(xy, count, rect, 4, nx, ny)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Prüft ein orientiertes Rechteck (Sprite) gegen das Kamera-Rechteck.
     *
     * @param cx     Mittelpunkt x
     * @param cy     Mittelpunkt y
     * @param halfW  halbe Breite in Sprite-Achse (nicht negativ)
     * @param halfH  halbe Höhe in Sprite-Achse (nicht negativ)
     * @param angle  Rotation in Radiant
     * @param viewX0 linke Kante des Kamera-Rechtecks
     * @param viewY0 untere Kante des Kamera-Rechtecks
     * @param viewX1 rechte Kante des Kamera-Rechtecks
     * @param viewY1 obere Kante des Kamera-Rechtecks
     * @return {@code true}, wenn das Sprite sicher außerhalb liegt
     * @throws IllegalArgumentException bei negativen Halbmaßen
     */
    public static boolean isObbCulled(double cx, double cy, double halfW, double halfH, double angle,
                                      double viewX0, double viewY0, double viewX1, double viewY1) {
        if (halfW < 0 || halfH < 0) {
            throw new IllegalArgumentException("Halbmaße dürfen nicht negativ sein");
        }
        double c = Math.cos(angle);
        double s = Math.sin(angle);
        double[] corners = {
            -halfW, -halfH, halfW, -halfH, halfW, halfH, -halfW, halfH
        };
        for (int i = 0; i < 4; i++) {
            double x = corners[2 * i];
            double y = corners[2 * i + 1];
            corners[2 * i] = cx + x * c - y * s;
            corners[2 * i + 1] = cy + x * s + y * c;
        }
        return isCulled(corners, 4, viewX0, viewY0, viewX1, viewY1);
    }

    private static boolean separatedOnAxis(double[] xy, int count, int axisX, int axisY, double lo, double hi) {
        double min = Double.POSITIVE_INFINITY;
        double max = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < count; i++) {
            double p = xy[2 * i] * axisX + xy[2 * i + 1] * axisY;
            min = Math.min(min, p);
            max = Math.max(max, p);
        }
        return max < lo || min > hi;
    }

    private static boolean projectionsDisjoint(double[] a, int na, double[] b, int nb, double nx, double ny) {
        double aMin = Double.POSITIVE_INFINITY;
        double aMax = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < na; i++) {
            double p = a[2 * i] * nx + a[2 * i + 1] * ny;
            aMin = Math.min(aMin, p);
            aMax = Math.max(aMax, p);
        }
        double bMin = Double.POSITIVE_INFINITY;
        double bMax = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < nb; i++) {
            double p = b[2 * i] * nx + b[2 * i + 1] * ny;
            bMin = Math.min(bMin, p);
            bMax = Math.max(bMax, p);
        }
        return aMax < bMin || bMax < aMin;
    }
}

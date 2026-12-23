package de.swfdtf.math;

import java.util.ArrayList;
import java.util.List;

/**
 * Ruppert-Verfeinerung einer Delaunay-Triangulierung eines einfachen 2D-Polygons ({@code #1583}).
 *
 * <p>Ablauf: Bowyer-Watson-Delaunay über den Polygonecken; Randsegmente, deren Durchmesserkreis einen anderen
 * Punkt enthält, werden halbiert. Danach werden Dreiecke mit Mindestwinkel unter dem Ziel durch ihren
 * Umkreismittelpunkt verfeinert, oder durch Halbierung eines Randsegments, falls der Mittelpunkt ein Segment
 * umschließt. Nur Dreiecke, deren Schwerpunkt im Polygon liegt, werden ausgegeben.</p>
 *
 * <p>Garantie: Ruppert liefert den Zielwinkel nur, wenn alle Innenwinkel der Eingabe mindestens 60 Grad betragen.
 * Spitzere Eingaben (etwa Alpha-Konturen mit scharfen Ecken) erfüllen das Ziel nicht zwingend; die Verfeinerung
 * bricht dann nach {@code maxInsertions} Einfügungen ab. Konturen mit flachem Winkelverlauf funktionieren.</p>
 *
 * <p>Laufzeit: Die Einfügung prüft alle Dreiecke, daher insgesamt quadratisch in der Punktzahl.</p>
 */
public final class ConstrainedDelaunay2D {

    /**
     * Ergebnis: Punkte und Dreiecke als Indexdreiergruppen in die Punktliste.
     *
     * @param points    Punkte als {@code [x0, y0, …]}
     * @param triangles Dreiecke als Indextripel in {@code points}
     */
    public record Mesh(double[] points, int[] triangles) {
    }

    private static final double EPS = 1e-12;
    private static final int SUPER_COUNT = 3;

    private final List<double[]> pts = new ArrayList<>();
    private final List<int[]> tris = new ArrayList<>();
    private final List<int[]> segs = new ArrayList<>();
    private double[] polygon;

    private ConstrainedDelaunay2D() {
    }

    /**
     * Triangularisiert und verfeinert ein einfaches Polygon.
     *
     * @param polygonXY     Polygonecken als {@code [x0, y0, …]} in geschlossener Reihenfolge, mindestens drei
     * @param minAngleDeg   Zielmindestwinkel in Grad, {@code 0 … 34}
     * @param maxInsertions Obergrenze für Einfügungen während der Verfeinerung
     * @return Punkte und Dreiecke innerhalb des Polygons
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public static Mesh triangulate(double[] polygonXY, double minAngleDeg, int maxInsertions) {
        if (polygonXY.length < 6 || polygonXY.length % 2 != 0) {
            throw new IllegalArgumentException("Polygon braucht mindestens drei Ecken");
        }
        if (!(minAngleDeg >= 0 && minAngleDeg <= 34)) {
            throw new IllegalArgumentException("Zielwinkel muss in [0, 34] Grad liegen");
        }
        ConstrainedDelaunay2D d = new ConstrainedDelaunay2D();
        d.polygon = polygonXY.clone();
        d.run(Math.toRadians(minAngleDeg), maxInsertions);
        return d.output();
    }

    private void run(double minAngle, int maxInsertions) {
        int n = polygon.length / 2;
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < n; i++) {
            minX = Math.min(minX, polygon[2 * i]);
            minY = Math.min(minY, polygon[2 * i + 1]);
            maxX = Math.max(maxX, polygon[2 * i]);
            maxY = Math.max(maxY, polygon[2 * i + 1]);
        }
        double span = Math.max(maxX - minX, maxY - minY) * 100 + 1;
        double cx = (minX + maxX) / 2;
        double cy = (minY + maxY) / 2;
        pts.add(new double[] {cx - 2 * span, cy - span});
        pts.add(new double[] {cx + 2 * span, cy - span});
        pts.add(new double[] {cx, cy + 2 * span});
        tris.add(new int[] {0, 1, 2});
        for (int i = 0; i < n; i++) {
            insert(polygon[2 * i], polygon[2 * i + 1]);
            segs.add(new int[] {SUPER_COUNT + i, SUPER_COUNT + (i + 1) % n});
        }
        int insertions = 0;
        boolean changed = true;
        while (changed && insertions < maxInsertions) {
            changed = false;
            for (int s = 0; s < segs.size(); s++) {
                int p = encroacher(segs.get(s)[0], segs.get(s)[1]);
                if (p >= 0) {
                    splitSegment(s);
                    insertions++;
                    changed = true;
                    break;
                }
            }
        }
        while (insertions < maxInsertions) {
            int[] bad = findBadTriangle(minAngle);
            if (bad == null) {
                break;
            }
            double[] c = circumcenter(bad);
            int seg = encroachedSegment(c);
            if (seg >= 0) {
                splitSegment(seg);
            } else {
                insert(c[0], c[1]);
            }
            insertions++;
        }
    }

    private void splitSegment(int s) {
        int[] seg = segs.get(s);
        double[] a = pts.get(seg[0]);
        double[] b = pts.get(seg[1]);
        int mid = pts.size();
        insert((a[0] + b[0]) / 2, (a[1] + b[1]) / 2);
        segs.set(s, new int[] {seg[0], mid});
        segs.add(new int[] {mid, seg[1]});
    }

    private int encroachedSegment(double[] c) {
        for (int s = 0; s < segs.size(); s++) {
            int[] seg = segs.get(s);
            double[] a = pts.get(seg[0]);
            double[] b = pts.get(seg[1]);
            double mx = (a[0] + b[0]) / 2;
            double my = (a[1] + b[1]) / 2;
            double r2 = ((a[0] - b[0]) * (a[0] - b[0]) + (a[1] - b[1]) * (a[1] - b[1])) / 4;
            if ((c[0] - mx) * (c[0] - mx) + (c[1] - my) * (c[1] - my) < r2 - EPS) {
                return s;
            }
        }
        return -1;
    }

    private int encroacher(int a, int b) {
        double[] pa = pts.get(a);
        double[] pb = pts.get(b);
        double mx = (pa[0] + pb[0]) / 2;
        double my = (pa[1] + pb[1]) / 2;
        double r2 = ((pa[0] - pb[0]) * (pa[0] - pb[0]) + (pa[1] - pb[1]) * (pa[1] - pb[1])) / 4;
        for (int i = SUPER_COUNT; i < pts.size(); i++) {
            if (i == a || i == b) {
                continue;
            }
            double[] p = pts.get(i);
            if ((p[0] - mx) * (p[0] - mx) + (p[1] - my) * (p[1] - my) < r2 - EPS) {
                return i;
            }
        }
        return -1;
    }

    private int[] findBadTriangle(double minAngle) {
        for (int[] t : tris) {
            if (t[0] < SUPER_COUNT || t[1] < SUPER_COUNT || t[2] < SUPER_COUNT) {
                continue;
            }
            if (!insidePolygon(centroid(t))) {
                continue;
            }
            if (minAngleOf(t) < minAngle && Math.abs(signedArea(t)) > EPS) {
                return t;
            }
        }
        return null;
    }

    private void insert(double x, double y) {
        int p = pts.size();
        pts.add(new double[] {x, y});
        List<int[]> cavity = new ArrayList<>();
        for (int[] t : tris) {
            if (inCircumcircle(t, x, y)) {
                cavity.add(t);
            }
        }
        List<int[]> boundary = new ArrayList<>();
        for (int[] t : cavity) {
            for (int e = 0; e < 3; e++) {
                int a = t[e];
                int b = t[(e + 1) % 3];
                if (!sharedByOther(cavity, t, a, b)) {
                    boundary.add(new int[] {a, b});
                }
            }
        }
        tris.removeAll(cavity);
        for (int[] e : boundary) {
            tris.add(new int[] {e[0], e[1], p});
        }
    }

    private static boolean sharedByOther(List<int[]> cavity, int[] self, int a, int b) {
        for (int[] o : cavity) {
            if (o == self) {
                continue;
            }
            for (int e = 0; e < 3; e++) {
                int x = o[e];
                int y = o[(e + 1) % 3];
                if ((x == a && y == b) || (x == b && y == a)) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean inCircumcircle(int[] t, double x, double y) {
        double[] c = circumcenter(t);
        if (c == null) {
            return false;
        }
        double[] a = pts.get(t[0]);
        double r2 = (a[0] - c[0]) * (a[0] - c[0]) + (a[1] - c[1]) * (a[1] - c[1]);
        return (x - c[0]) * (x - c[0]) + (y - c[1]) * (y - c[1]) < r2 - EPS;
    }

    private double[] circumcenter(int[] t) {
        double[] a = pts.get(t[0]);
        double[] b = pts.get(t[1]);
        double[] c = pts.get(t[2]);
        double d = 2 * (a[0] * (b[1] - c[1]) + b[0] * (c[1] - a[1]) + c[0] * (a[1] - b[1]));
        if (Math.abs(d) < EPS) {
            return null;
        }
        double a2 = a[0] * a[0] + a[1] * a[1];
        double b2 = b[0] * b[0] + b[1] * b[1];
        double c2 = c[0] * c[0] + c[1] * c[1];
        double ux = (a2 * (b[1] - c[1]) + b2 * (c[1] - a[1]) + c2 * (a[1] - b[1])) / d;
        double uy = (a2 * (c[0] - b[0]) + b2 * (a[0] - c[0]) + c2 * (b[0] - a[0])) / d;
        return new double[] {ux, uy};
    }

    private double minAngleOf(int[] t) {
        double min = Double.POSITIVE_INFINITY;
        for (int e = 0; e < 3; e++) {
            double[] p = pts.get(t[e]);
            double[] q = pts.get(t[(e + 1) % 3]);
            double[] r = pts.get(t[(e + 2) % 3]);
            double ux = q[0] - p[0];
            double uy = q[1] - p[1];
            double vx = r[0] - p[0];
            double vy = r[1] - p[1];
            double cos = (ux * vx + uy * vy) / (Math.hypot(ux, uy) * Math.hypot(vx, vy) + EPS);
            min = Math.min(min, Math.acos(Math.max(-1, Math.min(1, cos))));
        }
        return min;
    }

    private double signedArea(int[] t) {
        double[] a = pts.get(t[0]);
        double[] b = pts.get(t[1]);
        double[] c = pts.get(t[2]);
        return 0.5 * ((b[0] - a[0]) * (c[1] - a[1]) - (c[0] - a[0]) * (b[1] - a[1]));
    }

    private double[] centroid(int[] t) {
        double[] a = pts.get(t[0]);
        double[] b = pts.get(t[1]);
        double[] c = pts.get(t[2]);
        return new double[] {(a[0] + b[0] + c[0]) / 3, (a[1] + b[1] + c[1]) / 3};
    }

    private boolean insidePolygon(double[] p) {
        int n = polygon.length / 2;
        boolean in = false;
        for (int i = 0, j = n - 1; i < n; j = i++) {
            double xi = polygon[2 * i];
            double yi = polygon[2 * i + 1];
            double xj = polygon[2 * j];
            double yj = polygon[2 * j + 1];
            if ((yi > p[1]) != (yj > p[1]) && p[0] < (xj - xi) * (p[1] - yi) / (yj - yi) + xi) {
                in = !in;
            }
        }
        return in;
    }

    private Mesh output() {
        double[] coords = new double[2 * (pts.size() - SUPER_COUNT)];
        for (int i = SUPER_COUNT; i < pts.size(); i++) {
            coords[2 * (i - SUPER_COUNT)] = pts.get(i)[0];
            coords[2 * (i - SUPER_COUNT) + 1] = pts.get(i)[1];
        }
        List<Integer> keep = new ArrayList<>();
        for (int[] t : tris) {
            if (t[0] < SUPER_COUNT || t[1] < SUPER_COUNT || t[2] < SUPER_COUNT) {
                continue;
            }
            if (insidePolygon(centroid(t))) {
                keep.add(t[0] - SUPER_COUNT);
                keep.add(t[1] - SUPER_COUNT);
                keep.add(t[2] - SUPER_COUNT);
            }
        }
        int[] out = new int[keep.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = keep.get(i);
        }
        return new Mesh(coords, out);
    }
}

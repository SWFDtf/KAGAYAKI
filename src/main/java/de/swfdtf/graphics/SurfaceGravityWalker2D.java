package de.swfdtf.graphics;

/**
 * Wandlauf auf der Außenkante eines konvexen Polygons mit rotierender Gravitation ({@code #1150}).
 *
 * <p>Die Figur bewegt sich über einen Bogenlängenparameter entlang des Umfangs; ihre Position liegt damit immer exakt
 * auf einer Kante. Der lokale Gravitationsvektor zeigt in die Oberfläche hinein (Gegenrichtung der Außennormalen).
 * An Ecken rotiert er innerhalb eines Übergangsfensters der Breite {@code cornerBlendLength} stetig vom Winkel der
 * einen Kante zum Winkel der nächsten Kante, sodass die Figur einen Klotz vollständig umlaufen kann.
 * Polygonpunkte müssen gegen den Uhrzeigersinn angegeben und konvex sein.
 */
public final class SurfaceGravityWalker2D {

    private final double[] vertices;
    private final double[] arcAt;
    private final double perimeter;
    private final double cornerBlend;
    private double arc;

    /**
     * Erzeugt einen Wandläufer auf einem konvexen Polygon.
     *
     * @param polygon Eckpunkte als {@code x0, y0, x1, y1, ...} gegen den Uhrzeigersinn, mindestens drei Ecken
     * @param cornerBlendLength Breite des Gravitations-Übergangs an jeder Ecke, positiv und kleiner als jede Kante
     * @param startArc Startposition als Bogenlänge entlang des Umfangs
     * @throws IllegalArgumentException bei ungültigem Polygon oder ungültiger Übergangsbreite
     */
    public SurfaceGravityWalker2D(double[] polygon, double cornerBlendLength, double startArc) {
        if (polygon.length < 6 || polygon.length % 2 != 0) {
            throw new IllegalArgumentException("Polygon braucht mindestens drei Ecken");
        }
        if (signedArea(polygon) <= 0.0) {
            throw new IllegalArgumentException("Polygon muss gegen den Uhrzeigersinn angegeben sein");
        }
        this.vertices = polygon.clone();
        int n = polygon.length / 2;
        this.arcAt = new double[n + 1];
        double minEdge = Double.POSITIVE_INFINITY;
        for (int k = 0; k < n; k++) {
            double edge = edgeLength(k);
            minEdge = Math.min(minEdge, edge);
            arcAt[k + 1] = arcAt[k] + edge;
        }
        if (cornerBlendLength <= 0.0 || cornerBlendLength >= minEdge) {
            throw new IllegalArgumentException("Übergangsbreite muss positiv und kleiner als jede Kante sein");
        }
        this.perimeter = arcAt[n];
        this.cornerBlend = cornerBlendLength;
        this.arc = wrap(startArc);
    }

    /**
     * Bewegt die Figur um eine Bogenlänge entlang des Umfangs; negative Werte laufen rückwärts.
     *
     * @param distance Bogenlänge
     */
    public void move(double distance) {
        arc = wrap(arc + distance);
    }

    /**
     * Liefert die aktuelle Position auf dem Umfang.
     *
     * @param out Ziel für {@code x, y}; wird neu angelegt, wenn null
     * @return Feld mit {@code x, y}
     */
    public double[] position(double[] out) {
        double[] p = out == null ? new double[2] : out;
        int e = edgeIndex(arc);
        double t = (arc - arcAt[e]) / edgeLength(e);
        int a = 2 * e;
        int b = 2 * ((e + 1) % (vertices.length / 2));
        p[0] = vertices[a] + t * (vertices[b] - vertices[a]);
        p[1] = vertices[a + 1] + t * (vertices[b + 1] - vertices[a + 1]);
        return p;
    }

    /**
     * Liefert den lokalen Gravitationsvektor als Einheitsvektor, der in die Oberfläche zeigt.
     *
     * @param out Ziel für {@code x, y}; wird neu angelegt, wenn null
     * @return Feld mit {@code x, y} des Einheitsvektors
     */
    public double[] gravity(double[] out) {
        double[] g = out == null ? new double[2] : out;
        double angle = surfaceAngleAt(arc) + Math.PI;
        g[0] = Math.cos(angle);
        g[1] = Math.sin(angle);
        return g;
    }

    /**
     * Liefert den Umfang des Polygons.
     *
     * @return Umfang
     */
    public double perimeter() {
        return perimeter;
    }

    /**
     * Liefert die aktuelle Bogenlänge.
     *
     * @return Bogenlänge in {@code [0, perimeter)}
     */
    public double arc() {
        return arc;
    }

    private double surfaceAngleAt(double s) {
        int n = vertices.length / 2;
        double half = cornerBlend / 2.0;
        for (int k = 0; k < n; k++) {
            double diff = signedWrap(s - arcAt[k]);
            if (Math.abs(diff) < half) {
                double before = edgeNormalAngle(Math.floorMod(k - 1, n));
                double after = edgeNormalAngle(k);
                double delta = angleDelta(before, after);
                double t = (diff + half) / cornerBlend;
                return before + delta * smoothstep(t);
            }
        }
        return edgeNormalAngle(edgeIndex(s));
    }

    private int edgeIndex(double s) {
        int n = vertices.length / 2;
        for (int k = 0; k < n; k++) {
            if (s < arcAt[k + 1]) {
                return k;
            }
        }
        return n - 1;
    }

    private double edgeLength(int k) {
        int n = vertices.length / 2;
        int a = 2 * k;
        int b = 2 * ((k + 1) % n);
        return Math.hypot(vertices[b] - vertices[a], vertices[b + 1] - vertices[a + 1]);
    }

    private double edgeNormalAngle(int k) {
        int n = vertices.length / 2;
        int a = 2 * k;
        int b = 2 * ((k + 1) % n);
        double dx = vertices[b] - vertices[a];
        double dy = vertices[b + 1] - vertices[a + 1];
        return Math.atan2(-dx, dy);
    }

    private double wrap(double s) {
        double w = s % perimeter;
        return w < 0.0 ? w + perimeter : w;
    }

    private double signedWrap(double d) {
        double w = d - perimeter * Math.rint(d / perimeter);
        return w;
    }

    private static double angleDelta(double from, double to) {
        double d = to - from;
        while (d > Math.PI) {
            d -= 2.0 * Math.PI;
        }
        while (d <= -Math.PI) {
            d += 2.0 * Math.PI;
        }
        return d;
    }

    private static double smoothstep(double t) {
        double c = Math.min(1.0, Math.max(0.0, t));
        return c * c * (3.0 - 2.0 * c);
    }

    private static double signedArea(double[] p) {
        int n = p.length / 2;
        double area = 0.0;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            area += p[2 * i] * p[2 * j + 1] - p[2 * j] * p[2 * i + 1];
        }
        return area / 2.0;
    }
}

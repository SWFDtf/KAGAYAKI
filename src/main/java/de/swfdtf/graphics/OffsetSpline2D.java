package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Parallele Offset-Kurven zu dicht abgetasteten Splines mit Entfernung von Spitzen und Schleifen ({@code #1134}).
 *
 * <p>Konvexe Ecken werden rund verbunden. Selbstschnitte des Roh-Offsets werden aufgetrennt und alle Teilstücke
 * verworfen, die näher als {@code |d|} an der Mittellinie liegen. Positives {@code d} liegt links der
 * Durchlaufrichtung im mathematischen Koordinatensystem; geschlossene Schleifen werden vorher gegen den
 * Uhrzeigersinn orientiert, sodass dort positives {@code d} nach innen zeigt.</p>
 */
public final class OffsetSpline2D {

    private static final double ARC_STEP = Math.toRadians(2.0);
    private static final double SNAP = 1.0e-7;

    private OffsetSpline2D() {
    }

    /**
     * Normalisiert eine geschlossene Schleife: ohne doppelte Punkte, gegen den Uhrzeigersinn.
     *
     * @param loop Koordinaten {@code x0, y0, …}
     * @return Punkte als {@code {x, y}} ohne wiederholten Schlusspunkt
     */
    public static List<double[]> normalizeLoop(double[] loop) {
        List<double[]> pts = dedupe(loop);
        if (pts.size() > 1 && same(pts.get(0), pts.get(pts.size() - 1))) {
            pts.remove(pts.size() - 1);
        }
        double area = 0.0;
        for (int i = 0; i < pts.size(); i++) {
            double[] a = pts.get(i);
            double[] b = pts.get((i + 1) % pts.size());
            area += a[0] * b[1] - b[0] * a[1];
        }
        if (area < 0.0) {
            Collections.reverse(pts);
        }
        return pts;
    }

    /**
     * Berechnet die Parallelkurve.
     *
     * @param center Mittellinie {@code x0, y0, …}
     * @param d      vorzeichenbehafteter Normalabstand
     * @param closed {@code true} für eine geschlossene Schleife
     * @return zusammenhängende Streckenzüge; geschlossene enden auf ihrem Startpunkt
     */
    public static List<List<double[]>> offset(double[] center, double d, boolean closed) {
        List<double[]> line = closed ? normalizeLoop(center) : dedupe(center);
        if (line.size() < 2 || d == 0.0) {
            throw new IllegalArgumentException("mindestens zwei Punkte und d != 0 nötig");
        }
        if (closed) {
            line.add(line.get(0));
        }
        return chain(clean(rawOffset(line, d, closed), line));
    }

    /**
     * Kleinster Abstand eines Punktes zu einem Streckenzug.
     *
     * @param p    Punkt {@code {x, y}}
     * @param line Streckenzug
     * @return Abstand
     */
    public static double distance(double[] p, List<double[]> line) {
        double best = Double.POSITIVE_INFINITY;
        for (int i = 0; i + 1 < line.size(); i++) {
            double[] a = line.get(i);
            double dx = line.get(i + 1)[0] - a[0];
            double dy = line.get(i + 1)[1] - a[1];
            double t = ((p[0] - a[0]) * dx + (p[1] - a[1]) * dy) / (dx * dx + dy * dy);
            t = Math.max(0.0, Math.min(1.0, t));
            best = Math.min(best, Math.hypot(p[0] - a[0] - t * dx, p[1] - a[1] - t * dy));
        }
        return best;
    }

    /** Teilstück des Roh-Offsets mit dem Mindestabstand, den es zur Mittellinie einhalten muss. */
    private record Edge(double[] a, double[] b, double limit) {
    }

    private static List<Edge> rawOffset(List<double[]> line, double d, boolean closed) {
        double abs = Math.abs(d);
        double eps = 1.0e-9 * Math.max(1.0, abs);
        double straight = abs - eps;
        // Sehnen der Rundungen liegen geringfügig innerhalb des Abstands.
        double round = abs * Math.cos(ARC_STEP / 2.0) - eps;
        List<Edge> raw = new ArrayList<>();
        int segments = line.size() - 1;
        for (int i = 0; i < segments; i++) {
            double[] a = line.get(i);
            double[] b = line.get(i + 1);
            double angle = Math.atan2(b[1] - a[1], b[0] - a[0]);
            raw.add(new Edge(shift(a, angle, d), shift(b, angle, d), straight));
            if (i + 1 < segments || closed) {
                double[] c = i + 1 < segments ? line.get(i + 2) : line.get(1);
                double turn = Math.IEEEremainder(Math.atan2(c[1] - b[1], c[0] - b[0]) - angle, 2.0 * Math.PI);
                // Nur konvexe Ecken werden verbunden; konkave schneiden sich selbst.
                if (turn * d < 0.0) {
                    int steps = Math.max(1, (int) Math.ceil(Math.abs(turn) / ARC_STEP));
                    for (int s = 0; s < steps; s++) {
                        raw.add(new Edge(shift(b, angle + turn * s / steps, d),
                                shift(b, angle + turn * (s + 1) / steps, d), round));
                    }
                }
            }
        }
        return raw;
    }

    private static double[] shift(double[] p, double angle, double d) {
        return new double[] {p[0] - Math.sin(angle) * d, p[1] + Math.cos(angle) * d};
    }

    private static List<double[][]> clean(List<Edge> raw, List<double[]> line) {
        List<double[][]> kept = new ArrayList<>();
        for (Edge edge : raw) {
            List<Double> cuts = new ArrayList<>(List.of(0.0, 1.0));
            for (Edge other : raw) {
                if (other != edge) {
                    double t = intersection(edge.a(), edge.b(), other.a(), other.b());
                    if (t > 0.0 && t < 1.0) {
                        cuts.add(t);
                    }
                }
            }
            cuts.sort(null);
            for (int c = 0; c + 1 < cuts.size(); c++) {
                double[] p = lerp(edge.a(), edge.b(), cuts.get(c));
                double[] q = lerp(edge.a(), edge.b(), cuts.get(c + 1));
                if (!same(p, q) && distance(lerp(p, q, 0.5), line) >= edge.limit()) {
                    kept.add(new double[][] {p, q});
                }
            }
        }
        return kept;
    }

    private static List<List<double[]>> chain(List<double[][]> pieces) {
        List<List<double[]>> out = new ArrayList<>();
        boolean[] used = new boolean[pieces.size()];
        for (int start = 0; start < pieces.size(); start++) {
            if (used[start]) {
                continue;
            }
            used[start] = true;
            List<double[]> path = new ArrayList<>(List.of(pieces.get(start)[0], pieces.get(start)[1]));
            boolean grown = true;
            while (grown) {
                grown = false;
                for (int i = 0; i < pieces.size(); i++) {
                    if (used[i]) {
                        continue;
                    }
                    if (same(path.get(path.size() - 1), pieces.get(i)[0])) {
                        path.add(pieces.get(i)[1]);
                    } else if (same(path.get(0), pieces.get(i)[1])) {
                        path.add(0, pieces.get(i)[0]);
                    } else {
                        continue;
                    }
                    used[i] = true;
                    grown = true;
                }
            }
            out.add(path);
        }
        return out;
    }

    /** Parameter auf {@code ab} des Schnitts mit {@code cd}, sonst {@code -1}. */
    private static double intersection(double[] a, double[] b, double[] c, double[] d) {
        double rx = b[0] - a[0];
        double ry = b[1] - a[1];
        double sx = d[0] - c[0];
        double sy = d[1] - c[1];
        double den = rx * sy - ry * sx;
        if (den == 0.0) {
            return -1.0;
        }
        double t = ((c[0] - a[0]) * sy - (c[1] - a[1]) * sx) / den;
        double u = ((c[0] - a[0]) * ry - (c[1] - a[1]) * rx) / den;
        return u >= 0.0 && u <= 1.0 ? t : -1.0;
    }

    private static double[] lerp(double[] a, double[] b, double t) {
        return new double[] {a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t};
    }

    private static boolean same(double[] a, double[] b) {
        return Math.abs(a[0] - b[0]) <= SNAP && Math.abs(a[1] - b[1]) <= SNAP;
    }

    private static List<double[]> dedupe(double[] coords) {
        List<double[]> out = new ArrayList<>();
        for (int i = 0; i + 1 < coords.length; i += 2) {
            double[] p = {coords[i], coords[i + 1]};
            if (out.isEmpty() || !same(out.get(out.size() - 1), p)) {
                out.add(p);
            }
        }
        return out;
    }
}

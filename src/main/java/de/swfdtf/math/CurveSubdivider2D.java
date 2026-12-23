package de.swfdtf.math;

/**
 * Verfeinerung geschlossener 2D-Polygone zu glatten Kurven nach dem Catmull-Clark-Schema ({@code #1535}).
 *
 * <p>Für Polygone entartet das Catmull-Clark-Schema zur Kurvenvariante, der uniformen kubischen B-Spline-Verfeinerung:
 * Eckpunkte werden zu {@code 1/8·p(i−1) + 3/4·p(i) + 1/8·p(i+1)}, neue Kantenmitten zu {@code 1/2·(p(i) + p(i+1))}.
 * Jeder neue Punkt ist eine Konvexkombination alter Punkte, daher bleibt die Form in der konvexen Hülle des
 * Kontrollpolygons. Die Verfeinerung verdoppelt die Eckenzahl je Stufe.</p>
 */
public final class CurveSubdivider2D {

    private static final int MAX_LEVELS = 10;

    private CurveSubdivider2D() {
    }

    /**
     * Verfeinert ein geschlossenes Polygon um die angegebene Zahl an Stufen.
     *
     * @param xy     Kontrollpunkte als {@code [x0, y0, x1, y1, …]}, mindestens drei Ecken
     * @param levels Anzahl der Stufen, {@code 0 … 10}
     * @return verfeinerte Punkte als {@code [x, y, …]} mit {@code 2^levels · n} Ecken
     * @throws IllegalArgumentException bei weniger als drei Ecken oder ungültiger Stufenzahl
     */
    public static double[] subdivide(double[] xy, int levels) {
        if (xy.length < 6 || xy.length % 2 != 0) {
            throw new IllegalArgumentException("Polygon braucht mindestens drei Ecken");
        }
        if (levels < 0 || levels > MAX_LEVELS) {
            throw new IllegalArgumentException("Stufen müssen in [0, " + MAX_LEVELS + "] liegen: " + levels);
        }
        double[] cur = xy.clone();
        for (int level = 0; level < levels; level++) {
            cur = step(cur);
        }
        return cur;
    }

    private static double[] step(double[] p) {
        int n = p.length / 2;
        double[] out = new double[4 * n];
        for (int i = 0; i < n; i++) {
            int prev = (i - 1 + n) % n;
            int next = (i + 1) % n;
            out[4 * i] = 0.125 * p[2 * prev] + 0.75 * p[2 * i] + 0.125 * p[2 * next];
            out[4 * i + 1] = 0.125 * p[2 * prev + 1] + 0.75 * p[2 * i + 1] + 0.125 * p[2 * next + 1];
            out[4 * i + 2] = 0.5 * (p[2 * i] + p[2 * next]);
            out[4 * i + 3] = 0.5 * (p[2 * i + 1] + p[2 * next + 1]);
        }
        return out;
    }
}

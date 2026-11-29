package de.swfdtf.ai;

/**
 * Array-basierter 2D-KD-Baum über Agentenpositionen für die ORCA-Nachbarschaftssuche ({@code #4427}). Aufbau
 * teilt jeweils die längere Achse der Bounding-Box in der Mitte (wie RVO2); Abfragen liefern die nächsten Nachbarn
 * innerhalb eines Radius aufsteigend nach Abstand. Nach dem ersten Aufbau allokationsfrei.
 */
public final class AgentKdTree {

    private static final int MAX_LEAF_SIZE = 10;

    private int[] order = new int[0];
    private int[] begin = new int[0];
    private int[] end = new int[0];
    private int[] left = new int[0];
    private int[] right = new int[0];
    private double[] minX = new double[0];
    private double[] maxX = new double[0];
    private double[] minY = new double[0];
    private double[] maxY = new double[0];
    private double[] px;
    private double[] py;
    private int nodeCount;

    /**
     * Erzeugt einen leeren Baum.
     */
    public AgentKdTree() {
    }

    /**
     * Baut den Baum neu auf.
     *
     * @param x     x-Koordinaten
     * @param y     y-Koordinaten
     * @param count Anzahl der Agenten
     */
    public void build(double[] x, double[] y, int count) {
        this.px = x;
        this.py = y;
        if (order.length < count) {
            order = new int[count];
            int nodes = Math.max(1, 2 * count);
            begin = new int[nodes];
            end = new int[nodes];
            left = new int[nodes];
            right = new int[nodes];
            minX = new double[nodes];
            maxX = new double[nodes];
            minY = new double[nodes];
            maxY = new double[nodes];
        }
        for (int i = 0; i < count; i++) {
            order[i] = i;
        }
        nodeCount = 0;
        if (count > 0) {
            buildRecursive(0, count);
        }
    }

    private int buildRecursive(int from, int to) {
        int node = nodeCount++;
        begin[node] = from;
        end[node] = to;
        double x0 = px[order[from]];
        double x1 = x0;
        double y0 = py[order[from]];
        double y1 = y0;
        for (int i = from + 1; i < to; i++) {
            double ax = px[order[i]];
            double ay = py[order[i]];
            x0 = Math.min(x0, ax);
            x1 = Math.max(x1, ax);
            y0 = Math.min(y0, ay);
            y1 = Math.max(y1, ay);
        }
        minX[node] = x0;
        maxX[node] = x1;
        minY[node] = y0;
        maxY[node] = y1;
        left[node] = -1;
        right[node] = -1;
        if (to - from > MAX_LEAF_SIZE) {
            boolean vertical = x1 - x0 > y1 - y0;
            double split = vertical ? 0.5 * (x0 + x1) : 0.5 * (y0 + y1);
            int l = from;
            int r = to;
            while (l < r) {
                while (l < r && (vertical ? px[order[l]] : py[order[l]]) < split) {
                    l++;
                }
                while (r > l && (vertical ? px[order[r - 1]] : py[order[r - 1]]) >= split) {
                    r--;
                }
                if (l < r) {
                    int t = order[l];
                    order[l] = order[r - 1];
                    order[r - 1] = t;
                    l++;
                    r--;
                }
            }
            if (l == from) {
                l++;
            } else if (l == to) {
                l--;
            }
            left[node] = buildRecursive(from, l);
            right[node] = buildRecursive(l, to);
        }
        return node;
    }

    /**
     * Sucht die nächsten Nachbarn eines Agenten.
     *
     * @param agent     Agentenindex (wird ausgelassen)
     * @param rangeSq   quadrierter Suchradius
     * @param max       maximale Anzahl Nachbarn
     * @param outIndex  Ausgabe Nachbarindizes (Länge &gt;= {@code max})
     * @param outDistSq Ausgabe quadrierte Abstände (Länge &gt;= {@code max})
     * @return Anzahl gefundener Nachbarn, aufsteigend nach Abstand sortiert
     */
    public int queryNeighbors(int agent, double rangeSq, int max, int[] outIndex, double[] outDistSq) {
        if (nodeCount == 0 || max <= 0) {
            return 0;
        }
        return query(0, agent, px[agent], py[agent], rangeSq, max, outIndex, outDistSq, 0);
    }

    private int query(int node, int agent, double ax, double ay, double rangeSq, int max, int[] idx, double[] dsq,
                      int count) {
        if (left[node] < 0) {
            for (int i = begin[node]; i < end[node]; i++) {
                int other = order[i];
                if (other == agent) {
                    continue;
                }
                double dx = px[other] - ax;
                double dy = py[other] - ay;
                double d = dx * dx + dy * dy;
                double limit = count == max ? dsq[max - 1] : rangeSq;
                if (d < limit) {
                    int pos = count < max ? count++ : max - 1;
                    while (pos > 0 && dsq[pos - 1] > d) {
                        idx[pos] = idx[pos - 1];
                        dsq[pos] = dsq[pos - 1];
                        pos--;
                    }
                    idx[pos] = other;
                    dsq[pos] = d;
                }
            }
            return count;
        }
        int l = left[node];
        int r = right[node];
        double distLeft = boxDistSq(l, ax, ay);
        double distRight = boxDistSq(r, ax, ay);
        int first = distLeft < distRight ? l : r;
        int second = first == l ? r : l;
        double firstDist = Math.min(distLeft, distRight);
        double secondDist = Math.max(distLeft, distRight);
        if (firstDist < (count == max ? dsq[max - 1] : rangeSq)) {
            count = query(first, agent, ax, ay, rangeSq, max, idx, dsq, count);
            if (secondDist < (count == max ? dsq[max - 1] : rangeSq)) {
                count = query(second, agent, ax, ay, rangeSq, max, idx, dsq, count);
            }
        }
        return count;
    }

    private double boxDistSq(int node, double ax, double ay) {
        double dx = Math.max(0.0, Math.max(minX[node] - ax, ax - maxX[node]));
        double dy = Math.max(0.0, Math.max(minY[node] - ay, ay - maxY[node]));
        return dx * dx + dy * dy;
    }
}

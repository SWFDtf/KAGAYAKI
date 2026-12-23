package de.swfdtf.graphics;

import de.swfdtf.graphics.GridPathfinder2D.GridCell;
import de.swfdtf.graphics.GridPathfinder2D.GridMap;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Any-Angle-Pfadsuche Theta* und Lazy-Theta* auf {@link GridMap}-Navigationsgittern ({@code #1139}). Sichtlinien
 * laufen zwischen Kachelmittelpunkten und dürfen Ecken blockierter Kacheln nicht schneiden.
 */
public final class ThetaStarPathfinder2D {

    private static final int[][] DIRECTIONS = {
        {0, -1}, {1, 0}, {0, 1}, {-1, 0}, {1, -1}, {1, 1}, {-1, 1}, {-1, -1}
    };

    private ThetaStarPathfinder2D() {
    }

    /**
     * Prüft die Sichtlinie zwischen zwei Kachelmittelpunkten (alle berührten Kacheln müssen frei sein).
     *
     * @param grid Gitter
     * @param a Start
     * @param b Ende
     * @return {@code true} bei freier Sicht
     */
    public static boolean lineOfSight(GridMap grid, GridCell a, GridCell b) {
        int x = a.x();
        int y = a.y();
        int nx = Math.abs(b.x() - x);
        int ny = Math.abs(b.y() - y);
        int sx = Integer.signum(b.x() - x);
        int sy = Integer.signum(b.y() - y);
        int ix = 0;
        int iy = 0;
        if (!grid.isWalkable(x, y)) {
            return false;
        }
        while (ix < nx || iy < ny) {
            long decision = (long) (1 + 2 * ix) * ny - (long) (1 + 2 * iy) * nx;
            if (decision == 0) {
                if (!grid.isWalkable(x + sx, y) || !grid.isWalkable(x, y + sy)) {
                    return false;
                }
                x += sx;
                y += sy;
                ix++;
                iy++;
            } else if (decision < 0) {
                x += sx;
                ix++;
            } else {
                y += sy;
                iy++;
            }
            if (!grid.isWalkable(x, y)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Sucht einen Pfad beliebiger Richtung.
     *
     * @param grid Gitter
     * @param start Start
     * @param goal Ziel
     * @param lazy {@code true} für Lazy-Theta* (Sichtprüfung erst beim Expandieren)
     * @return Knickpunkte einschließlich Start und Ziel, leer wenn unerreichbar
     */
    public static List<GridCell> findPath(GridMap grid, GridCell start, GridCell goal, boolean lazy) {
        if (!grid.isWalkable(start.x(), start.y()) || !grid.isWalkable(goal.x(), goal.y())) {
            return List.of();
        }
        int w = grid.getWidth();
        int n = w * grid.getHeight();
        double[] g = new double[n];
        int[] parent = new int[n];
        boolean[] closed = new boolean[n];
        Arrays.fill(g, Double.POSITIVE_INFINITY);
        int s = start.y() * w + start.x();
        int t = goal.y() * w + goal.x();
        g[s] = 0;
        parent[s] = s;
        PriorityQueue<double[]> open = new PriorityQueue<>((u, v) ->
                u[0] != v[0] ? Double.compare(u[0], v[0]) : Double.compare(u[1], v[1]));
        open.add(new double[] {dist(s, t, w), s});
        while (!open.isEmpty()) {
            int cur = (int) open.poll()[1];
            if (closed[cur]) {
                continue;
            }
            if (lazy && !lineOfSight(grid, cell(parent[cur], w), cell(cur, w))) {
                repair(grid, cur, w, g, parent, closed);
            }
            closed[cur] = true;
            if (cur == t) {
                List<GridCell> path = new ArrayList<>();
                for (int c = t; c != s; c = parent[c]) {
                    path.add(cell(c, w));
                }
                path.add(start);
                Collections.reverse(path);
                return path;
            }
            for (int[] d : DIRECTIONS) {
                int nx = cur % w + d[0];
                int ny = cur / w + d[1];
                if (!grid.isWalkable(nx, ny) || closed[ny * w + nx] || !stepAllowed(grid, cur, d, w)) {
                    continue;
                }
                int nb = ny * w + nx;
                int from = parent[cur];
                if (!lazy && !lineOfSight(grid, cell(from, w), cell(nb, w))) {
                    from = cur;
                }
                double cost = g[from] + dist(from, nb, w);
                if (cost < g[nb] - 1e-9) {
                    g[nb] = cost;
                    parent[nb] = from;
                    open.add(new double[] {cost + dist(nb, t, w), nb});
                }
            }
        }
        return List.of();
    }

    private static void repair(GridMap grid, int cur, int w, double[] g, int[] parent, boolean[] closed) {
        g[cur] = Double.POSITIVE_INFINITY;
        for (int[] d : DIRECTIONS) {
            int nx = cur % w + d[0];
            int ny = cur / w + d[1];
            if (grid.isWalkable(nx, ny) && closed[ny * w + nx] && stepAllowed(grid, cur, d, w)) {
                double cost = g[ny * w + nx] + dist(ny * w + nx, cur, w);
                if (cost < g[cur]) {
                    g[cur] = cost;
                    parent[cur] = ny * w + nx;
                }
            }
        }
    }

    private static boolean stepAllowed(GridMap grid, int cur, int[] d, int w) {
        return d[0] == 0 || d[1] == 0
                || grid.isWalkable(cur % w + d[0], cur / w) && grid.isWalkable(cur % w, cur / w + d[1]);
    }

    private static GridCell cell(int i, int w) {
        return new GridCell(i % w, i / w);
    }

    private static double dist(int a, int b, int w) {
        return Math.hypot(a % w - b % w, a / w - b / w);
    }
}

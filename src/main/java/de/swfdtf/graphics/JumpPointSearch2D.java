package de.swfdtf.graphics;

import de.swfdtf.graphics.GridPathfinder2D.GridCell;
import de.swfdtf.graphics.GridPathfinder2D.GridMap;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.PriorityQueue;

/**
 * Jump-Point-Search ({@code #1085}) für uniforme 8er-Kachelkarten ohne Eckenschneiden (Diagonalen nur bei zwei freien
 * Nachbarzellen), dazu ein A* mit identischen Regeln als Referenz. Schrittkosten 1 bzw. {@code sqrt(2)}.
 */
public final class JumpPointSearch2D {

    private static final double DIAGONAL = Math.sqrt(2.0);

    /**
     * Ergebnis einer Suche.
     *
     * @param path     Wegpunkte von Start bis Ziel (bei JPS nur die Sprungpunkte), leer ohne Pfad
     * @param length   Pfadlänge oder {@code -1} ohne Pfad
     * @param expanded Anzahl expandierter Knoten
     */
    public record Result(List<GridCell> path, double length, int expanded) {
    }

    private final GridMap map;
    private final int width;
    private final int goalX;
    private final int goalY;
    private final double[] g;
    private final int[] from;
    private final PriorityQueue<double[]> open =
            new PriorityQueue<>((a, b) -> a[0] != b[0] ? Double.compare(a[0], b[0]) : Double.compare(a[1], b[1]));

    private JumpPointSearch2D(GridMap map, GridCell goal) {
        this.map = map;
        width = map.getWidth();
        goalX = goal.x();
        goalY = goal.y();
        g = new double[width * map.getHeight()];
        from = new int[g.length];
        Arrays.fill(g, Double.POSITIVE_INFINITY);
        Arrays.fill(from, -1);
    }

    /**
     * Sucht mit Jump-Point-Search.
     *
     * @param map   Karte
     * @param start Start
     * @param goal  Ziel
     * @return Ergebnis
     */
    public static Result findPath(GridMap map, GridCell start, GridCell goal) {
        return new JumpPointSearch2D(map, goal).search(start, true);
    }

    /**
     * Sucht mit klassischem A* (Referenz mit denselben Bewegungsregeln).
     *
     * @param map   Karte
     * @param start Start
     * @param goal  Ziel
     * @return Ergebnis
     */
    public static Result findPathAStar(GridMap map, GridCell start, GridCell goal) {
        return new JumpPointSearch2D(map, goal).search(start, false);
    }

    private Result search(GridCell start, boolean jumping) {
        if (!map.isWalkable(start.x(), start.y()) || !map.isWalkable(goalX, goalY)) {
            return new Result(List.of(), -1.0, 0);
        }
        boolean[] closed = new boolean[g.length];
        int source = start.y() * width + start.x();
        int target = goalY * width + goalX;
        g[source] = 0.0;
        open.add(new double[] {octile(start.x(), start.y(), goalX, goalY), 0.0, source});
        int expanded = 0;
        while (!open.isEmpty()) {
            int cell = (int) open.poll()[2];
            if (closed[cell]) {
                continue;
            }
            closed[cell] = true;
            expanded++;
            if (cell == target) {
                List<GridCell> path = new ArrayList<>();
                for (int c = cell; c >= 0; c = from[c]) {
                    path.add(new GridCell(c % width, c / width));
                }
                Collections.reverse(path);
                return new Result(path, g[cell], expanded);
            }
            int x = cell % width;
            int y = cell / width;
            for (int[] dir : directions(x, y, jumping)) {
                if (!canStep(x, y, dir[0], dir[1])) {
                    continue;
                }
                int next = jumping ? jump(x + dir[0], y + dir[1], dir[0], dir[1]) : (y + dir[1]) * width + x + dir[0];
                if (next >= 0 && !closed[next]) {
                    relax(cell, next);
                }
            }
        }
        return new Result(List.of(), -1.0, expanded);
    }

    private void relax(int cell, int next) {
        double cost = g[cell] + octile(cell % width, cell / width, next % width, next / width);
        if (cost < g[next] - 1.0e-9) {
            g[next] = cost;
            from[next] = cell;
            double h = octile(next % width, next / width, goalX, goalY);
            open.add(new double[] {cost + h, h, next});
        }
    }

    private static double octile(int ax, int ay, int bx, int by) {
        int dx = Math.abs(ax - bx);
        int dy = Math.abs(ay - by);
        return Math.max(dx, dy) + (DIAGONAL - 1.0) * Math.min(dx, dy);
    }

    private boolean canStep(int x, int y, int dx, int dy) {
        if (!map.isWalkable(x + dx, y + dy)) {
            return false;
        }
        return dx == 0 || dy == 0 || map.isWalkable(x + dx, y) && map.isWalkable(x, y + dy);
    }

    /** Nach der Ankunftsrichtung beschnittene Nachbarrichtungen (ohne Elternknoten alle acht). */
    private List<int[]> directions(int x, int y, boolean jumping) {
        int parent = from[y * width + x];
        List<int[]> result = new ArrayList<>(8);
        if (!jumping || parent < 0) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    if (dx != 0 || dy != 0) {
                        result.add(new int[] {dx, dy});
                    }
                }
            }
            return result;
        }
        int dx = Integer.signum(x - parent % width);
        int dy = Integer.signum(y - parent / width);
        if (dx != 0 && dy != 0) {
            result.add(new int[] {0, dy});
            result.add(new int[] {dx, 0});
            result.add(new int[] {dx, dy});
        } else {
            // Geradeaus sowie beide Seiten samt zugehöriger Diagonalen (ohne Eckenschneiden nötig).
            result.add(new int[] {dx, dy});
            result.add(new int[] {dy, dx});
            result.add(new int[] {-dy, -dx});
            result.add(new int[] {dx + dy, dy + dx});
            result.add(new int[] {dx - dy, dy - dx});
        }
        return result;
    }

    private int jump(int x, int y, int dx, int dy) {
        int cx = x;
        int cy = y;
        while (map.isWalkable(cx, cy)) {
            if (cx == goalX && cy == goalY) {
                return cy * width + cx;
            }
            if (dx != 0 && dy != 0) {
                if (jump(cx + dx, cy, dx, 0) >= 0 || jump(cx, cy + dy, 0, dy) >= 0) {
                    return cy * width + cx;
                }
            } else if (dx != 0 ? forced(cx, cy - 1, cx - dx, cy - 1) || forced(cx, cy + 1, cx - dx, cy + 1)
                    : forced(cx - 1, cy, cx - 1, cy - dy) || forced(cx + 1, cy, cx + 1, cy - dy)) {
                return cy * width + cx;
            }
            if (!canStep(cx, cy, dx, dy)) {
                break;
            }
            cx += dx;
            cy += dy;
        }
        return -1;
    }

    private boolean forced(int sideX, int sideY, int behindX, int behindY) {
        return map.isWalkable(sideX, sideY) && !map.isWalkable(behindX, behindY);
    }
}

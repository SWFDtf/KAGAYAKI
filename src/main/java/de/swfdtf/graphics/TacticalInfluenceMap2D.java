package de.swfdtf.graphics;

import de.swfdtf.graphics.GridPathfinder2D.GridCell;
import de.swfdtf.graphics.GridPathfinder2D.GridMap;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Taktische Einflusskarte mit Sichtlinien-Deckungssuche ({@code #1142}): Gefahrenradien und Lichtkegel ergeben
 * Kosten je Kachel, Wandnachbarschaft in Richtung der Bedrohung zählt als Deckung. Die Sichtlinie nutzt
 * {@link ThetaStarPathfinder2D#lineOfSight}.
 */
public final class TacticalInfluenceMap2D {

    /**
     * Gegner mit Sichtkegel.
     *
     * @param cell Kachel
     * @param facing Blickrichtung in rad (0 = {@code +x}, positiv Richtung {@code +y})
     * @param halfAngle halber Öffnungswinkel in rad
     * @param viewRange Sichtweite in Kacheln
     * @param dangerRadius Gefahrenradius in Kacheln (unabhängig von der Blickrichtung)
     */
    public record Threat(GridCell cell, double facing, double halfAngle, double viewRange, double dangerRadius) {
    }

    private final GridMap grid;
    private final List<Threat> threats = new ArrayList<>();

    /**
     * Erzeugt eine leere Karte.
     *
     * @param grid Gitter; blockierte Kacheln sind Wände
     */
    public TacticalInfluenceMap2D(GridMap grid) {
        this.grid = grid;
    }

    /**
     * Fügt eine Bedrohung hinzu.
     *
     * @param threat Bedrohung
     */
    public void addThreat(Threat threat) {
        threats.add(threat);
    }

    /**
     * Sieht irgendein Gegner die Kachel?
     *
     * @param cell Kachel
     * @return {@code true}, wenn sie in einem Sichtkegel mit freier Sichtlinie liegt
     */
    public boolean isVisible(GridCell cell) {
        for (Threat t : threats) {
            double dx = cell.x() - t.cell().x();
            double dy = cell.y() - t.cell().y();
            double d = Math.hypot(dx, dy);
            boolean inCone = d == 0 || d <= t.viewRange()
                    && Math.abs(Math.IEEEremainder(Math.atan2(dy, dx) - t.facing(), 2 * Math.PI)) <= t.halfAngle();
            if (inCone && ThetaStarPathfinder2D.lineOfSight(grid, t.cell(), cell)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Gewichtete Kosten einer Kachel: Gefahrenradius (linear abfallend), Sichtbarkeit (+1) und Deckungsbonus
     * (−0,25 je Wand, deren Normale von der Bedrohung weg zur Kachel zeigt).
     *
     * @param cell Kachel
     * @return Kosten, kleiner ist besser
     */
    public double cost(GridCell cell) {
        double cost = isVisible(cell) ? 1.0 : 0.0;
        for (Threat t : threats) {
            double dx = t.cell().x() - cell.x();
            double dy = t.cell().y() - cell.y();
            double d = Math.hypot(dx, dy);
            if (d < t.dangerRadius()) {
                cost += 1.0 - d / t.dangerRadius();
            }
            int sx = (int) Math.signum(dx);
            int sy = (int) Math.signum(dy);
            if (sx != 0 && wall(cell.x() + sx, cell.y())) {
                cost -= 0.25;
            }
            if (sy != 0 && wall(cell.x(), cell.y() + sy)) {
                cost -= 0.25;
            }
        }
        return cost;
    }

    private boolean wall(int x, int y) {
        return grid.isInBounds(x, y) && grid.isBlocked(x, y);
    }

    /**
     * Sucht die nach Laufweg (4er-Schritte) nächste Kachel außerhalb aller Sichtfelder. Bei gleichem Laufweg
     * entscheiden die Kosten, danach Zeile und Spalte.
     *
     * @param from Standort des Flüchtenden
     * @return Deckungskachel oder leer
     */
    public Optional<GridCell> findCover(GridCell from) {
        int w = grid.getWidth();
        boolean[] seen = new boolean[w * grid.getHeight()];
        ArrayDeque<GridCell> ring = new ArrayDeque<>();
        ring.add(from);
        seen[from.y() * w + from.x()] = true;
        while (!ring.isEmpty()) {
            GridCell best = null;
            double bestCost = 0;
            for (int i = ring.size(); i > 0; i--) {
                GridCell c = ring.poll();
                if (!isVisible(c)) {
                    double cost = cost(c);
                    if (best == null || cost < bestCost || cost == bestCost
                            && (c.y() < best.y() || c.y() == best.y() && c.x() < best.x())) {
                        best = c;
                        bestCost = cost;
                    }
                }
                int[][] next = {{c.x() + 1, c.y()}, {c.x() - 1, c.y()}, {c.x(), c.y() + 1}, {c.x(), c.y() - 1}};
                for (int[] p : next) {
                    if (grid.isWalkable(p[0], p[1]) && !seen[p[1] * w + p[0]]) {
                        seen[p[1] * w + p[0]] = true;
                        ring.add(new GridCell(p[0], p[1]));
                    }
                }
            }
            if (best != null) {
                return Optional.of(best);
            }
        }
        return Optional.empty();
    }
}

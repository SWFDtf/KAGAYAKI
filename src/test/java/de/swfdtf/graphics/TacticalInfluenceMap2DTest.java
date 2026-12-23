package de.swfdtf.graphics;

import de.swfdtf.graphics.GridPathfinder2D.GridCell;
import de.swfdtf.graphics.GridPathfinder2D.GridMap;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TacticalInfluenceMap2DTest {

    @Test
    void fleeingNpcPicksNearestTileOutsideEnemyViewDeterministically() {
        GridMap grid = new GridMap(20, 20);
        for (int y = 8; y <= 12; y++) {
            grid.setBlocked(10, y, true);
        }
        TacticalInfluenceMap2D map = new TacticalInfluenceMap2D(grid);
        map.addThreat(new TacticalInfluenceMap2D.Threat(new GridCell(2, 10), 0, 1.0, 30, 6));
        GridCell from = new GridCell(8, 10);
        assertTrue(map.isVisible(from));
        GridCell cover = map.findCover(from).orElseThrow();
        assertFalse(map.isVisible(cover));
        assertEquals(cover, map.findCover(from).orElseThrow());
        int distance = steps(grid, from, cover);
        for (int y = 0; y < 20; y++) {
            for (int x = 0; x < 20; x++) {
                GridCell c = new GridCell(x, y);
                if (grid.isWalkable(x, y) && !map.isVisible(c)) {
                    assertTrue(steps(grid, from, c) >= distance, "näher: " + c);
                }
            }
        }
        assertFalse(map.isVisible(new GridCell(15, 10)));
        assertTrue(map.cost(new GridCell(3, 10)) > map.cost(cover));
    }

    private static int steps(GridMap grid, GridCell a, GridCell b) {
        return GridPathfinder2D.findPath(grid, a, b).map(p -> p.size() - 1).orElse(Integer.MAX_VALUE);
    }
}

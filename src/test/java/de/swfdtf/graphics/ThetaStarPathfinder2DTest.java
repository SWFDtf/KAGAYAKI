package de.swfdtf.graphics;

import de.swfdtf.graphics.GridPathfinder2D.GridCell;
import de.swfdtf.graphics.GridPathfinder2D.GridMap;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ThetaStarPathfinder2DTest {

    @Test
    void freeDiagonalPathConsistsOfStartAndGoalOnly() {
        GridMap grid = new GridMap(32, 32);
        for (boolean lazy : new boolean[] {false, true}) {
            for (GridCell goal : List.of(new GridCell(31, 31), new GridCell(17, 5), new GridCell(3, 29))) {
                GridCell start = new GridCell(0, 0);
                assertEquals(List.of(start, goal), ThetaStarPathfinder2D.findPath(grid, start, goal, lazy));
            }
        }
    }

    @Test
    void pathsAroundObstaclesKeepLineOfSight() {
        Random random = new Random(7);
        int found = 0;
        for (int round = 0; round < 50; round++) {
            GridMap grid = new GridMap(30, 30);
            for (int i = 0; i < 180; i++) {
                grid.setBlocked(random.nextInt(30), random.nextInt(30), true);
            }
            grid.setBlocked(0, 0, false).setBlocked(29, 29, false);
            boolean reachable = GridPathfinder2D
                    .findPath(grid, new GridCell(0, 0), new GridCell(29, 29), true).isPresent();
            for (boolean lazy : new boolean[] {false, true}) {
                List<GridCell> path =
                        ThetaStarPathfinder2D.findPath(grid, new GridCell(0, 0), new GridCell(29, 29), lazy);
                assertEquals(reachable, !path.isEmpty());
                for (int i = 1; i < path.size(); i++) {
                    assertTrue(ThetaStarPathfinder2D.lineOfSight(grid, path.get(i - 1), path.get(i)));
                }
            }
            found += reachable ? 1 : 0;
        }
        assertTrue(found > 5);
    }
}

package de.swfdtf.graphics;

import de.swfdtf.graphics.GridPathfinder2D.GridCell;
import de.swfdtf.graphics.GridPathfinder2D.GridMap;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

class HierarchicalPathfinder2DTest {

    private static GridMap world(int n) {
        GridMap grid = new GridMap(n, n);
        Random random = new Random(11);
        for (int i = 0; i < n * n / 400; i++) {
            int x = random.nextInt(n - 12);
            int y = random.nextInt(n - 12);
            boolean horizontal = random.nextBoolean();
            for (int k = 0; k < 12; k++) {
                grid.setBlocked(horizontal ? x + k : x, horizontal ? y : y + k, true);
            }
        }
        grid.setBlocked(0, 0, false).setBlocked(n - 1, n - 1, false);
        return grid;
    }

    @Test
    void routeRefinesToAConnectedWalkablePath() {
        GridMap grid = world(256);
        HierarchicalPathfinder2D finder = new HierarchicalPathfinder2D(grid, 32);
        HierarchicalPathfinder2D.Route route = finder.find(new GridCell(0, 0), new GridCell(255, 255));
        assertNotNull(route);
        GridCell at = route.portals().get(0);
        for (int i = 1; i < route.portals().size(); i++) {
            for (GridCell c : finder.refine(at, route.portals().get(i))) {
                assertTrue(grid.isWalkable(c.x(), c.y()));
                assertTrue(Math.abs(c.x() - at.x()) <= 1 && Math.abs(c.y() - at.y()) <= 1);
                at = c;
            }
        }
        assertEquals(new GridCell(255, 255), at);
        assertTrue(Math.abs(route.firstStep().x()) <= 1 && Math.abs(route.firstStep().y()) <= 1);
    }

    @Test
    void longRangeQueryOnHugeWorldDeliversFirstStepBelowBudget() {
        GridMap grid = world(2048);
        HierarchicalPathfinder2D finder = new HierarchicalPathfinder2D(grid, 64);
        GridCell start = new GridCell(0, 0);
        GridCell goal = new GridCell(2047, 2047);
        List<GridCell> ends = List.of(start, goal);
        long[] times = new long[201];
        for (int i = -300; i < times.length; i++) {
            long begin = System.nanoTime();
            HierarchicalPathfinder2D.Route route = finder.find(ends.get(0), ends.get(1));
            long took = System.nanoTime() - begin;
            assertNotNull(route);
            if (i >= 0) {
                times[i] = took;
            }
        }
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        assumeTrue(cores >= 8 && load >= 0 && load < 0.75 * cores, "Zeitgrenze nur auf unbelasteter Maschine");
        Arrays.sort(times);
        System.out.println("HPA* Median ms: " + times[100] / 1e6);
        assertTrue(times[100] < 400_000, "Median " + times[100] / 1e6 + " ms");
    }
}

package de.swfdtf.graphics;

import de.swfdtf.graphics.GridPathfinder2D.GridCell;
import de.swfdtf.graphics.GridPathfinder2D.GridMap;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests für {@code #1084}, {@code #1085} und {@code #1086}. */
class GridNavigationTest {

    private static boolean timingReliable() {
        int cores = Runtime.getRuntime().availableProcessors();
        return cores >= 8
                && ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage() < cores * 0.75;
    }

    private static GridMap randomMap(int size, double density, long seed) {
        GridMap map = new GridMap(size, size);
        Random random = new Random(seed);
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                map.setBlocked(x, y, random.nextDouble() < density);
            }
        }
        return map;
    }

    @Test
    void flowFieldLeadsEveryReachableCellToTheGoalWithinTimeBudget() {
        GridMap map = randomMap(128, 0.25, 1084);
        map.setBlocked(100, 90, false);
        FlowField2D field = FlowField2D.generate(map, 100, 90);
        int reachable = 0;
        for (int y = 0; y < 128; y++) {
            for (int x = 0; x < 128; x++) {
                if (field.distance(x, y) < 0) {
                    continue;
                }
                reachable++;
                int cx = x;
                int cy = y;
                while (cx != 100 || cy != 90) {
                    int nx = cx + field.stepX(cx, cy);
                    int ny = cy + field.stepY(cx, cy);
                    assertTrue(map.isWalkable(nx, ny) && field.distance(nx, ny) < field.distance(cx, cy));
                    cx = nx;
                    cy = ny;
                }
            }
        }
        assertTrue(reachable > 8000, "erreichbar: " + reachable);
        long best = Long.MAX_VALUE;
        for (int i = 0; i < 60; i++) {
            long start = System.nanoTime();
            FlowField2D.generate(map, 100, 90);
            best = Math.min(best, System.nanoTime() - start);
        }
        if (timingReliable()) {
            assertTrue(best < 2_000_000L, "128x128 in " + best / 1000 + " us");
        }
    }

    @Test
    void jumpPointSearchMatchesAStarLengthWithTenTimesFewerExpansions() {
        GridMap map = new GridMap(512, 512);
        Random random = new Random(1085);
        for (int i = 0; i < 60; i++) {
            fill(map, 8 + random.nextInt(480), 8 + random.nextInt(480), 4 + random.nextInt(16),
                    4 + random.nextInt(16));
        }
        fill(map, 170, 0, 4, 440);
        fill(map, 340, 72, 4, 440);
        GridCell start = new GridCell(2, 2);
        GridCell goal = new GridCell(509, 509);
        JumpPointSearch2D.Result jps = JumpPointSearch2D.findPath(map, start, goal);
        JumpPointSearch2D.Result star = JumpPointSearch2D.findPathAStar(map, start, goal);
        assertTrue(star.length() > 0);
        assertEquals(star.length(), jps.length(), 1e-6);
        assertTrue(star.expanded() > 10 * jps.expanded(), "A* " + star.expanded() + ", JPS " + jps.expanded());
    }

    private static void fill(GridMap map, int x, int y, int w, int h) {
        for (int i = x; i < Math.min(map.getWidth(), x + w); i++) {
            for (int j = y; j < Math.min(map.getHeight(), y + h); j++) {
                map.setBlocked(i, j, true);
            }
        }
    }

    @Test
    void jumpPointSearchIsOptimalOnRandomMaps() {
        for (int seed = 0; seed < 400; seed++) {
            GridMap map = randomMap(24, 0.05 + 0.3 * (seed % 10) / 10.0, seed);
            map.setBlocked(0, 0, false);
            map.setBlocked(23, 19, false);
            GridCell start = new GridCell(0, 0);
            GridCell goal = new GridCell(23, 19);
            assertEquals(JumpPointSearch2D.findPathAStar(map, start, goal).length(),
                    JumpPointSearch2D.findPath(map, start, goal).length(), 1e-6, "Karte " + seed);
        }
    }

    @Test
    void closingADoorBlocksPathsImmediatelyAndUpdatesInUnderAMillisecond() {
        // Zwei Räume, verbunden durch einen Durchgang bei x = 190..210, y = 90..110
        double[] outer = {0, 0, 190, 0, 190, 90, 210, 90, 210, 0, 400, 0, 400, 200, 210, 200, 210, 110, 190, 110,
            190, 200, 0, 200};
        CarvedNavMesh2D mesh = new CarvedNavMesh2D(outer, List.of());
        double[] door = {196, 85, 204, 85, 204, 115, 196, 115};
        assertTrue(mesh.findPath(20, 20, 380, 180).found());
        int open = mesh.polygonCount();
        int id = mesh.addObstacle(door);
        assertFalse(mesh.findPath(20, 20, 380, 180).found());
        assertTrue(mesh.findPath(20, 20, 150, 180).found(), "Rest der Insel bleibt begehbar");
        assertTrue(mesh.removeObstacle(id));
        assertEquals(open, mesh.polygonCount());
        assertTrue(mesh.findPath(20, 20, 380, 180).found());
        long best = Long.MAX_VALUE;
        for (int i = 0; i < 500; i++) {
            long start = System.nanoTime();
            int closed = mesh.addObstacle(door);
            best = Math.min(best, System.nanoTime() - start);
            mesh.removeObstacle(closed);
        }
        if (timingReliable()) {
            assertTrue(best < 1_000_000L, "Carving in " + best / 1000 + " us");
        }
    }

    @Test
    void carvedCrateIsAvoidedByThePath() {
        CarvedNavMesh2D mesh = new CarvedNavMesh2D(new double[] {0, 0, 100, 0, 100, 100, 0, 100}, List.of());
        mesh.addObstacle(new double[] {40, 20, 60, 20, 60, 100, 40, 100});
        double[] path = mesh.findPath(10, 80, 90, 80).path();
        assertTrue(path.length >= 6);
        for (int i = 0; i + 3 < path.length; i += 2) {
            for (int k = 0; k <= 100; k++) {
                double x = path[i] + (path[i + 2] - path[i]) * k / 100.0;
                double y = path[i + 1] + (path[i + 3] - path[i + 1]) * k / 100.0;
                assertFalse(x > 40.001 && x < 59.999 && y > 20.001, "durch die Kiste bei " + x + "," + y);
            }
        }
        assertFalse(mesh.findPath(10, 80, 50, 80).found(), "Ziel im Hindernis");
    }
}

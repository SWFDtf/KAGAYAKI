package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.BitSet;
import java.util.List;
import java.util.PriorityQueue;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #3031}: Pfadkosten-Invariante, Diagonal-Heuristik und Zeit je Abfrage auf 50×50. */
@Timeout(60)
class TacticalGridSolverTest {

    private static final int N = 50;

    @Test
    void pathCostIsSumOfStepsAndOptimalAndHeuristicAdmissible() {
        for (int seed = 0; seed < 25; seed++) {
            Random random = new Random(seed);
            TacticalGridSolver solver = grid(random);
            for (int q = 0; q < 12; q++) {
                TacticalGridSolver.Cell start = cell(random);
                TacticalGridSolver.Cell goal = cell(random);
                int[] reference = dijkstra(solver, start);
                TacticalGridSolver.Path path = solver.findPath(start, goal);
                int expected = reference[goal.y() * N + goal.x()];
                if (path == null) {
                    assertEquals(Integer.MAX_VALUE, expected);
                    continue;
                }
                assertEquals(expected, path.cost(), "seed " + seed);
                List<TacticalGridSolver.Cell> cells = path.cells();
                assertEquals(start, cells.get(0));
                assertEquals(goal, cells.get(cells.size() - 1));
                int sum = 0;
                for (int i = 1; i < cells.size(); i++) {
                    int step = solver.stepCost(cells.get(i - 1), cells.get(i));
                    assertTrue(step > 0);
                    if (i > 1) {
                        assertFalse(solver.inZoneOfControl(cells.get(i - 1).x(), cells.get(i - 1).y()),
                                "Pfad läuft durch Kontrollzone");
                    }
                    sum += step;
                    // Zulässig: Heuristik überschätzt die Restkosten entlang des optimalen Pfads nie.
                    assertTrue(TacticalGridSolver.heuristic(cells.get(i - 1), goal) <= path.cost() - sum + step);
                }
                assertEquals(path.cost(), sum);
            }
        }
    }

    @Test
    void rangesRespectTerrainObstaclesAndZoneOfControl() {
        TacticalGridSolver solver = new TacticalGridSolver(7, 3);
        TacticalGridSolver.Cell start = new TacticalGridSolver.Cell(0, 1);
        solver.setTerrain(1, 1, 3);
        BitSet cheap = solver.movementRange(start, 20);
        assertFalse(cheap.get(7 + 1), "Geländekosten 30 > 20");
        assertEquals(14, solver.findPath(start, new TacticalGridSolver.Cell(1, 0)).cost());

        solver.setTerrain(1, 1, 1);
        solver.setEnemy(4, 1, true);
        BitSet range = solver.movementRange(start, 1000);
        assertTrue(range.get(7 + 3), "Kontrollzone darf betreten werden");
        assertFalse(range.get(7 + 4));
        assertFalse(range.get(7 + 5), "Kontrollzone stoppt die Bewegung");
        assertNull(solver.findPath(start, new TacticalGridSolver.Cell(6, 1)));
        assertTrue(solver.attackRange(start, 1000, 1, 1).get(7 + 4));
        for (int y = 0; y < 3; y++) {
            solver.setTerrain(1, y, 0);
        }
        assertNull(solver.findPath(start, new TacticalGridSolver.Cell(2, 1)));
        assertFalse(solver.attackRange(start, 1000, 1, 1).get(7 + 1), "Hindernis ist kein Ziel");
    }

    @Test
    void everyQueryOn50x50StaysBelowTwoMilliseconds() {
        TacticalGridSolver solver = grid(new Random(7));
        TacticalGridSolver open = new TacticalGridSolver(N, N);
        long worstPath = 0;
        long worstRange = 0;
        Random random = new Random(99);
        for (int q = 0; q < 60; q++) {
            TacticalGridSolver map = q % 2 == 0 ? solver : open;
            TacticalGridSolver.Cell start = q < 2 ? new TacticalGridSolver.Cell(0, 0) : cell(random);
            TacticalGridSolver.Cell goal = q < 2 ? new TacticalGridSolver.Cell(N - 1, N - 1) : cell(random);
            long path = Long.MAX_VALUE;
            long range = Long.MAX_VALUE;
            for (int i = 0; i < 15; i++) {
                long t0 = System.nanoTime();
                map.findPath(start, goal);
                long t1 = System.nanoTime();
                map.attackRange(start, 200, 1, 4);
                long t2 = System.nanoTime();
                path = Math.min(path, t1 - t0);
                range = Math.min(range, t2 - t1);
            }
            worstPath = Math.max(worstPath, path);
            worstRange = Math.max(worstRange, range);
        }
        System.out.println("#3031 50x50 schlechteste Abfrage (best-of-15): Pfad " + worstPath
                + " ns, Bewegungs-/Angriffsreichweite " + worstRange + " ns");
        int cores = Runtime.getRuntime().availableProcessors();
        if (cores >= 8 && ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage() < cores * 0.5) {
            assertTrue(worstPath < 2_000_000, "Pfad " + worstPath + " ns");
            assertTrue(worstRange < 2_000_000, "Reichweite " + worstRange + " ns");
        }
    }

    private static TacticalGridSolver grid(Random random) {
        TacticalGridSolver solver = new TacticalGridSolver(N, N);
        for (int y = 0; y < N; y++) {
            for (int x = 0; x < N; x++) {
                solver.setTerrain(x, y, random.nextInt(6) == 0 ? 0 : 1 + random.nextInt(4));
            }
        }
        for (int i = 0; i < 8; i++) {
            solver.setEnemy(random.nextInt(N), random.nextInt(N), true);
        }
        return solver;
    }

    private static TacticalGridSolver.Cell cell(Random random) {
        return new TacticalGridSolver.Cell(random.nextInt(N), random.nextInt(N));
    }

    /** Unabhängige Referenz: Dijkstra ohne Heuristik über {@code stepCost} und Kontrollzonen-Regel. */
    private static int[] dijkstra(TacticalGridSolver solver, TacticalGridSolver.Cell start) {
        int[] cost = new int[N * N];
        Arrays.fill(cost, Integer.MAX_VALUE);
        cost[start.y() * N + start.x()] = 0;
        PriorityQueue<int[]> queue = new PriorityQueue<>((a, b) -> Integer.compare(a[0], b[0]));
        queue.add(new int[] {0, start.x(), start.y()});
        while (!queue.isEmpty()) {
            int[] head = queue.poll();
            TacticalGridSolver.Cell from = new TacticalGridSolver.Cell(head[1], head[2]);
            if (head[0] > cost[from.y() * N + from.x()]
                    || !from.equals(start) && solver.inZoneOfControl(from.x(), from.y())) {
                continue;
            }
            for (int dy = -1; dy <= 1; dy++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int x = from.x() + dx;
                    int y = from.y() + dy;
                    if (x < 0 || y < 0 || x >= N || y >= N) {
                        continue;
                    }
                    int step = solver.stepCost(from, new TacticalGridSolver.Cell(x, y));
                    if (step > 0 && head[0] + step < cost[y * N + x]) {
                        cost[y * N + x] = head[0] + step;
                        queue.add(new int[] {head[0] + step, x, y});
                    }
                }
            }
        }
        return cost;
    }
}

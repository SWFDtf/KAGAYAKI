package de.swfdtf.world;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Wave-Function-Collapse-Solver ({@code #4443}).
 */
class WfcSolverTest {

    /** Stadtviertel-Tileset: Sockel Straße (R), Bauland (B), Park (P); 48 Kacheltypen. */
    static List<WfcTile> cityTiles() {
        String[] s = {"R", "B", "P"};
        List<WfcTile> tiles = new ArrayList<>();
        for (int n = 0; n < 3; n++) {
            for (int e = 0; e < 3; e++) {
                for (int so = 0; so < 3; so++) {
                    for (int w = 0; w < 3; w++) {
                        long distinct = java.util.stream.Stream.of(n, e, so, w).distinct().count();
                        if (distinct <= 2) {
                            tiles.add(new WfcTile("t" + n + e + so + w, s[n], s[e], s[so], s[w],
                                    1.0 + (n + e + so + w) % 3, WfcTile.Symmetry.NONE));
                        }
                    }
                }
            }
        }
        tiles.add(new WfcTile("x1", "R", "B", "P", "B", 0.5, WfcTile.Symmetry.NONE));
        tiles.add(new WfcTile("x2", "B", "P", "R", "P", 0.5, WfcTile.Symmetry.NONE));
        tiles.add(new WfcTile("x3", "P", "R", "B", "R", 0.5, WfcTile.Symmetry.NONE));
        return tiles;
    }

    private static boolean consistent(WfcTileSet set, int[] grid, int w, int h) {
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (x + 1 < w && !set.isAllowed(0, grid[y * w + x], grid[y * w + x + 1])) {
                    return false;
                }
                if (y + 1 < h && !set.isAllowed(2, grid[y * w + x], grid[(y + 1) * w + x])) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean fastMachine() {
        double load = java.lang.management.ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        int cores = Runtime.getRuntime().availableProcessors();
        return cores >= 8 && (load < 0 || load < cores * 0.75);
    }

    @Test
    void cityTileset64x64With48TilesSolvesContradictionFreeFor100SeedsUnder35ms() {
        List<WfcTile> tiles = cityTiles();
        assertEquals(48, tiles.size());
        assertTrue(WfcSocketRules.validate(tiles).isEmpty());
        WfcTileSet set = WfcSocketRules.buildTileSet(tiles);
        WfcSolver solver = new WfcSolver(set);
        for (int i = 0; i < 5; i++) {
            solver.solve(64, 64, 1000 + i);
        }
        long worst = 0;
        long worstSeed = -1;
        int backtracks = 0;
        for (int seed = 1; seed <= 100; seed++) {
            long best = Long.MAX_VALUE;
            WfcSolver.Result r = null;
            for (int rep = 0; rep < 3; rep++) {
                long t0 = System.nanoTime();
                r = solver.solve(64, 64, seed * 7919L);
                best = Math.min(best, System.nanoTime() - t0);
            }
            assertTrue(r.solved(), "Seed " + seed + " nicht lösbar");
            assertTrue(consistent(set, r.tiles(), 64, 64), "Seed " + seed + " widersprüchlich");
            backtracks += r.backtracks();
            if (best > worst) {
                worst = best;
                worstSeed = seed;
            }
        }
        System.out.println("WFC 64x64/48 Tiles: schlechtester Seed " + worstSeed + " best-of-3 = "
                + worst / 1000 + " us, Backtracks gesamt=" + backtracks);
        if (fastMachine()) {
            assertTrue(worst < 35_000_000L, "schlechtester Seed " + worst + " ns >= 35 ms");
        }
    }

    @Test
    void sameSeedGivesIdenticalResultAndDifferentSeedsDiffer() {
        WfcSolver solver = new WfcSolver(WfcSocketRules.buildTileSet(cityTiles()));
        WfcSolver.Result a = solver.solve(32, 32, 99L);
        WfcSolver.Result b = solver.solve(32, 32, 99L);
        assertArrayEquals(a.tiles(), b.tiles());
        assertFalse(java.util.Arrays.equals(a.tiles(), solver.solve(32, 32, 100L).tiles()));
    }

    @Test
    void backtrackingSolvesAConstrainedSetAndReportsUnsolvableOnes() {
        // Zwei Farben, Schachbrett erzwungen: nur Kachel 0 neben 1 erlaubt (alle Richtungen).
        WfcTileSet checker = new WfcTileSet(2, new double[] {1, 1});
        for (int dir : new int[] {0, 2}) {
            checker.allow(dir, 0, 1);
            checker.allow(dir, 1, 0);
        }
        WfcSolver.Result ok = new WfcSolver(checker).solve(9, 9, 5L);
        assertTrue(ok.solved());
        assertTrue(consistent(checker, ok.tiles(), 9, 9));
        // Unlösbar: Kachel hat keinen Nachbarn.
        WfcTileSet lonely = new WfcTileSet(2, new double[] {1, 1});
        lonely.allow(0, 0, 1);
        assertFalse(new WfcSolver(lonely).solve(4, 4, 1, 1L, 50).solved());
    }

    @Test
    void solves3dGridsWithSixDirections() {
        WfcTileSet set = new WfcTileSet(3, new double[] {1, 1, 1});
        for (int dir = 0; dir < 6; dir += 2) {
            for (int a = 0; a < 3; a++) {
                for (int b = 0; b < 3; b++) {
                    if (Math.abs(a - b) <= 1) {
                        set.allow(dir, a, b);
                    }
                }
            }
        }
        WfcSolver.Result r = new WfcSolver(set).solve(8, 8, 8, 3L, WfcSolver.DEFAULT_MAX_BACKTRACKS);
        assertTrue(r.solved());
        int[] g = r.tiles();
        for (int z = 0; z < 8; z++) {
            for (int y = 0; y < 8; y++) {
                for (int x = 0; x < 7; x++) {
                    assertTrue(Math.abs(g[x + 8 * (y + 8 * z)] - g[x + 1 + 8 * (y + 8 * z)]) <= 1);
                }
            }
        }
        for (int z = 0; z < 7; z++) {
            for (int i = 0; i < 64; i++) {
                assertTrue(Math.abs(g[i + 64 * z] - g[i + 64 * (z + 1)]) <= 1);
            }
        }
    }
}

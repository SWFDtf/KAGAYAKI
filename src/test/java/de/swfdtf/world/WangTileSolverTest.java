package de.swfdtf.world;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #3829}: Ein 128×128-Feld hat null Kanten- bzw. Ecken-Kollisionen und ist bei gleichem
 * Seed bitidentisch.
 */
class WangTileSolverTest {

    private static final int SIZE = 128;

    /** Unabhängige Kantenprüfung: Ost = West des rechten, Süd = Nord des unteren Nachbarn. */
    private static int edgeCollisions(List<WangTileSolver.Tile> tiles, int[] field) {
        int collisions = 0;
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                WangTileSolver.Tile t = tiles.get(field[y * SIZE + x]);
                if (x + 1 < SIZE && t.c1() != tiles.get(field[y * SIZE + x + 1]).c3()) {
                    collisions++;
                }
                if (y + 1 < SIZE && t.c2() != tiles.get(field[(y + 1) * SIZE + x]).c0()) {
                    collisions++;
                }
            }
        }
        return collisions;
    }

    /** Unabhängige Eckenprüfung: Jeder Gitterpunkt, den vier Kacheln teilen, hat überall dieselbe Farbe. */
    private static int cornerCollisions(List<WangTileSolver.Tile> tiles, int[] field) {
        int collisions = 0;
        for (int y = 0; y + 1 < SIZE; y++) {
            for (int x = 0; x + 1 < SIZE; x++) {
                WangTileSolver.Tile tl = tiles.get(field[y * SIZE + x]);
                WangTileSolver.Tile tr = tiles.get(field[y * SIZE + x + 1]);
                WangTileSolver.Tile bl = tiles.get(field[(y + 1) * SIZE + x]);
                WangTileSolver.Tile br = tiles.get(field[(y + 1) * SIZE + x + 1]);
                // c0=NO, c1=SO, c2=SW, c3=NW: gemeinsamer Punkt = SO(tl) = SW(tr) = NO(bl) = NW(br)
                int color = tl.c1();
                if (tr.c2() != color || bl.c0() != color || br.c3() != color) {
                    collisions++;
                }
            }
        }
        return collisions;
    }

    @Test
    void edgeFieldOf128x128HasZeroCollisionsAndIsDeterministic() {
        WangTileSolver solver = new WangTileSolver(WangTileSolver.Mode.EDGE, WangTileSolver.completeSet(2, 1.0));
        int[] first = solver.solve(SIZE, SIZE, 42L);
        int[] second = solver.solve(SIZE, SIZE, 42L);
        assertEquals(0, edgeCollisions(solver.tiles(), first));
        assertEquals(0, solver.countViolations(first, SIZE, SIZE));
        assertArrayEquals(first, second);
        assertNotEquals(java.util.Arrays.hashCode(first), java.util.Arrays.hashCode(solver.solve(SIZE, SIZE, 43L)));
    }

    @Test
    void cornerFieldOf128x128HasZeroCollisionsAndIsDeterministic() {
        WangTileSolver solver = new WangTileSolver(WangTileSolver.Mode.CORNER, WangTileSolver.completeSet(2, 1.0));
        int[] first = solver.solve(SIZE, SIZE, 7L);
        int[] second = solver.solve(SIZE, SIZE, 7L);
        assertEquals(0, cornerCollisions(solver.tiles(), first));
        assertEquals(0, solver.countViolations(first, SIZE, SIZE));
        assertArrayEquals(first, second);
    }

    @Test
    void weightedVariantsFollowTheWeightsAndRemainValid() {
        // 3 Farben: Kachel mit Gewicht 20 soll deutlich häufiger auftreten als der Rest.
        List<WangTileSolver.Tile> tiles = new ArrayList<>(WangTileSolver.completeSet(2, 1.0));
        tiles.set(0, new WangTileSolver.Tile(0, 0, 0, 0, 20.0));
        WangTileSolver solver = new WangTileSolver(WangTileSolver.Mode.EDGE, tiles);
        int[] field = solver.solve(SIZE, SIZE, 99L);
        assertEquals(0, edgeCollisions(solver.tiles(), field));
        int heavy = 0;
        for (int t : field) {
            heavy += t == 0 ? 1 : 0;
        }
        assertTrue(heavy > SIZE * SIZE / 16 * 2, "gewichtete Kachel muss überdurchschnittlich oft vorkommen: " + heavy);
    }

    @Test
    void incompleteSetBacktracksOrFailsCleanly() {
        // Nur zwei Kacheln, die sich nicht aneinander fügen lassen: keine Lösung für 2x1.
        List<WangTileSolver.Tile> tiles = List.of(new WangTileSolver.Tile(0, 0, 0, 1, 1.0),
                new WangTileSolver.Tile(0, 0, 0, 1, 1.0));
        WangTileSolver solver = new WangTileSolver(WangTileSolver.Mode.EDGE, tiles);
        assertThrows(IllegalStateException.class, () -> solver.solve(2, 1, 1L));
        assertFalse(solver.countViolations(new int[] {0, 1}, 2, 1) == 0);
    }

    @Test
    void invalidArgumentsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new WangTileSolver(WangTileSolver.Mode.EDGE, List.of()));
        assertThrows(IllegalArgumentException.class, () -> new WangTileSolver.Tile(0, 0, 0, 0, 0.0));
        WangTileSolver solver = new WangTileSolver(WangTileSolver.Mode.EDGE, WangTileSolver.completeSet(1, 1.0));
        assertThrows(IllegalArgumentException.class, () -> solver.solve(0, 4, 1L));
    }
}

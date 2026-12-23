package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link ConflictBasedSearch} (Ziel {@code #1216}). */
class ConflictBasedSearchTest {

    private static final int W = 5;
    private static final int H = 2;

    /** Einzelne Korridorzeile y=0 mit einer Ausweichbucht bei (2,1). */
    private static boolean[] pocketCorridor() {
        boolean[] walkable = new boolean[W * H];
        for (int x = 0; x < W; x++) {
            walkable[x] = true;
        }
        walkable[W + 2] = true;
        return walkable;
    }

    private static int index(int x, int y) {
        return y * W + x;
    }

    /** Zwei Agenten tauschen im 1-Tile-Korridor mit Bucht die Positionen; CBS ist optimal und konfliktfrei. */
    @Test
    void swappingAgentsInOneTileCorridorIsConflictFreeAndOptimal() {
        boolean[] walkable = pocketCorridor();
        int[] starts = {index(0, 0), index(4, 0)};
        int[] goals = {index(4, 0), index(0, 0)};

        Optional<int[][]> solution = ConflictBasedSearch.solve(W, H, walkable, starts, goals, 10_000);
        assertTrue(solution.isPresent(), "Lösung erwartet");
        int[][] paths = solution.get();
        assertTrue(ConflictBasedSearch.isConflictFree(paths), "Konflikt in der CBS-Lösung");
        assertEquals(starts[0], paths[0][0]);
        assertEquals(starts[1], paths[1][0]);
        assertEquals(goals[0], paths[0][paths[0].length - 1]);
        assertEquals(goals[1], paths[1][paths[1].length - 1]);

        int joint = ConflictBasedSearch.jointOptimalSumOfCosts(W, H, walkable, starts, goals);
        assertEquals(joint, ConflictBasedSearch.sumOfCosts(paths, goals),
                "Summe der Ankunftszeiten muss dem gemeinsamen Optimum entsprechen");
    }

    /** Ein Agent am Ziel darf nicht durch den anderen überlaufen; das Ergebnis bleibt konfliktfrei. */
    @Test
    void agentStaysAtGoalAndOtherAgentRoutesAround() {
        boolean[] walkable = pocketCorridor();
        int[] starts = {index(0, 0), index(2, 0)};
        int[] goals = {index(2, 0), index(4, 0)};

        Optional<int[][]> solution = ConflictBasedSearch.solve(W, H, walkable, starts, goals, 10_000);
        assertTrue(solution.isPresent());
        int[][] paths = solution.get();
        assertTrue(ConflictBasedSearch.isConflictFree(paths));
        int joint = ConflictBasedSearch.jointOptimalSumOfCosts(W, H, walkable, starts, goals);
        assertEquals(joint, ConflictBasedSearch.sumOfCosts(paths, goals));
    }

    /** Ohne Konflikt ist die Lösung der kürzeste Weg je Agent. */
    @Test
    void independentAgentsGetShortestPaths() {
        boolean[] walkable = new boolean[W * H];
        java.util.Arrays.fill(walkable, true);
        int[] starts = {index(0, 0), index(0, 1)};
        int[] goals = {index(4, 0), index(4, 1)};

        Optional<int[][]> solution = ConflictBasedSearch.solve(W, H, walkable, starts, goals, 10_000);
        assertTrue(solution.isPresent());
        assertFalse(solution.get()[0].length == 0);
        assertEquals(8, ConflictBasedSearch.sumOfCosts(solution.get(), goals));
    }
}

package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link SceneSeedPropagator} ({@code #1792}). */
class SceneSeedPropagatorTest {

    private static final int TREE_COUNT = 5000;
    private static final double EXTENT = 400.0;

    @Test
    void sameSceneSeedPlacesFiveThousandTreesBitIdentically() {
        long forest = SceneSeedPropagator.derive(20261223L, "forest");
        double[] first = SceneSeedPropagator.placeTrees(forest, TREE_COUNT, EXTENT);
        double[] second = SceneSeedPropagator.placeTrees(
                SceneSeedPropagator.derive(20261223L, "forest"), TREE_COUNT, EXTENT);

        assertEquals(TREE_COUNT * 3, first.length);
        assertArrayEquals(first, second);
        for (int i = 0; i < TREE_COUNT; i++) {
            long xBits = Double.doubleToRawLongBits(first[i * 3]);
            assertEquals(xBits, Double.doubleToRawLongBits(second[i * 3]), "tree " + i);
            assertTrue(first[i * 3] >= 0.0 && first[i * 3] < EXTENT);
            assertTrue(first[i * 3 + 1] >= 0.0 && first[i * 3 + 1] < EXTENT);
            assertTrue(first[i * 3 + 2] >= 0.0 && first[i * 3 + 2] < 2.0 * Math.PI);
        }
    }

    @Test
    void differentSeedsAndLabelsGiveIndependentStreams() {
        long forest = SceneSeedPropagator.derive(7L, "forest");
        assertFalse(Arrays.equals(SceneSeedPropagator.placeTrees(forest, 64, EXTENT),
                SceneSeedPropagator.placeTrees(SceneSeedPropagator.derive(8L, "forest"), 64, EXTENT)));
        assertEquals(SceneSeedPropagator.derive(7L, "wind"), SceneSeedPropagator.derive(7L, "wind"));
        assertNotEquals(SceneSeedPropagator.derive(7L, "wind"), SceneSeedPropagator.derive(7L, "forest"));
    }

    @Test
    void emptyPlacementAndInvalidArgumentsAreHandled() {
        assertEquals(0, SceneSeedPropagator.placeTrees(1L, 0, EXTENT).length);
        assertThrows(IllegalArgumentException.class, () -> SceneSeedPropagator.placeTrees(1L, -1, EXTENT));
        assertThrows(IllegalArgumentException.class, () -> SceneSeedPropagator.placeTrees(1L, 1, 0.0));
    }
}

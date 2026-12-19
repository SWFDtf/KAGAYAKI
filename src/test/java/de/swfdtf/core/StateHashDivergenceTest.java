package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link StateHashDivergence} gegen das Akzeptanzkriterium von {@code #5499}.
 */
class StateHashDivergenceTest {

    @Test
    void identicalRunsReportNoDivergence() {
        long[] hashes = {1L, 2L, 3L};
        List<Map<String, String>> vars = List.of(Map.of("hp", "10"), Map.of("hp", "9"), Map.of("hp", "8"));

        Optional<StateHashDivergence.Divergence> result =
                StateHashDivergence.firstDivergence(hashes, hashes, vars, vars);

        assertFalse(result.isPresent());
    }

    @Test
    void firstDivergentTickAndVariableAreReported() {
        long[] expected = {1L, 2L, 3L, 4L};
        long[] actual = {1L, 2L, 9L, 9L};
        List<Map<String, String>> expVars = List.of(
                Map.of("hp", "10"), Map.of("hp", "9", "gold", "5"), Map.of("hp", "8", "gold", "5"), Map.of());
        List<Map<String, String>> actVars = List.of(
                Map.of("hp", "10"), Map.of("hp", "9", "gold", "5"), Map.of("hp", "7", "gold", "5"), Map.of());

        Optional<StateHashDivergence.Divergence> result =
                StateHashDivergence.firstDivergence(expected, actual, expVars, actVars);

        assertTrue(result.isPresent());
        assertEquals(2L, result.get().tick());
        assertEquals("hp", result.get().variable());
        assertEquals(3L, result.get().expectedHash());
        assertEquals(9L, result.get().actualHash());
    }

    @Test
    void mismatchedLengthsAreRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> StateHashDivergence.firstDivergence(new long[1], new long[2], List.of(), List.of()));
    }
}

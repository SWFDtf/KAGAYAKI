package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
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

    @Test
    void goldenFileRoundTripsWithEscapedValuesAndDetectsDivergence(@TempDir Path tmp) throws IOException {
        Path golden = tmp.resolve("golden/run.sha");
        long[] expectedHashes = {0x1234ABCDL, 0xFEDCBA9876543210L, 42L};
        List<Map<String, String>> expectedVars = List.of(
                Map.of("dialog", "a=b;c\\d\n\"ok\""),
                Map.of("gold", "10", "hp", "100"),
                Map.of());

        StateHashDivergence.writeGolden(golden, expectedHashes, expectedVars);
        assertFalse(StateHashDivergence.compareWithGolden(golden, expectedHashes, expectedVars).isPresent());

        long[] actualHashes = {0x1234ABCDL, 0xDEADL, 42L};
        List<Map<String, String>> actualVars = List.of(
                Map.of("dialog", "a=b;c\\d\n\"ok\""),
                Map.of("gold", "10", "hp", "99"),
                Map.of());

        Optional<StateHashDivergence.Divergence> mismatch =
                StateHashDivergence.compareWithGolden(golden, actualHashes, actualVars);
        assertTrue(mismatch.isPresent());
        assertEquals(1L, mismatch.get().tick());
        assertEquals("hp", mismatch.get().variable());
        String report = StateHashDivergence.formatReport(mismatch.get());
        assertTrue(report.contains("Tick 1"), report);
        assertTrue(report.contains("hp"), report);
        assertTrue(report.contains("0xdead"), report);
    }

    @Test
    void hashOnlyDivergenceReportsHashPlaceholderAndInvalidGoldenFails(@TempDir Path tmp) throws IOException {
        Path golden = tmp.resolve("golden.sha");
        long[] expected = {1L};
        List<Map<String, String>> vars = List.of(Map.of("flag", "true"));
        StateHashDivergence.writeGolden(golden, expected, vars);

        Optional<StateHashDivergence.Divergence> divergence =
                StateHashDivergence.compareWithGolden(golden, new long[]{2L}, vars);
        assertTrue(divergence.isPresent());
        assertEquals("<hash>", divergence.get().variable());

        Path broken = tmp.resolve("broken.sha");
        Files.writeString(broken, "WRONG-HEADER\n", StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> StateHashDivergence.readGolden(broken));
    }
}

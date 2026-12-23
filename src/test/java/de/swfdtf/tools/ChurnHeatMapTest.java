package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt {@code #1367}: Filter „Letzte 7 Tage“ hebt exakt die in diesem Zeitraum committeten Dateien hervor. */
@Timeout(60)
class ChurnHeatMapTest {

    private static final Instant NOW = Instant.parse("2026-12-23T12:00:00Z");

    private static long ago(long days) {
        return NOW.minus(Duration.ofDays(days)).getEpochSecond();
    }

    @Test
    void lastSevenDaysHighlightsOnlyFilesCommittedInWindow() {
        String log = "@" + ago(1) + "\nscenes/a.vjava\nscenes/b.vjava\n\n"
                + "@" + ago(3) + "\nscenes/a.vjava\n\n"
                + "@" + ago(7) + "\nscenes/d.vjava\n\n"
                + "@" + ago(10) + "\nscenes/c.vjava\n";
        List<ChurnHeatMap.Commit> commits = ChurnHeatMap.parseGitLog(log);
        assertEquals(4, commits.size());

        Map<String, ChurnHeatMap.Heat> heat = ChurnHeatMap.heat(commits, NOW, Duration.ofDays(7));

        assertEquals(Set.of("scenes/a.vjava", "scenes/b.vjava", "scenes/d.vjava"), heat.keySet());
        assertFalse(heat.containsKey("scenes/c.vjava"), "Commit vor 10 Tagen darf nicht hervorgehoben werden");
        assertEquals(new ChurnHeatMap.Heat(2, ChurnHeatMap.LEVELS), heat.get("scenes/a.vjava"));
        assertEquals(new ChurnHeatMap.Heat(1, 2), heat.get("scenes/b.vjava"));
    }

    @Test
    void heatLevelsStayWithinRangeAndBecomeOneForSingleCommit() {
        List<ChurnHeatMap.Commit> commits = List.of(
                new ChurnHeatMap.Commit(NOW.minusSeconds(60), List.of("x.vjava")));
        Map<String, ChurnHeatMap.Heat> heat = ChurnHeatMap.heat(commits, NOW, Duration.ofDays(7));
        assertEquals(1, heat.get("x.vjava").commits());
        assertTrue(heat.get("x.vjava").level() >= 1 && heat.get("x.vjava").level() <= ChurnHeatMap.LEVELS);
    }

    @Test
    void pathBeforeFirstCommitIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> ChurnHeatMap.parseGitLog("scenes/a.vjava\n"));
    }
}

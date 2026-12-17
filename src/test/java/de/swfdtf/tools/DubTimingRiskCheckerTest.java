package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link DubTimingRiskChecker} ({@code #2642}). */
class DubTimingRiskCheckerTest {

    /** 25 Wörter mit je einem Vokal ergeben 25 Silben; Rate fr = 5,0 Silben/s, also 5,0 s geschätzt. */
    private static final String TWENTY_FIVE_SYLLABLES = "a a a a a a a a a a a a a a a a a a a a a a a a a";

    @Test
    void ratioOfExactlyOnePointTwoFiveIsNotRiskyButAboveIs() {
        DubTimingRiskChecker.Row exact = DubTimingRiskChecker.evaluate("L1", "fr", TWENTY_FIVE_SYLLABLES, 4.0);
        assertEquals(1.25, exact.ratio(), 0.0);
        assertFalse(exact.risk(), "ein Ratio von genau 1,25 ist kein Risiko");

        DubTimingRiskChecker.Row above = DubTimingRiskChecker.evaluate("L2", "fr", TWENTY_FIVE_SYLLABLES, 3.968);
        assertTrue(above.ratio() > 1.25);
        assertTrue(above.risk(), "ein Ratio über 1,25 ist DUB_TIMING_RISK");
        assertEquals("DUB_TIMING_RISK", DubTimingRiskChecker.CODE_RISK);
    }

    @Test
    void cliPrintsRatioForEveryLineAndExitsOneOnRisk(@TempDir Path dir) throws IOException {
        Path tsv = dir.resolve("lines.tsv");
        Files.writeString(tsv, "id\tlang\treferenzSekunden\ttext\n"
                + "L1\tfr\t4.0\t" + TWENTY_FIVE_SYLLABLES + "\n"
                + "L2\tfr\t3.968\t" + TWENTY_FIVE_SYLLABLES + "\n", StandardCharsets.UTF_8);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int code = DubTimingRiskChecker.run(new String[] {tsv.toString()},
                new PrintStream(out, true, StandardCharsets.UTF_8), new PrintStream(err, true, StandardCharsets.UTF_8));
        String report = out.toString(StandardCharsets.UTF_8);
        assertEquals(1, code, "Exit-Code 1 bei mindestens einem Risiko");
        assertTrue(report.contains("L1\tfr\t5.00\t4.00\t1.250\tOK"), report);
        assertTrue(report.contains("L2\tfr\t5.00\t3.97\t1.260\tDUB_TIMING_RISK"), report);
    }

    @Test
    void cliReturnsTwoOnUnreadableFile(@TempDir Path dir) {
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int code = DubTimingRiskChecker.run(new String[] {dir.resolve("fehlt.tsv").toString()},
                new PrintStream(new ByteArrayOutputStream(), true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
        assertEquals(2, code);
    }
}

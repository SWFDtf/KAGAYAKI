package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt {@code #1378}: unmögliches Ending zeigt exakt 0 Treffer mit Balance-Warnung. */
@Timeout(60)
class DialogTreeMonteCarloTest {

    private static final DialogTreeMonteCarlo.Option ADD = new DialogTreeMonteCarlo.Option(1, Map.of("trust", 1));
    private static final DialogTreeMonteCarlo.Option SKIP = new DialogTreeMonteCarlo.Option(1, Map.of());

    private static List<DialogTreeMonteCarlo.Step> twoChoices() {
        return List.of(
                new DialogTreeMonteCarlo.Step(List.of(ADD, SKIP)),
                new DialogTreeMonteCarlo.Step(List.of(ADD, SKIP)));
    }

    @Test
    void impossibleEndingGetsExactlyZeroHitsAndWarning() {
        List<DialogTreeMonteCarlo.Ending> endings = List.of(
                new DialogTreeMonteCarlo.Ending("good", s -> s.getOrDefault("trust", 0) >= 2),
                new DialogTreeMonteCarlo.Ending("impossible", s -> s.getOrDefault("trust", 0) >= 99));

        DialogTreeMonteCarlo.Report report = DialogTreeMonteCarlo.simulate(
                twoChoices(), endings, DialogTreeMonteCarlo.DEFAULT_RUNS, 42L);

        assertEquals(DialogTreeMonteCarlo.DEFAULT_RUNS, report.runs());
        assertEquals(0, report.hits().get("impossible"));
        assertTrue(report.warnings().stream().anyMatch(w -> w.contains("'impossible'")));
        assertTrue(report.warnings().stream().noneMatch(w -> w.contains("'good'")));
        int total = report.hits().values().stream().mapToInt(Integer::intValue).sum();
        assertEquals(DialogTreeMonteCarlo.DEFAULT_RUNS, total);
    }

    @Test
    void reachableEndingMatchesExpectedProbabilityWithinTolerance() {
        List<DialogTreeMonteCarlo.Ending> endings = List.of(
                new DialogTreeMonteCarlo.Ending("good", s -> s.getOrDefault("trust", 0) >= 2));

        DialogTreeMonteCarlo.Report report = DialogTreeMonteCarlo.simulate(
                twoChoices(), endings, DialogTreeMonteCarlo.DEFAULT_RUNS, 7L);

        int good = report.hits().get("good");
        assertTrue(good > 2000 && good < 3000, "erwartet etwa 2500 Treffer, war " + good);
        assertTrue(report.warnings().isEmpty());
    }

    @Test
    void sameSeedReproducesSameHistogram() {
        List<DialogTreeMonteCarlo.Ending> endings = List.of(
                new DialogTreeMonteCarlo.Ending("good", s -> s.getOrDefault("trust", 0) >= 1));
        DialogTreeMonteCarlo.Report first = DialogTreeMonteCarlo.simulate(twoChoices(), endings, 500, 99L);
        DialogTreeMonteCarlo.Report second = DialogTreeMonteCarlo.simulate(twoChoices(), endings, 500, 99L);
        assertEquals(first.hits(), second.hits());
    }
}

package de.swfdtf.ai;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Utility-AI-Bewertung ({@code #4432}).
 */
@Timeout(value = 60, unit = TimeUnit.SECONDS)
class UtilityScorerTest {

    private static final int ACTIONS = 50;
    private static final int CONSIDERATIONS = 8;
    private static final int INPUTS = 16;

    private static List<UtilityAction> actions(long seed) {
        Random random = new Random(seed);
        UtilityCurve[] curves = {
            new UtilityCurve(UtilityCurve.Type.LINEAR, 0.8, 0, 0.2),
            new UtilityCurve(UtilityCurve.Type.QUADRATIC, 0.8, 0, 0.2),
            new UtilityCurve(UtilityCurve.Type.LOGISTIC, 8, 0.5, 0),
            new UtilityCurve(UtilityCurve.Type.SINE, 0.8, 0, 0.2)};
        List<UtilityAction> actions = new ArrayList<>();
        for (int a = 0; a < ACTIONS; a++) {
            List<UtilityAction.Consideration> list = new ArrayList<>();
            for (int c = 0; c < CONSIDERATIONS; c++) {
                list.add(new UtilityAction.Consideration(random.nextInt(INPUTS), 0, 100, curves[(a + c) % 4]));
            }
            actions.add(new UtilityAction("a" + a, 0, 1.0, list));
        }
        return actions;
    }

    private static double bruteScore(UtilityAction action, double[] inputs) {
        double product = 1;
        for (UtilityAction.Consideration c : action.considerations()) {
            product *= c.curve().apply((inputs[c.input()] - c.min()) / (c.max() - c.min()));
        }
        return action.weight() * Math.pow(product, 1.0 / action.considerations().size());
    }

    @Test
    void picksTheDeterministicMaximumOfFiftyTimesEightUnderFortyMicroseconds() {
        List<UtilityAction> actions = actions(7);
        UtilityScorer scorer = new UtilityScorer(actions);
        UtilityScorer second = new UtilityScorer(actions(7));
        Random random = new Random(99);
        double[][] inputs = new double[200][INPUTS];
        for (double[] vector : inputs) {
            for (int i = 0; i < INPUTS; i++) {
                vector[i] = random.nextDouble() * 100;
            }
            int expected = 0;
            for (int a = 1; a < ACTIONS; a++) {
                if (bruteScore(actions.get(a), vector) > bruteScore(actions.get(expected), vector)) {
                    expected = a;
                }
            }
            assertEquals(expected, scorer.select(vector), "Maximum");
            assertEquals(expected, second.select(vector), "deterministisch");
            assertEquals(bruteScore(actions.get(expected), vector), scorer.lastScore(), 1e-12);
        }
        long sink = 0;
        for (int i = 0; i < 20_000; i++) {
            sink += scorer.select(inputs[i % inputs.length]);
        }
        long best = Long.MAX_VALUE;
        for (int i = 0; i < 2_000; i++) {
            double[] vector = inputs[i % inputs.length];
            long t0 = System.nanoTime();
            sink += scorer.select(vector);
            best = Math.min(best, System.nanoTime() - t0);
        }
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        System.out.println("Utility 50x8: best " + best / 1000.0 + " us, load " + load + ", sink " + sink);
        if (cores >= 8 && load >= 0 && load < 0.5 * cores) {
            assertTrue(best < 40_000, "best " + best + " ns >= 40 us");
        }
    }

    @Test
    void geometricMeanCompensatesManyConsiderations() {
        UtilityCurve identity = new UtilityCurve(UtilityCurve.Type.LINEAR, 1, 0, 0);
        List<UtilityAction.Consideration> eight = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            eight.add(new UtilityAction.Consideration(0, 0, 1, identity));
        }
        UtilityScorer scorer = new UtilityScorer(List.of(
                new UtilityAction("many", 0, 1, eight),
                new UtilityAction("one", 0, 1, eight.subList(0, 1))));
        assertEquals(0.5, scorer.score(0, new double[] {0.5}), 1e-12, "nicht 0,5^8");
        assertEquals(0.5, scorer.score(1, new double[] {0.5}), 1e-12);
        assertEquals(0, scorer.select(new double[] {0.5}), "Gleichstand: erste Aktion");
        assertEquals(-1, scorer.select(new double[] {0}), "alles ausgeschlossen");
    }

    @Test
    void curvesAreNormalizedAndRankDominatesScore() {
        for (UtilityCurve.Type type : UtilityCurve.Type.values()) {
            UtilityCurve curve = new UtilityCurve(type, 5, 0.3, 0.1);
            for (int i = -10; i <= 20; i++) {
                double y = curve.apply(i / 10.0);
                assertTrue(y >= 0 && y <= 1, type + " " + y);
            }
        }
        assertEquals(0.25, new UtilityCurve(UtilityCurve.Type.QUADRATIC, 1, 0, 0).apply(0.5), 1e-12);
        assertEquals(0.5, new UtilityCurve(UtilityCurve.Type.LOGISTIC, 10, 0.5, 0).apply(0.5), 1e-12);
        assertEquals(1.0, new UtilityCurve(UtilityCurve.Type.SINE, 1, 0, 0).apply(1.0), 1e-12);
        UtilityScorer scorer = new UtilityScorer(List.of(
                new UtilityAction("idle", 0, 1.0, List.of()),
                new UtilityAction("flee", 1, 0.2, List.of())));
        assertEquals(1, scorer.select(new double[0]));
    }
}

package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link RelightOptimizer} gegen ein bekanntes Ziel-Keylight-Setup (#1815). */
class RelightOptimizerTest {

    private static final double[][] LIGHTS = {{3, 0, 4}, {-4, 2, 2}, {0, 5, -3}};
    private static final double[] TRUE_INTENSITIES = {1.2, 0.5, 0.8};

    /** Gleichmäßig verteilte Punkte auf einer Kugel; Normale = Richtung vom Mittelpunkt. */
    private static double[][] spherePoints(int count) {
        double[][] points = new double[count][3];
        for (int i = 0; i < count; i++) {
            double z = 1 - (2.0 * i + 1) / count;
            double r = Math.sqrt(1 - z * z);
            double phi = i * 2.399963229728653;
            points[i] = new double[] {r * Math.cos(phi), r * Math.sin(phi), z};
        }
        return points;
    }

    private static double[] targetFor(double[][] basis, double[] intensities) {
        double[] target = new double[basis.length];
        for (int i = 0; i < basis.length; i++) {
            for (int k = 0; k < intensities.length; k++) {
                target[i] += intensities[k] * basis[i][k];
            }
        }
        return target;
    }

    @Test
    void recoversKeylightSetupWithinTwoHundredIterationsBelowFivePercentError() {
        double[][] points = spherePoints(120);
        double[][] basis = RelightOptimizer.basisFor(points, points, LIGHTS);
        double[] target = targetFor(basis, TRUE_INTENSITIES);
        double rate = RelightOptimizer.safeLearningRate(basis);

        RelightOptimizer optimizer = new RelightOptimizer(basis, target, new double[] {0.3, 0.3, 0.3}, rate);
        RelightOptimizer.Result result = optimizer.optimize();

        assertTrue(result.converged(), "Optimierer muss konvergieren");
        assertTrue(result.iterations() <= RelightOptimizer.MAX_ITERATIONS,
                "Konvergenz innerhalb von 200 Iterationen, war " + result.iterations());
        assertTrue(result.relativeError() < 0.05, "Farbfehler muss unter 5 % liegen: " + result.relativeError());
    }

    @Test
    void targetAlreadyMatchedStopsWithoutIterations() {
        double[][] points = spherePoints(40);
        double[][] basis = RelightOptimizer.basisFor(points, points, LIGHTS);
        double[] target = targetFor(basis, TRUE_INTENSITIES);

        RelightOptimizer.Result result = new RelightOptimizer(basis, target, TRUE_INTENSITIES, 0.5).optimize();

        assertEquals(0, result.iterations());
        assertTrue(result.converged());
    }

    @Test
    void resultIntensitiesAreDefensiveCopies() {
        double[][] points = spherePoints(20);
        double[][] basis = RelightOptimizer.basisFor(points, points, LIGHTS);
        double[] target = targetFor(basis, TRUE_INTENSITIES);
        RelightOptimizer.Result result = new RelightOptimizer(basis, target, new double[] {0.3, 0.3, 0.3},
                RelightOptimizer.safeLearningRate(basis)).optimize();

        double before = result.intensities()[0];
        result.intensities()[0] = 99;

        assertEquals(before, result.intensities()[0], 0.0);
    }

    @Test
    void rejectsInvalidInput() {
        double[][] points = spherePoints(10);
        double[][] basis = RelightOptimizer.basisFor(points, points, LIGHTS);
        double[] target = targetFor(basis, TRUE_INTENSITIES);
        double[] start = {0.3, 0.3, 0.3};

        assertThrows(IllegalArgumentException.class,
                () -> new RelightOptimizer(basis, new double[10], start, 0.5));
        assertThrows(IllegalArgumentException.class,
                () -> new RelightOptimizer(basis, target, new double[] {0.3}, 0.5));
        assertThrows(IllegalArgumentException.class,
                () -> new RelightOptimizer(basis, target, start, 0));
        assertThrows(IllegalArgumentException.class,
                () -> RelightOptimizer.basisFor(new double[][] {{0, 0, 0}}, new double[][] {{0, 0, 1}},
                        new double[][] {{0, 0, 0}}));
    }

    @Test
    void basisUsesLambertCosineAndInverseSquareFalloff() {
        double[][] basis = RelightOptimizer.basisFor(new double[][] {{0, 0, 0}}, new double[][] {{0, 0, 1}},
                new double[][] {{0, 0, 2}});

        assertEquals(0.25, basis[0][0], 1e-12);
    }
}

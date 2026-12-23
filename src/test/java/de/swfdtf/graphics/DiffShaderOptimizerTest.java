package de.swfdtf.graphics;

import de.swfdtf.graphics.DiffShaderOptimizer.Result;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiffShaderOptimizerTest {

    @Test
    void convergesWithinTwoHundredIterationsToTargetLook() {
        int n = 64;
        double[] source = new double[n];
        double[] target = new double[n];
        for (int i = 0; i < n; i++) {
            source[i] = i / (double) (n - 1);
            target[i] = 1.4 * source[i] + 0.15;
        }
        DiffShaderOptimizer optimizer = new DiffShaderOptimizer(source, target, 0.2);
        Result result = optimizer.optimize();

        assertTrue(result.converged(), "Optimizer nicht konvergiert, Fehler " + result.loss());
        assertTrue(result.loss() < DiffShaderOptimizer.TARGET_LOSS);
        assertTrue(result.iterations() <= DiffShaderOptimizer.MAX_ITERATIONS);
        assertEquals(result.loss(), optimizer.loss(), 0.0);
    }

    @Test
    void identicalImagesNeedNoIteration() {
        double[] image = {0.1, 0.5, 0.9};
        Result result = new DiffShaderOptimizer(image, image.clone(), 0.2).optimize();
        assertEquals(0, result.iterations());
        assertTrue(result.converged());
    }

    @Test
    void rejectsMismatchedImagesAndUnstableLearningRate() {
        assertThrows(IllegalArgumentException.class,
                () -> new DiffShaderOptimizer(new double[2], new double[3], 0.2));
        assertThrows(IllegalArgumentException.class,
                () -> new DiffShaderOptimizer(new double[2], new double[2], 0.9));
    }
}

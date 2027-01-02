package de.swfdtf.assets;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link ByteLoadProgressEstimator} ({@code #5696}). */
class ByteLoadProgressEstimatorTest {

    /** Akzeptanz: Fortschritt verläuft linear zu erwarteten Bytes/Kosten statt zur Assetanzahl. */
    @Test
    void progressScalesLinearlyWithBytesAndDecodeCost() {
        ByteLoadProgressEstimator estimator = new ByteLoadProgressEstimator();
        estimator.register("small1", 10_000L, 1.0);
        estimator.register("small2", 10_000L, 1.0);
        estimator.register("huge", 980_000L, 1.0);

        assertEquals(0.0, estimator.progress(), 1e-9);

        // 2 von 3 Assets erledigt, aber nur 2 % der Bytes -> Fortschritt ist 0.02, nicht 0.67.
        estimator.markCompleted("small1");
        estimator.markCompleted("small2");
        assertEquals(0.02, estimator.progress(), 1e-6);

        // Hälfte des großen Assets gelesen -> linear auf 0.51.
        estimator.reportBytesLoaded("huge", 490_000L);
        assertEquals(0.51, estimator.progress(), 1e-6);

        // Vollständig abgeschlossen -> exakt 1.0.
        estimator.markCompleted("huge");
        assertEquals(1.0, estimator.progress(), 1e-9);
    }

    @Test
    void decodeWeightIncreasesContributionAndProgressIsMonotonic() {
        ByteLoadProgressEstimator estimator = new ByteLoadProgressEstimator();
        estimator.register("raw", 100L, 1.0);
        estimator.register("compressed", 100L, 3.0);

        estimator.markCompleted("raw");
        assertEquals(0.25, estimator.progress(), 1e-6);

        estimator.reportBytesLoaded("compressed", 50L);
        double mid = estimator.progress();
        assertEquals(0.625, mid, 1e-6);
        assertTrue(estimator.progress() >= mid);

        estimator.markCompleted("compressed");
        assertEquals(1.0, estimator.progress(), 1e-9);
    }
}

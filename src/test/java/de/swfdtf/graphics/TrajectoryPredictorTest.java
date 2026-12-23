package de.swfdtf.graphics;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@code #1151}: Vorhersage von Wurfbahnen mit Abprallern.
 */
class TrajectoryPredictorTest {

    private static final double DT = 1.0 / 60.0;

    @Test
    @DisplayName("#1151 vorhergesagter Auftreffpunkt stimmt exakt mit dem echten Projektiltreffer überein")
    void predictedImpactMatchesRealProjectileExactly() {
        TrajectoryPredictor world = new TrajectoryPredictor(0.0, -9.8, 0.0, -20.0, 20.0, 0.6);
        double[] start = {0.0, 10.0, 6.0, 4.0};
        Optional<TrajectoryPredictor.Impact> predicted =
                world.predictFirstFloorImpact(start[0], start[1], start[2], start[3], DT, 2000);
        assertTrue(predicted.isPresent());

        TrajectoryPredictor.Projectile real = world.launch(start[0], start[1], start[2], start[3]);
        int stepIndex = 0;
        double hitX = Double.NaN;
        double hitY = Double.NaN;
        while (stepIndex < 2000) {
            real.step(DT);
            stepIndex++;
            if (real.lastStepHitFloor()) {
                hitX = real.x();
                hitY = real.y();
                break;
            }
        }
        assertEquals(predicted.get().x(), hitX, 0.0);
        assertEquals(predicted.get().y(), hitY, 0.0);
        assertEquals(predicted.get().step(), stepIndex);
    }

    @Test
    @DisplayName("#1151 ohne Abpraller stimmt die Vorhersage mit der analytischen Wurfweite überein")
    void predictionMatchesAnalyticRangeWithoutBounces() {
        TrajectoryPredictor world = new TrajectoryPredictor(0.0, -10.0, 0.0, -1000.0, 1000.0, 0.0);
        Optional<TrajectoryPredictor.Impact> impact =
                world.predictFirstFloorImpact(0.0, 20.0, 5.0, 0.0, DT, 2000);
        assertTrue(impact.isPresent());
        double expectedRange = 5.0 * Math.sqrt(2.0 * 20.0 / 10.0);
        assertEquals(expectedRange, impact.get().x(), 2.0 * 5.0 * DT);
    }

    @Test
    @DisplayName("#1151 Abpraller an der Wand werden gezählt und verändern die Bahn")
    void wallBouncesAreCounted() {
        TrajectoryPredictor world = new TrajectoryPredictor(0.0, -10.0, 0.0, -1.0, 1.0, 1.0);
        Optional<TrajectoryPredictor.Impact> impact =
                world.predictFirstFloorImpact(0.0, 5.0, 3.0, 0.0, DT, 2000);
        assertTrue(impact.isPresent());
        assertTrue(impact.get().bounces() > 0, "Wand muss mindestens einmal abprallen");
        assertTrue(impact.get().x() <= 1.0 && impact.get().x() >= -1.0);
    }

    @Test
    @DisplayName("#1151 ungültige Schrittanzahl wird abgelehnt")
    void invalidStepCountIsRejected() {
        TrajectoryPredictor world = new TrajectoryPredictor(0.0, -10.0, 0.0, -1.0, 1.0, 0.5);
        assertThrows(IllegalArgumentException.class,
                () -> world.predictFirstFloorImpact(0.0, 5.0, 0.0, 0.0, DT, 0));
    }
}

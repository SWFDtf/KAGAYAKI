package de.swfdtf.state;

import de.swfdtf.math.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5058}: Korrektur von 20 cm wird über 100 ms ohne Ruck exponentiell geglättet dargestellt,
 * während der Simulationszustand exakt bleibt.
 */
class ErrorSmootherTest {

    @Test
    void smooths20CmCorrectionOver100MsWithoutJerkWhileKeepingSimulationExact() {
        Vec3 initial = new Vec3(1.0, 0.0, 0.0);
        Vec3 corrected = new Vec3(1.20, 0.0, 0.0); // 20 cm Korrektur
        ErrorSmoother smoother = new ErrorSmoother(initial);

        smoother.onReconciliation(initial, corrected);

        // Simulationszustand sofort exakt, visuelle Position ohne Sprung
        assertEquals(corrected, smoother.simulatedPosition());
        assertEquals(initial, smoother.visualPosition());
        assertEquals(0.20, smoother.currentOffset().length(), 1.0e-9);

        double dt = 1.0 / 60.0; // 6 Frames = 100 ms
        Vec3 prevVisual = smoother.visualPosition();
        double prevStep = Double.POSITIVE_INFINITY;

        for (int frame = 1; frame <= 6; frame++) {
            Vec3 vis = smoother.update(dt);
            assertEquals(corrected, smoother.simulatedPosition(), "Simulationszustand darf nicht verfälscht werden");

            double stepDist = vis.sub(prevVisual).length();
            assertTrue(stepDist > 0.0, "Visuelle Position muss sich auf das Ziel zubewegen");
            assertTrue(stepDist < 0.09, "Einzel-Frame-Schritt darf kein Ruck sein: " + stepDist);
            assertTrue(stepDist < prevStep, "Exponentielles Abklingen erfordert streng abnehmende Schritte");
            assertTrue(vis.x() > prevVisual.x() && vis.x() <= corrected.x(), "Monotone Annäherung ohne Überschwingen");

            prevStep = stepDist;
            prevVisual = vis;
        }

        double remainingAfter100Ms = corrected.sub(smoother.visualPosition()).length();
        assertTrue(remainingAfter100Ms < 0.01,
                "Nach 100 ms müssen > 95 % der 20-cm-Korrektur abgebaut sein, Rest: " + remainingAfter100Ms);

        // Nach weiteren 200 ms komplett auf Null abgeklungen
        for (int frame = 0; frame < 12; frame++) {
            smoother.update(dt);
        }
        assertEquals(Vec3.ZERO, smoother.currentOffset());
        assertEquals(corrected, smoother.visualPosition());
    }

    @Test
    void keepsSmoothingIndependentWhileMovingAndSnapsOnTeleport() {
        ErrorSmoother smoother = new ErrorSmoother(Vec3.ZERO);
        smoother.onReconciliation(Vec3.ZERO, new Vec3(0.15, 0.0, 0.0));

        // Entität läuft weiter, während der Fehler abklingt
        smoother.setSimulatedPosition(new Vec3(0.25, 0.0, 0.0));
        assertEquals(new Vec3(0.25, 0.0, 0.0), smoother.simulatedPosition());
        Vec3 vis = smoother.update(0.022); // genau 1 Halbwertszeit
        assertEquals(0.075, smoother.currentOffset().length(), 1.0e-6);
        assertEquals(0.175, vis.x(), 1.0e-6);

        // Großer Teleport (>= snapDistance 2,0 m) springt sofort
        smoother.onReconciliation(new Vec3(0.25, 0.0, 0.0), new Vec3(10.0, 0.0, 0.0));
        assertEquals(Vec3.ZERO, smoother.currentOffset());
        assertEquals(new Vec3(10.0, 0.0, 0.0), smoother.visualPosition());
    }

    @Test
    void rejectsInvalidConfigAndNegativeDt() {
        assertThrows(IllegalArgumentException.class, () -> new ErrorSmoother.Config(0.0, 2.0, 1e-4));
        assertThrows(IllegalArgumentException.class, () -> new ErrorSmoother.Config(0.02, -1.0, 1e-4));
        ErrorSmoother smoother = new ErrorSmoother(Vec3.ZERO);
        assertThrows(IllegalArgumentException.class, () -> smoother.update(-0.01));
    }
}

package de.swfdtf.graphics;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@code #1185}: Rutsch- und Drift-Vektorsteuerung sowie elastische Stöße.
 */
class SkidDynamics2DTest {

    @Test
    @DisplayName("#1185 elastischer Stoß gleicher Massen überträgt Geschwindigkeiten entlang der Stoßnormalen exakt")
    void equalMassCollisionSwapsNormalComponentsExactly() {
        double[] va = {2.0, 1.0};
        double[] vb = {-1.0, 0.5};
        SkidDynamics2D.elasticCollision(va, vb, 1.0, 1.0, 1.0, 0.0);
        assertEquals(-1.0, va[0], 1.0e-12, "Normalkomponente von A wird zu B's alter Normalkomponente");
        assertEquals(2.0, vb[0], 1.0e-12, "Normalkomponente von B wird zu A's alter Normalkomponente");
        assertEquals(1.0, va[1], 1.0e-12, "Tangentialkomponente bleibt erhalten");
        assertEquals(0.5, vb[1], 1.0e-12, "Tangentialkomponente bleibt erhalten");
    }

    @Test
    @DisplayName("#1185 Stoß mit ungleichen Massen erhält Impuls und kinetische Energie")
    void unequalMassCollisionConservesMomentumAndEnergy() {
        double[] va = {3.0, 0.0};
        double[] vb = {-1.0, 0.0};
        double massA = 2.0;
        double massB = 5.0;
        double momentumBefore = massA * va[0] + massB * vb[0];
        double energyBefore = 0.5 * massA * va[0] * va[0] + 0.5 * massB * vb[0] * vb[0];
        SkidDynamics2D.elasticCollision(va, vb, massA, massB, 1.0, 0.0);
        double momentumAfter = massA * va[0] + massB * vb[0];
        double energyAfter = 0.5 * massA * va[0] * va[0] + 0.5 * massB * vb[0] * vb[0];
        assertEquals(momentumBefore, momentumAfter, 1.0e-9);
        assertEquals(energyBefore, energyAfter, 1.0e-9);
    }

    @Test
    @DisplayName("#1185 seitlicher Halt baut den Drift-Winkel ab, Längsgeschwindigkeit bleibt erhalten")
    void lateralGripDecaysDriftWhileKeepingForwardSpeed() {
        double[] v = SkidDynamics2D.applyLateralGrip(3.0, 4.0, 1.0, 0.0, 2.0, 1.0, null);
        assertEquals(3.0, v[0], 1.0e-12);
        assertEquals(4.0 * Math.exp(-2.0), v[1], 1.0e-12);
        assertEquals(Math.atan2(4.0, 3.0), SkidDynamics2D.driftAngle(3.0, 4.0, 1.0, 0.0), 1.0e-12);
        double[] grippy = SkidDynamics2D.applyLateralGrip(3.0, 4.0, 1.0, 0.0, 1.0e6, 1.0, null);
        assertTrue(SkidDynamics2D.driftAngle(grippy[0], grippy[1], 1.0, 0.0) < 1.0e-9);
    }
}

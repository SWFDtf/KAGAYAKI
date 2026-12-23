package de.swfdtf.graphics;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@code #1148}: Passanten-Ausweichen mit tangentialen Umgehungskräften.
 */
class PersonalSpaceAvoider2DTest {

    private static final int GROUP = 20;

    @Test
    @DisplayName("#1148 zwei Gruppen zu je 20 Figuren durchqueren den Korridor ohne Deadlock")
    void twoOpposingGroupsCrossCorridorWithoutDeadlock() {
        PersonalSpaceAvoider2D sim = corridorScenario(5.0);
        double midline = 15.0;
        boolean allCrossed = false;
        for (int step = 0; step < 1500 && !allCrossed; step++) {
            sim.step(0.02);
            allCrossed = allPastMidline(sim, midline);
        }
        assertTrue(allCrossed, "Alle Figuren müssen die Korridormitte innerhalb von 30 s passieren");
    }

    @Test
    @DisplayName("#1148 nach 60 s stehen fast alle Figuren in der Zielzone")
    void crowdReachesGoalZoneAfterSixtySeconds() {
        PersonalSpaceAvoider2D sim = corridorScenario(5.0);
        for (int step = 0; step < 3000; step++) {
            sim.step(0.02);
        }
        int arrived = 0;
        for (int i = 0; i < sim.agentCount(); i++) {
            if (sim.isAtGoal(i, 2.0)) {
                arrived++;
            }
        }
        assertTrue(arrived >= 38, "Erwartet mindestens 38 von 40 Figuren in der Zielzone, war " + arrived);
    }

    @Test
    @DisplayName("#1148 Parameter außerhalb des gültigen Bereichs werden abgelehnt")
    void invalidParametersAreRejected() {
        double[] one = {0.0};
        assertThrows(IllegalArgumentException.class,
                () -> new PersonalSpaceAvoider2D(one, new double[] {0.0, 1.0}, one, one, 0.3, 1.0, 1.0, 0, 5));
        assertThrows(IllegalArgumentException.class,
                () -> new PersonalSpaceAvoider2D(one, one, one, one, 0.3, 0.5, 1.0, 0, 5));
        assertThrows(IllegalArgumentException.class,
                () -> new PersonalSpaceAvoider2D(one, one, one, one, 0.3, 1.0, 1.0, 0, 0.5));
    }

    private static PersonalSpaceAvoider2D corridorScenario(double width) {
        int n = 2 * GROUP;
        double spacingX = 1.0;
        double spacingY = 0.9;
        double startY = width / 2.0 - 2.0 * spacingY;
        double[] x = new double[n];
        double[] y = new double[n];
        double[] gx = new double[n];
        double[] gy = new double[n];
        for (int i = 0; i < GROUP; i++) {
            x[i] = -(i % 4) * spacingX - 1.0;
            y[i] = startY + (i / 4) * spacingY;
            gx[i] = 35.0;
            gy[i] = y[i];
        }
        for (int i = GROUP; i < n; i++) {
            int k = i - GROUP;
            x[i] = 31.0 + (k % 4) * spacingX;
            y[i] = startY + (k / 4) * spacingY;
            gx[i] = -5.0;
            gy[i] = y[i];
        }
        return new PersonalSpaceAvoider2D(x, y, gx, gy, 0.3, 1.2, 1.5, 0.0, width);
    }

    private static boolean allPastMidline(PersonalSpaceAvoider2D sim, double midline) {
        for (int i = 0; i < GROUP; i++) {
            if (sim.x(i) < midline) {
                return false;
            }
        }
        for (int i = GROUP; i < 2 * GROUP; i++) {
            if (sim.x(i) > midline) {
                return false;
            }
        }
        return true;
    }
}

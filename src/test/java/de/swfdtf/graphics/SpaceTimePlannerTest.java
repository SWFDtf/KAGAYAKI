package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link SpaceTimePlanner} (Ziel {@code #1214}). */
class SpaceTimePlannerTest {

    /** Strahl 1 blockiert Zelle 5 bis t=8, Strahl 2 blockiert Zelle 8 zwischen t=9 und t=12. */
    private static boolean hazard(double px, double py, double t) {
        boolean beamOne = px >= 5 && px < 6 && t < 8;
        boolean beamTwo = px >= 8 && px < 9 && t >= 9 && t < 12;
        return beamOne || beamTwo;
    }

    /** Spielt den Plan kontinuierlich ab und prüft jeden Zeitpunkt gegen die Gefahrenzone. */
    private static void assertNoContact(List<SpaceTimePlanner.Step> steps, SpaceTimePlanner.Hazard hazard) {
        int x = 0;
        int y = 0;
        double t = 0;
        for (SpaceTimePlanner.Step step : steps) {
            double startT = t;
            int endX = step.x();
            int endY = step.y();
            for (int k = 0; k <= 400; k++) {
                double s = k / 400.0;
                double px = x + 0.5 + (endX - x) * s;
                double py = y + 0.5 + (endY - y) * s;
                assertFalse(hazard.blocks(px, py, startT + s), "Berührung bei t=" + (startT + s));
            }
            x = endX;
            y = endY;
            t = step.t();
        }
    }

    /** Der Plan wartet vor dem Strahl und sprintet danach; er trifft keine Gefahrenzone. */
    @Test
    void planUsesWaitAndSprintAndAvoidsBothBeams() {
        Optional<List<SpaceTimePlanner.Step>> plan =
                SpaceTimePlanner.plan(10, 1, 0, 0, 9, 0, 60, SpaceTimePlannerTest::hazard);
        assertTrue(plan.isPresent(), "Pfad erwartet");
        List<SpaceTimePlanner.Step> steps = plan.get();
        assertTrue(steps.stream().anyMatch(s -> s.move() == SpaceTimePlanner.Move.WAIT), "Abwarten erwartet");
        assertTrue(steps.stream().anyMatch(s -> s.move() == SpaceTimePlanner.Move.SPRINT), "Sprint erwartet");
        SpaceTimePlanner.Step last = steps.get(steps.size() - 1);
        assertEquals(9, last.x());
        assertEquals(0, last.y());
        assertNoContact(steps, SpaceTimePlannerTest::hazard);
    }

    /** Ohne Gefahr wird der Weg mit Sprints in minimaler Zeit zurückgelegt. */
    @Test
    void freeCorridorIsCrossedWithSprintsOnly() {
        Optional<List<SpaceTimePlanner.Step>> plan =
                SpaceTimePlanner.plan(10, 1, 0, 0, 8, 0, 20, (px, py, t) -> false);
        assertTrue(plan.isPresent());
        assertEquals(4, plan.get().size(), "Acht Zellen mit Sprints benötigen vier Ticks");
        assertTrue(plan.get().stream().allMatch(s -> s.move() == SpaceTimePlanner.Move.SPRINT));
    }

    /** Ist das Ziel dauerhaft gesperrt, gibt es keinen Pfad. */
    @Test
    void permanentlyBlockedGoalYieldsNoPlan() {
        Optional<List<SpaceTimePlanner.Step>> plan =
                SpaceTimePlanner.plan(5, 1, 0, 0, 4, 0, 30, (px, py, t) -> px >= 4 && px < 5);
        assertFalse(plan.isPresent());
    }
}

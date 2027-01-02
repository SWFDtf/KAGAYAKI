package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link TacticalUtilityAi} ({@code #3057}): Bewertung nach Schadenserwartung, eigener Deckung,
 * Heilbedarf und Fokus-Feuer auf geschwächte Helden; bei gleichem Seed deterministisch in unter 10 ms pro Einheit.
 */
@Timeout(30)
class TacticalUtilityAiTest {

    @Test
    void choosesFocusFireOnWeakenedHeroAndPrefersCover() {
        TacticalGridSolver solver = new TacticalGridSolver(12, 12);
        TacticalLineOfSight los = new TacticalLineOfSight(12, 12);
        // Deckung rechts von (5, 5) bei (4, 5) hilft gegen Ziele im Westen
        los.setCover(4, 5, TacticalLineOfSight.CoverType.HALF);

        TacticalUtilityAi ai = new TacticalUtilityAi();
        TacticalUtilityAi.ActorState archer = new TacticalUtilityAi.ActorState(
                "ENEMY_ARCHER", 6, 5, 10, 10, 5, 4, 10, 0, false, TacticalLineOfSight.Facing.WEST);
        List<TacticalUtilityAi.TargetState> heroes = List.of(
                new TacticalUtilityAi.TargetState("HEALTHY", 2, 4, 14, 14, TacticalLineOfSight.Facing.EAST),
                new TacticalUtilityAi.TargetState("WEAKENED", 2, 5, 4, 14, TacticalLineOfSight.Facing.EAST));

        TacticalUtilityAi.MovePlan plan = ai.chooseMove(archer, heroes, List.of(), solver, los, 3057L);

        assertEquals(TacticalUtilityAi.PlanAction.ATTACK, plan.action());
        assertEquals("WEAKENED", plan.targetId(), "KI muss geschwächten Helden fokussieren");
        assertTrue(plan.focusScore() > 0.0);
        assertEquals(new TacticalGridSolver.Cell(5, 5), plan.destination(),
                "KI muss das Feld hinter der halben Deckung bevorzugen");
        assertTrue(plan.coverScore() > 0.0);
    }

    @Test
    void woundedHealerPrioritizesHealingOverWeakAttack() {
        TacticalGridSolver solver = new TacticalGridSolver(12, 12);
        TacticalLineOfSight los = new TacticalLineOfSight(12, 12);
        TacticalUtilityAi ai = new TacticalUtilityAi();

        TacticalUtilityAi.ActorState cleric = new TacticalUtilityAi.ActorState(
                "ENEMY_CLERIC", 6, 6, 2, 12, 2, 2, 20, 8, true, TacticalLineOfSight.Facing.WEST);
        List<TacticalUtilityAi.TargetState> heroes = List.of(
                new TacticalUtilityAi.TargetState("KNIGHT", 4, 6, 14, 14, TacticalLineOfSight.Facing.EAST));

        TacticalUtilityAi.MovePlan plan = ai.chooseMove(cleric, heroes, List.of(), solver, los, 99L);

        assertEquals(TacticalUtilityAi.PlanAction.HEAL, plan.action());
        assertEquals("ENEMY_CLERIC", plan.targetId());
        assertTrue(plan.healScore() > 0.0);
    }

    @Test
    void deterministicForSameSeedAndCompletesUnderTenMillisecondsPerUnit() {
        TacticalGridSolver solver = new TacticalGridSolver(12, 12);
        TacticalLineOfSight los = new TacticalLineOfSight(12, 12);
        los.setCover(5, 3, TacticalLineOfSight.CoverType.HALF);
        los.setCover(6, 7, TacticalLineOfSight.CoverType.FULL);
        solver.setTerrain(6, 7, 0);

        TacticalUtilityAi ai = new TacticalUtilityAi();
        TacticalUtilityAi.ActorState unit = new TacticalUtilityAi.ActorState(
                "RAIDER_1", 8, 5, 6, 6, 4, 3, 40, 0, false, TacticalLineOfSight.Facing.WEST);
        List<TacticalUtilityAi.TargetState> heroes = List.of(
                new TacticalUtilityAi.TargetState("KNIGHT", 3, 2, 14, 14, TacticalLineOfSight.Facing.EAST),
                new TacticalUtilityAi.TargetState("ARCHER", 4, 5, 5, 9, TacticalLineOfSight.Facing.EAST),
                new TacticalUtilityAi.TargetState("MAGE", 3, 8, 8, 8, TacticalLineOfSight.Facing.EAST));

        TacticalUtilityAi.MovePlan first = ai.chooseMove(unit, heroes, List.of(), solver, los, 12345L);
        TacticalUtilityAi.MovePlan second = ai.chooseMove(unit, heroes, List.of(), solver, los, 12345L);
        assertEquals(first, second, "Gleicher Seed muss exakt denselben Zug liefern");

        // Warmup und Zeitmessung (< 10 ms pro Einheit)
        for (int i = 0; i < 10; i++) {
            ai.chooseMove(unit, heroes, List.of(), solver, los, 12345L + i);
        }
        long worstNanos = 0;
        for (int i = 0; i < 20; i++) {
            long t0 = System.nanoTime();
            TacticalUtilityAi.MovePlan run = ai.chooseMove(unit, heroes, List.of(), solver, los, 12345L);
            long elapsed = System.nanoTime() - t0;
            assertEquals(first, run);
            worstNanos = Math.max(worstNanos, elapsed);
        }
        assertTrue(worstNanos < 10_000_000L, "Zugplanung überschritt 10 ms: " + (worstNanos / 1_000_000.0) + " ms");
    }
}

package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #4025}: derselbe {@link SkillAction}-Handler liefert in Turn-Based und ATB identische Resultate. */
class CombatEngineTest {

    /** Geteilter Schadens-Skill: ganzzahlige Formel, Krit über den aktionseigenen Zufallsstrom. */
    static final SkillAction STRIKE = (ctx, action) -> {
        Combatant actor = ctx.combatant(action.actorId());
        Combatant target = ctx.combatant(action.targetId());
        SeededRandom rng = ctx.random(action);
        long base = Math.max(1, actor.stat(Combatant.ATTACK) * 120 / 100 - target.stat(Combatant.DEFENSE) / 2);
        long variance = rng.nextIntInclusive(-3, 3);
        boolean crit = rng.nextInt(100) < 20;
        long damage = Math.max(1, (base + variance) * (crit ? 150 : 100) / 100);
        ctx.dealDamage(action, target, damage, crit);
    };

    /** Statuswirkung plus Stat-Modifier (Integration mit {@link StatContainer}). */
    static final SkillAction GUARD = (ctx, action) -> {
        Combatant actor = ctx.combatant(action.actorId());
        actor.stats().addModifier(Combatant.DEFENSE, new StatModifier("guard", ModifierLayer.ADDITIVE_PERCENT, 1.0));
        ctx.applyStatus(action, actor, "guarded");
    };

    static final SkillAction VENOM = (ctx, action) -> {
        Combatant target = ctx.combatant(action.targetId());
        ctx.dealDamage(action, target, 2 + ctx.random(action).nextInt(3), false);
        ctx.applyStatus(action, target, "poisoned");
    };

    static final CombatEngine.ActionSelector AI = (ctx, actor) -> {
        if (actor.hp() * 100 < actor.stat(Combatant.HP) * 35 && !actor.statuses().contains("guarded")) {
            return new CombatEngine.Intent("guard", actor.id());
        }
        Combatant target = ctx.combatants().stream()
                .filter(c -> c.alive() && c.team() != actor.team())
                .min(Comparator.comparingLong(Combatant::hp).thenComparing(Combatant::id))
                .orElseThrow();
        String skill = actor.id().startsWith("snake") && actor.actionCount() % 3 == 0 ? "venom" : "strike";
        return new CombatEngine.Intent(skill, target.id());
    };

    private static ActionDispatcher dispatcher() {
        return new ActionDispatcher().register("strike", STRIKE).register("guard", GUARD).register("venom", VENOM);
    }

    private static List<Combatant> party(double heroSpeed, double mageSpeed, double snakeSpeed, double wolfSpeed) {
        List<Combatant> list = new ArrayList<>();
        list.add(new Combatant("hero", 0, 120, 18, 8, heroSpeed));
        list.add(new Combatant("mage", 0, 70, 24, 3, mageSpeed));
        list.add(new Combatant("snake", 1, 90, 14, 6, snakeSpeed));
        list.add(new Combatant("wolf", 1, 110, 17, 5, wolfSpeed));
        return list;
    }

    private static CombatEngine.CombatResult fight(CombatMode mode, long seed, double... speeds) {
        CombatEngine engine = new CombatEngine(mode, seed, dispatcher(), AI,
                party(speeds[0], speeds[1], speeds[2], speeds[3]));
        return engine.run(10_000);
    }

    private static List<CombatEvent> timeless(List<CombatEvent> events) {
        return events.stream().map(CombatEvent::withoutTime).toList();
    }

    @Test
    void sameSkillHandlerYieldsIdenticalDamageAndStateInTurnBasedAndAtbMode() {
        // Gleiche Geschwindigkeiten: ATB-Leisten füllen sich gleichzeitig, die Initiative-Queue hat dieselbe Ordnung.
        boolean sawCrit = false;
        boolean sawGuard = false;
        boolean sawVenom = false;
        for (long seed = 4025; seed < 4045; seed++) {
            CombatEngine.CombatResult turn = fight(CombatMode.TURN_BASED, seed, 50, 50, 50, 50);
            CombatEngine.CombatResult atb = fight(CombatMode.ATB, seed, 50, 50, 50, 50);

            assertTrue(turn.actions() > 10, "nichttrivialer Kampf: " + turn.actions());
            assertTrue(turn.winningTeam() >= 0, "Kampf entschieden");
            assertEquals(timeless(turn.events()), timeless(atb.events()), "identische Schadensfolge, Seed " + seed);
            assertEquals(turn.finalHp(), atb.finalHp(), "identische Lebenspunkte");
            assertEquals(turn.statuses(), atb.statuses(), "identische Statuseffekte");
            assertEquals(turn.winningTeam(), atb.winningTeam());
            assertEquals(turn.actions(), atb.actions());
            sawCrit |= turn.events().stream().anyMatch(CombatEvent::critical);
            sawGuard |= turn.events().stream().anyMatch(e -> "guarded".equals(e.status()));
            sawVenom |= turn.events().stream().anyMatch(e -> "poisoned".equals(e.status()));
        }
        assertTrue(sawCrit && sawGuard && sawVenom, "alle Handler-Pfade abgedeckt");
    }

    @Test
    void eachModeIsDeterministicWithDifferentSpeedsAndHandlerResultsArePureInBothModes() {
        double[] speeds = {70, 45, 90, 30};
        for (CombatMode mode : CombatMode.values()) {
            CombatEngine.CombatResult first = fight(mode, 99L, speeds);
            CombatEngine.CombatResult second = fight(mode, 99L, speeds);
            assertEquals(first, second, "Modus " + mode + " ist deterministisch");
            assertNotEquals(first.events(), fight(mode, 100L, speeds).events(), "Seed wirkt");
        }
        CombatEngine.CombatResult turn = fight(CombatMode.TURN_BASED, 99L, speeds);
        CombatEngine.CombatResult atb = fight(CombatMode.ATB, 99L, speeds);
        assertNotEquals(timeless(turn.events()), timeless(atb.events()), "Reihenfolge unterscheidet sich je Modus");

        // Der erste Schlag jedes Akteurs trifft in beiden Modi mit identischem Zufallsstrom: gleicher Krit-Wurf.
        for (String actor : List.of("hero", "mage", "wolf")) {
            CombatEvent t = turn.events().stream().filter(e -> e.actorId().equals(actor)).findFirst().orElseThrow();
            CombatEvent a = atb.events().stream().filter(e -> e.actorId().equals(actor)).findFirst().orElseThrow();
            assertEquals(t.critical(), a.critical(), actor);
        }
    }

    @Test
    void stateMachineVisitsAllPhasesInOrder() {
        CombatEngine engine = new CombatEngine(CombatMode.ATB, 1L, dispatcher(), AI, party(40, 40, 40, 40));
        assertEquals(CombatPhase.SETUP, engine.phase());
        assertEquals(CombatPhase.CHECK_VICTORY, engine.step());
        assertEquals(CombatPhase.TURN_OR_TICK, engine.step());
        assertEquals(CombatPhase.ACTION_RESOLVE, engine.step());
        assertEquals(25, engine.time(), "1000 / 40 = 25 ATB-Ticks bis zur ersten Aktion");
        assertEquals(CombatPhase.CHECK_VICTORY, engine.step());
        CombatEngine.CombatResult result = engine.run(10_000);
        assertEquals(CombatPhase.FINISHED, engine.phase());
        assertTrue(result.finalHp().entrySet().stream().anyMatch(e -> e.getValue() == 0));
    }
}

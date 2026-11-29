package de.swfdtf.ai;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GOAP-BitSet-A*-Planer ({@code #4425}).
 */
class GoapPlannerTest {

    private static final String[] LOCATIONS = {"forest", "mine", "forge", "arena", "market", "camp"};

    /** Handwerks-/Kampf-Szenario mit 40 Aktionen; {@code offset} verschiebt alle Bits (BitSet-Erweiterung). */
    private static final class Scenario {
        final int offset;
        final List<GoapAction> actions = new ArrayList<>();
        int bitCount;

        Scenario(int offset) {
            this.offset = offset;
            int forest = bit(0);
            int mine = bit(1);
            int forge = bit(2);
            int arena = bit(3);
            int market = bit(4);
            int camp = bit(5);
            int[] locs = {forest, mine, forge, arena, market, camp};
            int axe = bit(6);
            int pickaxe = bit(7);
            int wood = bit(8);
            int ore = bit(9);
            int coal = bit(10);
            int ingot = bit(11);
            int handle = bit(12);
            int blade = bit(13);
            int sword = bit(14);
            int money = bit(15);
            int enemyDead = bit(16);
            int weakened = bit(17);
            int magic = bit(18);
            int potion = bit(19);
            int[] costs = {2, 2, 2, 2, 2, 3};
            for (int i = 0; i < locs.length; i++) {
                GoapState eff = new GoapState();
                for (int j = 0; j < locs.length; j++) {
                    eff.set(locs[j], i == j);
                }
                add("goto_" + LOCATIONS[i], costs[i], new GoapState(), eff);
            }
            add("chop_wood", 3, pre(forest, axe), eff(wood));
            add("carve_handle", 1, pre(wood), new GoapState().set(handle, true).set(wood, false));
            add("mine_ore", 3, pre(mine, pickaxe), eff(ore));
            add("mine_coal", 3, pre(mine, pickaxe), eff(coal));
            add("smelt", 2, pre(forge, ore, coal),
                    new GoapState().set(ingot, true).set(ore, false).set(coal, false));
            add("forge_blade", 3, pre(forge, ingot), new GoapState().set(blade, true).set(ingot, false));
            add("assemble_sword", 1, pre(blade, handle),
                    new GoapState().set(sword, true).set(blade, false).set(handle, false));
            add("attack", 2, pre(arena, sword), eff(enemyDead));
            add("work_market", 20, pre(market), eff(money));
            add("buy_sword", 1, pre(market, money), new GoapState().set(sword, true).set(money, false));
            add("punch", 12, pre(arena), eff(weakened));
            add("finish_barehanded", 13, pre(arena, weakened), eff(enemyDead));
            add("buy_coal", 1, pre(market, money), new GoapState().set(coal, true).set(money, false));
            add("buy_axe", 1, pre(market, money), new GoapState().set(axe, true).set(money, false));
            add("sell_ore", 15, pre(market, ore), new GoapState().set(money, true).set(ore, false));
            add("cast_fireball", 1, pre(arena, magic), eff(enemyDead));
            add("drink_potion", 1, pre(potion), eff(magic));
            add("rest_camp", 1, pre(camp), new GoapState());
            int filler = 20;
            while (actions.size() < 40) {
                int unobtainable = bit(filler + 20);
                add("ritual_" + filler, 1, pre(unobtainable), eff(bit(filler)));
                filler++;
            }
            bitCount = offset + filler + 21;
        }

        int bit(int b) {
            return offset + b;
        }

        GoapState start() {
            return new GoapState().set(bit(6), true).set(bit(7), true).set(bit(5), true);
        }

        GoapState goal() {
            return new GoapState().set(bit(16), true);
        }

        private void add(String name, int cost, GoapState pre, GoapState eff) {
            actions.add(new GoapAction(name, cost, pre, eff));
        }

        private static GoapState pre(int... bits) {
            GoapState s = new GoapState();
            for (int b : bits) {
                s.set(b, true);
            }
            return s;
        }

        private static GoapState eff(int b) {
            return new GoapState().set(b, true);
        }
    }

    @Test
    void solvesTwelveStepCraftingCombatScenarioWithFortyActionsOptimallyUnderPointTwoMilliseconds() {
        Scenario scenario = new Scenario(0);
        assertEquals(40, scenario.actions.size());
        GoapPlanner planner = new GoapPlanner(scenario.actions);
        int optimum = uniformCostOptimum(scenario);
        for (GoapPlanner.Direction direction : GoapPlanner.Direction.values()) {
            GoapPlan plan = planner.plan(scenario.start(), scenario.goal(), direction).orElseThrow();
            assertEquals(12, plan.actions().size(), direction + ": " + names(plan));
            assertEquals(optimum, plan.cost(), direction + " optimal");
            assertEquals(26, plan.cost());
            assertTrue(simulate(scenario, plan), direction + ": Plan ausführbar und erreicht das Ziel");
        }
        for (GoapPlanner.Direction direction : GoapPlanner.Direction.values()) {
            long best = Long.MAX_VALUE;
            for (int i = 0; i < 3_000; i++) {
                long t0 = System.nanoTime();
                planner.plan(scenario.start(), scenario.goal(), direction);
                best = Math.min(best, System.nanoTime() - t0);
            }
            System.out.println("GOAP " + direction + ": bester Lauf " + best / 1000.0 + " us");
            if (direction == GoapPlanner.Direction.BACKWARD) {
                assertTrue(best < 200_000L, direction + ": " + best + " ns >= 0,2 ms");
            }
        }
    }

    @Test
    void extendedBitSetStatesBeyondSixtyFourBitsYieldTheSamePlan() {
        Scenario narrow = new Scenario(0);
        Scenario wide = new Scenario(100);
        assertTrue(wide.bitCount > 128);
        GoapPlan a = new GoapPlanner(narrow.actions)
                .plan(narrow.start(), narrow.goal(), GoapPlanner.Direction.BACKWARD).orElseThrow();
        GoapPlan b = new GoapPlanner(wide.actions)
                .plan(wide.start(), wide.goal(), GoapPlanner.Direction.BACKWARD).orElseThrow();
        assertEquals(names(a), names(b), "Plan unabhängig von der Wortanzahl");
        assertEquals(a.cost(), b.cost());
        assertTrue(simulate(wide, b));
    }

    @Test
    void cheaperAlternativeChangesThePlanAndUnreachableGoalsYieldEmpty() {
        Scenario scenario = new Scenario(0);
        List<GoapAction> withPotion = new ArrayList<>(scenario.actions);
        withPotion.add(new GoapAction("find_potion", 2, new GoapState().set(scenario.bit(5), true),
                new GoapState().set(scenario.bit(19), true)));
        GoapPlan plan = new GoapPlanner(withPotion)
                .plan(scenario.start(), scenario.goal(), GoapPlanner.Direction.FORWARD).orElseThrow();
        assertEquals(4, plan.actions().size(), names(plan).toString());
        assertEquals("find_potion", names(plan).get(0));
        assertEquals("cast_fireball", names(plan).get(3));
        assertEquals(6, plan.cost());
        GoapState impossible = new GoapState().set(scenario.bit(60), true);
        for (GoapPlanner.Direction d : GoapPlanner.Direction.values()) {
            assertTrue(new GoapPlanner(scenario.actions).plan(scenario.start(), impossible, d).isEmpty());
        }
        GoapPlan empty = new GoapPlanner(scenario.actions)
                .plan(scenario.start(), new GoapState().set(scenario.bit(6), true), GoapPlanner.Direction.BACKWARD)
                .orElseThrow();
        assertEquals(0, empty.cost());
        assertTrue(empty.actions().isEmpty());
    }

    private static List<String> names(GoapPlan plan) {
        return plan.actions().stream().map(GoapAction::name).toList();
    }

    private static boolean[] apply(boolean[] state, GoapAction a) {
        boolean[] next = state.clone();
        for (int b = 0; b < next.length; b++) {
            if (a.effects().isSet(b)) {
                next[b] = a.effects().get(b);
            }
        }
        return next;
    }

    private static boolean applicable(boolean[] state, GoapAction a) {
        for (int b = 0; b < state.length; b++) {
            if (a.preconditions().isSet(b) && a.preconditions().get(b) != state[b]) {
                return false;
            }
        }
        return true;
    }

    private static boolean[] initial(Scenario s) {
        boolean[] state = new boolean[s.bitCount];
        GoapState start = s.start();
        for (int b = 0; b < state.length; b++) {
            state[b] = start.get(b);
        }
        return state;
    }

    private static boolean simulate(Scenario s, GoapPlan plan) {
        boolean[] state = initial(s);
        for (GoapAction a : plan.actions()) {
            if (!applicable(state, a)) {
                return false;
            }
            state = apply(state, a);
        }
        return state[s.bit(16)];
    }

    /** Unabhängige Referenz: uniforme Kostensuche (Dijkstra) ohne Heuristik. */
    private static int uniformCostOptimum(Scenario s) {
        record Entry(String key, boolean[] state, int g) {
        }

        PriorityQueue<Entry> open = new PriorityQueue<>((a, b) -> Integer.compare(a.g, b.g));
        Map<String, Integer> best = new HashMap<>();
        boolean[] start = initial(s);
        open.add(new Entry(java.util.Arrays.toString(start), start, 0));
        while (!open.isEmpty()) {
            Entry e = open.poll();
            if (best.containsKey(e.key)) {
                continue;
            }
            best.put(e.key, e.g);
            if (e.state[s.bit(16)]) {
                return e.g;
            }
            for (GoapAction a : s.actions) {
                if (applicable(e.state, a)) {
                    boolean[] next = apply(e.state, a);
                    String key = java.util.Arrays.toString(next);
                    if (!best.containsKey(key)) {
                        open.add(new Entry(key, next, e.g + a.cost()));
                    }
                }
            }
        }
        return -1;
    }
}

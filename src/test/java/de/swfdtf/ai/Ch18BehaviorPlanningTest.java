package de.swfdtf.ai;

import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;
import de.swfdtf.state.SegmentDirectoryContainer;
import de.swfdtf.tools.GoapPlanInspector;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kapitel 18: Behavior-Trees, Utility-AI und GOAP ({@code #4452}–{@code #4460}). */
final class Ch18BehaviorPlanningTest {

    private static BehaviorDslCompiler.Source source(String text) {
        return new BehaviorDslCompiler.Source(text, "ai.vjava", 1);
    }

    @Test
    void twoGuardsShareAPatrolSubtreeWithDifferentRouteKeys() {
        BlackboardRegistry registry = new BlackboardRegistry();
        BlackboardKey<Integer> routeA = registry.define("routeA", Integer.class, BlackboardScope.ENTITY, 0);
        BlackboardKey<Integer> routeB = registry.define("routeB", Integer.class, BlackboardScope.ENTITY, 0);
        Map<String, BtCompiledTree> trees = new BehaviorDslCompiler(registry).compile(List.of(
                source("behavior Patrol(route: \"routeA\") { action step(key: $route, by: 1) }"),
                source("behavior Guards { parallel(require_all) {"
                        + " subtree Patrol(route: \"routeA\"); subtree Patrol(route: \"routeB\") } }")));
        BtCompiledTree guards = trees.get("Guards");
        Blackboard board = new Blackboard(registry, BlackboardScope.ENTITY, null);
        BehaviorTreeRuntime runtime = new BehaviorTreeRuntime(guards.program(), 1, (agent, leaf, action) -> {
            String name = (String) guards.leaves().get(leaf).parameters().get("key");
            @SuppressWarnings("unchecked")
            BlackboardKey<Integer> key = (BlackboardKey<Integer>) registry.find(name);
            board.set(key, board.get(key) + (leaf == 0 ? 1 : 10));
            return BtStatus.SUCCESS;
        });
        runtime.tick(0);
        runtime.tick(0);
        assertEquals(2, board.get(routeA));
        assertEquals(20, board.get(routeB));
    }

    @Test
    void dynamicSlotSwapsTheCombatSubtreeOnTheNextTickWithoutResettingTheParent() {
        BtCompiledTree root = new BehaviorDslCompiler(new BlackboardRegistry()).compile(List.of(
                source("behavior Soldier { sequence { action draw; slot CombatSlot; action sheathe } }")))
                .get("Soldier");
        List<String> log = new ArrayList<>();
        BehaviorTreeRuntime runtime = new BehaviorTreeRuntime(root.program(), 1, (agent, leaf, action) -> {
            log.add(root.leaves().get(leaf).name());
            return BtStatus.SUCCESS;
        });
        BehaviorTreeProgram swing = BehaviorTreeProgram.builder().action(0).build();
        runtime.inject(0, "CombatSlot", swing, recorder(log, "sword"));
        assertEquals(BtStatus.RUNNING, runtime.tick(0));
        runtime.inject(0, "CombatSlot", swing, recorder(log, "bow"));
        assertEquals(List.of("draw", "sword"), log, "the swap waits for the next tick");
        assertEquals(BtStatus.RUNNING, runtime.tick(0));
        assertEquals(List.of("draw", "sword", "abort sword", "bow"), log, "draw is not repeated");
        assertThrows(IllegalArgumentException.class, () -> runtime.inject(0, "Nope", swing, recorder(log, "x")));
    }

    private static BtLeafHandler recorder(List<String> log, String weapon) {
        return new BtLeafHandler() {
            @Override
            public BtStatus execute(int agent, int leafId, boolean action) {
                log.add(weapon);
                return BtStatus.RUNNING;
            }

            @Override
            public void abort(int agent, int leafId) {
                log.add("abort " + weapon);
            }
        };
    }

    @Test
    void sleepingAgentsCostNothingUntilAStimulus() {
        BlackboardRegistry registry = new BlackboardRegistry();
        BlackboardKey<Boolean> noise = registry.define("noise", Boolean.class, BlackboardScope.ENTITY, false);
        int agents = 500;
        BehaviorTreeRuntime runtime = new BehaviorTreeRuntime(
                BehaviorTreeProgram.builder().action(0).build(), agents, (a, leaf, action) -> BtStatus.SUCCESS);
        BtWakeupQueue queue = new BtWakeupQueue(runtime);
        List<Blackboard> boards = new ArrayList<>();
        for (int a = 0; a < agents; a++) {
            boards.add(new Blackboard(registry, BlackboardScope.ENTITY, null));
            queue.watch(a, boards.get(a), noise);
            queue.subscribe(a, "alarm");
        }
        for (int frame = 0; frame < 100; frame++) {
            assertEquals(0, queue.tick(frame));
        }
        assertEquals(0, runtime.nodeEvaluations(), "no tree is evaluated while everyone sleeps");
        boards.get(7).set(noise, true);
        assertEquals(1, queue.tick(101));
        assertEquals(1, runtime.nodeEvaluations());
        assertEquals(0, queue.tick(102), "finished agents sleep again");
        queue.emit("alarm");
        assertEquals(agents, queue.tick(103));
    }

    @Test
    void blackboardSnapshotRoundTripsThroughTheSaveContainer() throws IOException {
        BlackboardRegistry registry = new BlackboardRegistry();
        BlackboardKey<Long> timer = registry.define("timer", Long.class, BlackboardScope.ENTITY);
        BlackboardKey<UUID> target = registry.define("target", UUID.class, BlackboardScope.ENTITY);
        BlackboardKey<Boolean> alarm = registry.define("alarm", Boolean.class, BlackboardScope.GLOBAL);
        BlackboardKey<Double> unset = registry.define("unset", Double.class, BlackboardScope.ENTITY);
        Blackboard world = new Blackboard(registry, BlackboardScope.GLOBAL, null);
        Blackboard guard = new Blackboard(registry, BlackboardScope.ENTITY, world);
        guard.set(timer, 2_500_000_000L);
        guard.set(target, new UUID(1, 2));
        guard.set(alarm, true);
        byte[] save = SegmentDirectoryContainer.write(
                Map.of("AIBB", BlackboardSnapshot.write(registry, world, guard)));

        Blackboard world2 = new Blackboard(registry, BlackboardScope.GLOBAL, null);
        Blackboard guard2 = new Blackboard(registry, BlackboardScope.ENTITY, world2);
        guard2.set(unset, 1.0);
        BlackboardSnapshot.read(SegmentDirectoryContainer.open(save).require("AIBB"), registry, world2, guard2);
        assertEquals(2_500_000_000L, guard2.get(timer));
        assertEquals(new UUID(1, 2), guard2.get(target));
        assertTrue(guard2.get(alarm));
        assertFalse(guard2.contains(unset));
        assertArrayEquals(BlackboardSnapshot.write(registry, world, guard),
                BlackboardSnapshot.write(registry, world2, guard2));
        assertThrows(IOException.class, () -> BlackboardSnapshot.read(new byte[] {1, 2, 3, 4, 5, 6, 7, 8},
                registry, world2, guard2));
    }

    @Test
    void momentumKeepsTheRunningActionForTwoSecondsBelowTwelvePercent() {
        UtilityAction a = new UtilityAction("a", 0, 1.0, List.of());
        UtilityScorer scorer = new UtilityScorer(List.of(a, new UtilityAction("b", 0, 1.11, List.of())));
        double[] none = {};
        assertEquals(0, scorer.select(none, 0, 1.9));
        assertEquals(1, scorer.select(none, 0, 2.0), "after two seconds the better action wins");
        assertEquals(1, scorer.select(none, -1, 0));
        UtilityScorer wide = new UtilityScorer(List.of(a, new UtilityAction("b", 0, 1.13, List.of())));
        assertEquals(1, wide.select(none, 0, 0.1), "13 % is enough to switch");
    }

    @Test
    void normalizersClampEverythingIntoZeroToOne() {
        double[] values = {Double.NEGATIVE_INFINITY, -5, 0, 25, 100, 250, Double.POSITIVE_INFINITY, Double.NaN};
        for (UtilityNormalizer normalizer : List.of(UtilityNormalizer.distanceDecay(100),
                UtilityNormalizer.healthRatio(100), UtilityNormalizer.ammoCount(100),
                UtilityNormalizer.threatLevel(100))) {
            for (double value : values) {
                double result = normalizer.apply(value);
                assertTrue(result >= 0 && result <= 1, value + " -> " + result);
            }
        }
        assertEquals(0.75, UtilityNormalizer.distanceDecay(100).apply(25), 1e-9);
        assertEquals(0.25, UtilityNormalizer.healthRatio(100).apply(25), 1e-9);
        assertThrows(IllegalArgumentException.class, () -> UtilityNormalizer.ammoCount(0));
    }

    @Test
    void proceduralCheckFiltersPlansDuringExpansionFromVJava() {
        AtomicBoolean lineOfSight = new AtomicBoolean(false);
        GoapDslCompiler compiler = new GoapDslCompiler(Map.of("hasLineOfSight", s -> lineOfSight.get()), Map.of());
        VJavaAst.ScriptFileAst ast = VJavaParser.parse(Path.of("ai.vjava"), """
                goap_action Shoot(cost: 1) {
                    require armed; require not targetDead
                    check hasLineOfSight
                    effect targetDead
                }
                goap_action Charge(cost: 5) {
                    require armed
                    effect targetDead
                }
                """);
        List<GoapAction> actions = compiler.compile(ast.coreDeclarations().stream()
                .map(d -> new BehaviorDslCompiler.Source(d.source(), d.sourceFile(), d.lineNumber())).toList());
        GoapPlanner planner = new GoapPlanner(actions);
        GoapState world = new GoapState().set(compiler.fact("armed"), true).set(compiler.fact("targetDead"), false);
        GoapState goal = new GoapState().set(compiler.fact("targetDead"), true);
        for (GoapPlanner.Direction direction : GoapPlanner.Direction.values()) {
            lineOfSight.set(false);
            assertEquals("Charge", planner.plan(world, goal, direction).orElseThrow().actions().get(0).name());
            lineOfSight.set(true);
            assertEquals("Shoot", planner.plan(world, goal, direction).orElseThrow().actions().get(0).name());
        }
        assertThrows(BtCompileException.class,
                () -> compiler.compile(List.of(source("goap_action X { check unknown }"))));
    }

    @Test
    void survivalOverridesEliminationBelowAQuarterHealth() {
        GoapState dead = new GoapState().set(0, true);
        GoapState safe = new GoapState().set(1, true);
        GoapPlanner planner = new GoapPlanner(List.of(
                GoapAction.builder("Attack").effect(0, true).build(),
                GoapAction.builder("Flee").effect(1, true).build()));
        GoapGoalArbitrator<Double> arbitrator = new GoapGoalArbitrator<>(List.of(
                new GoapGoalArbitrator.Goal<>("EliminateTarget", dead, health -> 50),
                new GoapGoalArbitrator.Goal<>("Survive", safe, health -> health < 0.25 ? 100 : 0)));
        GoapState world = new GoapState().set(0, false).set(1, false);
        assertEquals("EliminateTarget", arbitrator.select(0.8).orElseThrow().name());
        assertEquals("Survive", arbitrator.select(0.2).orElseThrow().name());
        assertEquals("Flee", arbitrator.plan(0.2, world, planner).orElseThrow().plan().actions().get(0).name());
    }

    @Test
    void inspectorHighlightsTheMinimalPathAndNamesMissingPreconditions() {
        GoapPlanner planner = new GoapPlanner(List.of(
                GoapAction.builder("GetKey").effect(0, true).cost(1).build(),
                GoapAction.builder("OpenDoor").require(0, true).effect(1, true).cost(1).build(),
                GoapAction.builder("Break").effect(1, true).cost(9).build()));
        GoapTrace trace = new GoapTrace();
        GoapState world = new GoapState().set(0, false).set(1, false);
        planner.plan(world, new GoapState().set(1, true), GoapPlanner.Direction.FORWARD, trace);
        List<String> facts = List.of("hasKey", "doorOpen");
        GoapPlanInspector inspector = new GoapPlanInspector(trace, facts::get);
        List<String> chosen = inspector.rows().stream().filter(GoapPlanInspector.Row::chosen)
                .map(r -> r.text().split("  ")[0]).toList();
        assertEquals(List.of("> Start", "> GetKey", "> OpenDoor"), chosen);
        assertTrue(inspector.rows().stream().anyMatch(r -> r.rejected() && r.text().contains("OpenDoor")
                && r.text().contains("fehlt: hasKey")), inspector.rows().toString());
    }
}

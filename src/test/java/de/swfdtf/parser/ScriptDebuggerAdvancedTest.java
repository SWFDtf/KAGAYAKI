package de.swfdtf.parser;

import de.swfdtf.graphics.SceneController;
import de.swfdtf.state.SimpleStateStore;
import de.swfdtf.state.StateStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.lang.management.ManagementFactory;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests für {@code #1240} bis {@code #1242}. */
@Timeout(60)
class ScriptDebuggerAdvancedTest {

    /** Java-Objekt mit Feldern für die Watch-Inspektion. */
    public static final class Hero {
        /** Name. */
        public final String name = "Lena";
        /** Werte. */
        public final List<Integer> stats = List.of(3, 7);
    }

    private static ScriptRuntime runtime(String source) {
        VJavaAst.ScriptFileAst ast = VJavaParser.parse(Path.of("t.vjava"), source);
        Map<String, VJavaAst.LabelNode> labels = new LinkedHashMap<>();
        ast.labels().forEach(l -> labels.put(l.name(), l));
        return new ScriptRuntime(new VJavaAst.ProjectAst(Path.of("."), null, List.of(Path.of("t.vjava")),
                Map.of(), Map.of(), Map.of(), Map.of(), labels,
                Map.of(), List.of(), List.of(), List.of(), List.of(), List.of()));
    }

    private static final String LOOP = """
            label start:
                $i = 0
                $chapter = 2
                jump loop

            label loop:
                $i += 1
                $trust = i % 2 == 1 ? 10 : 0
                $mark = i
                if i < 20:
                    jump loop
                "Ende"
            """;

    @Test
    void conditionalBreakpointStopsAtThirdMatchingPass() {
        ScriptRuntime runtime = runtime(LOOP);
        ScriptDebugger debugger = new ScriptDebugger();
        debugger.attach(runtime);
        ScriptDebugger.Breakpoint bp = debugger.addBreakpoint("loop", 2, "$trust > 5 && $chapter == 2",
                ScriptDebugger.HitCondition.parse("% 3 == 0"));
        List<Integer> stops = new ArrayList<>();
        debugger.addPauseListener(r -> stops.add(r.getStateStore().getInt("i", -1)));

        debugger.continueExecution(runtime);
        assertTrue(debugger.isPaused());
        // Zutreffende Durchläufe sind i = 1, 3, 5: gehalten wird erstmals beim dritten.
        assertEquals(List.of(5), stops);
        assertEquals(3, debugger.getHitCount(bp));
        assertEquals(4, runtime.getStateStore().getInt("mark", -1), "vor der Anweisung angehalten");

        debugger.continueExecution(runtime);
        assertEquals(List.of(5, 11), stops);
        assertEquals(6, debugger.getHitCount(bp));
        debugger.removeBreakpoint("loop", 2);
        debugger.continueExecution(runtime);
        assertEquals("Ende", runtime.getActiveDialogue().interpolatedText());
    }

    @Test
    void hitConditionVariants() {
        ScriptRuntime runtime = runtime(LOOP);
        ScriptDebugger debugger = new ScriptDebugger();
        debugger.attach(runtime);
        debugger.addBreakpoint("loop", 2, null, ScriptDebugger.HitCondition.parse("== 4"));
        debugger.continueExecution(runtime);
        assertEquals(4, runtime.getStateStore().getInt("i", -1));
        debugger.clearBreakpoints();
        debugger.addBreakpoint("loop", 2, null, ScriptDebugger.HitCondition.parse(">= 2"));
        debugger.continueExecution(runtime);
        assertEquals(6, runtime.getStateStore().getInt("i", -1));
        assertThrows(IllegalArgumentException.class, () -> ScriptDebugger.HitCondition.parse("< 3"));
        assertThrows(IllegalArgumentException.class, () -> ScriptDebugger.HitCondition.parse("% 0 == 0"));
    }

    @Test
    void watchesReportDiagnosticsAndUpdateValidEntriesFast() {
        StateStore state = new SimpleStateStore();
        state.set("inv", List.of("Apfel", "Seil"));
        state.set("stats", Map.of("mut", 4));
        state.set("hero", new Hero());
        state.set("gold", 10);
        WatchExpressionEvaluator watches = new WatchExpressionEvaluator();
        watches.add("$gold * ");
        watches.add("$nichtDa");
        watches.add("$inv[99]");
        String[] valid = {"$gold + 1", "$inv[1]", "$stats[\"mut\"]", "$hero.name", "$hero.stats[1]", "$hero"};
        for (int i = 0; i < 30; i++) {
            watches.add(valid[i % valid.length]);
        }
        List<WatchExpressionEvaluator.WatchResult> r = watches.evaluate(state, null);
        for (int i = 0; i < 3; i++) {
            assertFalse(r.get(i).ok(), r.get(i).expression());
            assertNotNull(r.get(i).diagnostic());
        }
        assertEquals(11, ((Number) r.get(3).value()).intValue());
        assertEquals("Seil", r.get(4).value());
        assertEquals(4, ((Number) r.get(5).value()).intValue());
        assertEquals("Lena", r.get(6).value());
        assertEquals(7, ((Number) r.get(7).value()).intValue());
        WatchExpressionEvaluator.WatchNode hero = r.get(8).tree();
        assertEquals("Hero", hero.type());
        assertEquals("name", hero.children().get(0).name());
        assertEquals("7", hero.children().get(1).children().get(1).value());

        long best = Long.MAX_VALUE;
        for (int i = 0; i < 2000; i++) {
            long t0 = System.nanoTime();
            watches.evaluate(state, null);
            best = Math.min(best, System.nanoTime() - t0);
        }
        System.out.println("#1241 watches (33) best ns=" + best);
        int cores = Runtime.getRuntime().availableProcessors();
        if (cores >= 8 && ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage() < cores * 0.5) {
            assertTrue(best < 1_000_000, "best ns=" + best);
        }
    }

    @Test
    void watchesRefreshOnEveryPauseAndStep() {
        ScriptRuntime runtime = runtime(LOOP);
        ScriptDebugger debugger = new ScriptDebugger();
        debugger.attach(runtime);
        WatchExpressionEvaluator watches = new WatchExpressionEvaluator();
        watches.add("$i");
        debugger.addPauseListener(r -> watches.evaluate(r.getStateStore(), r.getPersistentAccess()));
        debugger.addBreakpoint("loop", 0);
        debugger.continueExecution(runtime);
        assertEquals(0, ((Number) watches.results().get(0).value()).intValue());
        debugger.stepInto(runtime);
        assertEquals(1, ((Number) watches.results().get(0).value()).intValue());
        debugger.stepBack();
        assertEquals(0, ((Number) watches.results().get(0).value()).intValue());
    }

    private static final String STAGE = """
            label start:
                $gold = 10
                scene park
                show lena at center
                "Hallo"
                $gold += 5
                move lena 420 260
                "Danke"
            """;

    @Test
    void stepBackRestoresVariablesAndStage() {
        ScriptRuntime runtime = runtime(STAGE);
        ScriptDebugger debugger = new ScriptDebugger();
        debugger.attach(runtime);
        debugger.addBreakpoint("start", 4);
        debugger.continueExecution(runtime);
        debugger.continueExecution(runtime);
        assertEquals(4, runtime.getStatementIndex());
        SceneController.StageSnapshot before = runtime.getSceneController().snapshotState();
        Map<String, Object> variables = runtime.getStateStore().snapshotMap();

        debugger.stepInto(runtime);
        debugger.stepInto(runtime);
        assertEquals(15, runtime.getStateStore().getInt("gold", -1));
        assertNotEquals(before.activeSprites(), runtime.getSceneController().snapshotState().activeSprites());

        assertTrue(debugger.stepBack());
        assertEquals(5, runtime.getStatementIndex());
        assertEquals(before.activeSprites(), runtime.getSceneController().snapshotState().activeSprites());
        assertEquals(15, runtime.getStateStore().getInt("gold", -1));
        assertTrue(debugger.stepBack());
        assertEquals(4, runtime.getStatementIndex());
        assertEquals(variables, runtime.getStateStore().snapshotMap());
        assertEquals(before, runtime.getSceneController().snapshotState());

        debugger.stepInto(runtime);
        assertEquals(15, runtime.getStateStore().getInt("gold", -1), "erneuter Vorwärtslauf ist deterministisch");
    }

    @Test
    void reverseContinueStopsAtPreviousBreakpoint() {
        ScriptRuntime runtime = runtime(LOOP);
        ScriptDebugger debugger = new ScriptDebugger();
        debugger.attach(runtime);
        ScriptDebugger.Breakpoint bp = debugger.addBreakpoint("loop", 2);
        for (int i = 0; i < 4; i++) {
            debugger.continueExecution(runtime);
        }
        assertEquals(4, runtime.getStateStore().getInt("i", -1));
        assertTrue(debugger.reverseContinue());
        assertEquals(3, runtime.getStateStore().getInt("i", -1));
        assertEquals(2, runtime.getStateStore().getInt("mark", -1));
        assertEquals(3, debugger.getHitCount(bp));
        debugger.continueExecution(runtime);
        assertEquals(4, runtime.getStateStore().getInt("i", -1));
        assertEquals(4, debugger.getHitCount(bp));

        debugger.clearBreakpoints();
        assertFalse(debugger.reverseContinue());
        assertEquals(0, runtime.getStatementIndex());
    }
}

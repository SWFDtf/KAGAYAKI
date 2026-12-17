package de.swfdtf.ai;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Composite-Knoten und Abbruch laufender Kinder ({@code #4429}).
 */
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class BtCompositeAbortTest {

    private static final int DANGER = 1;
    private static final int SAFE = 2;
    private static final int WORK = 10;
    private static final int FLEE = 11;
    private static final int STEP = 12;

    /** Skriptbarer Handler mit Protokoll. */
    private static final class Script implements BtLeafHandler {
        final List<String> log = new ArrayList<>();
        final BtStatus[] result = new BtStatus[32];

        Script() {
            for (int i = 0; i < result.length; i++) {
                result[i] = BtStatus.RUNNING;
            }
            result[DANGER] = BtStatus.FAILURE;
            result[SAFE] = BtStatus.SUCCESS;
        }

        @Override
        public BtStatus execute(int agent, int leafId, boolean action) {
            log.add((action ? "a" : "c") + leafId);
            return result[leafId];
        }

        @Override
        public void abort(int agent, int leafId) {
            log.add("abort" + leafId);
        }

        List<String> take() {
            List<String> copy = List.copyOf(log);
            log.clear();
            return copy;
        }
    }

    @Test
    void reactiveSelectorAbortsRunningChildWhenHigherPriorityConditionChanges() {
        Script s = new Script();
        BehaviorTreeRuntime rt = new BehaviorTreeRuntime(BehaviorTreeProgram.builder()
                .reactiveSelector()
                    .reactiveSequence().condition(DANGER).action(FLEE).end()
                    .sequence().action(STEP).action(WORK).end()
                .end().build(), 1, s);
        s.result[STEP] = BtStatus.SUCCESS;
        assertEquals(BtStatus.RUNNING, rt.tick(0));
        assertEquals(List.of("c1", "a12", "a10"), s.take());
        assertEquals(BtStatus.RUNNING, rt.tick(0));
        assertEquals(List.of("c1", "a10"), s.take(), "niederpriorer Zweig setzt fort");

        s.result[DANGER] = BtStatus.SUCCESS;
        assertEquals(BtStatus.RUNNING, rt.tick(0));
        assertEquals(List.of("c1", "a11", "abort10"), s.take(), "Abbruch im selben Tick");

        s.result[DANGER] = BtStatus.FAILURE;
        assertEquals(BtStatus.RUNNING, rt.tick(0));
        assertEquals(List.of("c1", "abort11", "a12", "a10"), s.take(), "abgebrochener Zweig beginnt beim ersten Kind");
    }

    @Test
    void reactiveSequenceAbortsRunningChildWhenGuardFails() {
        Script s = new Script();
        BehaviorTreeRuntime rt = new BehaviorTreeRuntime(BehaviorTreeProgram.builder()
                .reactiveSequence().condition(SAFE).action(WORK).end().build(), 1, s);
        assertEquals(BtStatus.RUNNING, rt.tick(0));
        s.take();
        s.result[SAFE] = BtStatus.FAILURE;
        assertEquals(BtStatus.FAILURE, rt.tick(0));
        assertEquals(List.of("c2", "abort10"), s.take());
        assertEquals(BtStatus.FAILURE, rt.tick(0));
        assertEquals(List.of("c2"), s.take(), "kein zweiter Abbruch");
    }

    @Test
    void memorySequenceAndSelectorDoNotReevaluateEarlierChildren() {
        Script s = new Script();
        BehaviorTreeRuntime rt = new BehaviorTreeRuntime(BehaviorTreeProgram.builder()
                .sequence().condition(SAFE).action(WORK).end().build(), 1, s);
        rt.tick(0);
        s.take();
        s.result[SAFE] = BtStatus.FAILURE;
        assertEquals(BtStatus.RUNNING, rt.tick(0));
        assertEquals(List.of("a10"), s.take());

        BehaviorTreeRuntime sel = new BehaviorTreeRuntime(BehaviorTreeProgram.builder()
                .selector().condition(DANGER).action(WORK).end().build(), 1, s);
        sel.tick(0);
        s.take();
        s.result[DANGER] = BtStatus.SUCCESS;
        assertEquals(BtStatus.RUNNING, sel.tick(0));
        assertEquals(List.of("a10"), s.take());
    }

    @Test
    void parallelRequireOneSucceedsOnFirstSuccessAndAbortsTheRest() {
        Script s = new Script();
        BehaviorTreeRuntime rt = new BehaviorTreeRuntime(BehaviorTreeProgram.builder()
                .parallel(BtParallelPolicy.REQUIRE_ONE).action(WORK).action(STEP).end().build(), 1, s);
        assertEquals(BtStatus.RUNNING, rt.tick(0));
        s.take();
        s.result[STEP] = BtStatus.SUCCESS;
        assertEquals(BtStatus.SUCCESS, rt.tick(0));
        assertEquals(List.of("a10", "a12", "abort10"), s.take());
        s.result[STEP] = BtStatus.FAILURE;
        assertEquals(BtStatus.RUNNING, rt.tick(0), "ein Fehlschlag reicht nicht");
        s.result[WORK] = BtStatus.FAILURE;
        assertEquals(BtStatus.FAILURE, rt.tick(0), "alle fehlgeschlagen");
    }

    @Test
    void parallelRequireAllKeepsFinishedChildrenAndFailsFast() {
        Script s = new Script();
        BehaviorTreeRuntime rt = new BehaviorTreeRuntime(BehaviorTreeProgram.builder()
                .parallel(BtParallelPolicy.REQUIRE_ALL).action(WORK).action(STEP).end().build(), 1, s);
        s.result[STEP] = BtStatus.SUCCESS;
        assertEquals(BtStatus.RUNNING, rt.tick(0));
        s.take();
        s.result[WORK] = BtStatus.SUCCESS;
        assertEquals(BtStatus.SUCCESS, rt.tick(0));
        assertEquals(List.of("a10"), s.take(), "abgeschlossenes Kind läuft nicht erneut");

        s.result[WORK] = BtStatus.RUNNING;
        s.result[STEP] = BtStatus.RUNNING;
        rt.tick(0);
        s.take();
        s.result[STEP] = BtStatus.FAILURE;
        assertEquals(BtStatus.FAILURE, rt.tick(0));
        assertEquals(List.of("a10", "a12", "abort10"), s.take());
    }
}

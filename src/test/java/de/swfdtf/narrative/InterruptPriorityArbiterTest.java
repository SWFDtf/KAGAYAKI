package de.swfdtf.narrative;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static de.swfdtf.narrative.InterruptPriorityArbiter.Priority.AMBIENT_BARK;
import static de.swfdtf.narrative.InterruptPriorityArbiter.Priority.CRITICAL_STORY;
import static de.swfdtf.narrative.InterruptPriorityArbiter.Priority.TIMED_INTERRUPT;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** Akzeptanztest für {@code #4243}: Story-Interrupt bricht Ambient-Bark deterministisch ab oder pausiert ihn. */
class InterruptPriorityArbiterTest {

    private static InterruptPriorityArbiter.Transition t(String id, InterruptPriorityArbiter.State state) {
        return new InterruptPriorityArbiter.Transition(id, state);
    }

    private static List<InterruptPriorityArbiter.Transition> run(InterruptPriorityArbiter.Strategy barkStrategy) {
        InterruptPriorityArbiter arbiter = new InterruptPriorityArbiter();
        arbiter.setStrategy(AMBIENT_BARK, barkStrategy);
        List<InterruptPriorityArbiter.Transition> trace = new ArrayList<>(arbiter.request("bark", AMBIENT_BARK));
        trace.addAll(arbiter.request("story", CRITICAL_STORY));
        trace.addAll(arbiter.finish("story"));
        return trace;
    }

    @Test
    void storyInterruptAbortsRunningBark() {
        List<InterruptPriorityArbiter.Transition> expected = List.of(
                t("bark", InterruptPriorityArbiter.State.ACTIVE),
                t("bark", InterruptPriorityArbiter.State.ABORTED),
                t("story", InterruptPriorityArbiter.State.ACTIVE),
                t("story", InterruptPriorityArbiter.State.FINISHED));
        for (int i = 0; i < 50; i++) {
            assertEquals(expected, run(InterruptPriorityArbiter.Strategy.ABORT));
        }
    }

    @Test
    void storyInterruptPausesRunningBarkAndResumesIt() {
        List<InterruptPriorityArbiter.Transition> expected = List.of(
                t("bark", InterruptPriorityArbiter.State.ACTIVE),
                t("bark", InterruptPriorityArbiter.State.PAUSED),
                t("story", InterruptPriorityArbiter.State.ACTIVE),
                t("story", InterruptPriorityArbiter.State.FINISHED),
                t("bark", InterruptPriorityArbiter.State.ACTIVE));
        for (int i = 0; i < 50; i++) {
            assertEquals(expected, run(InterruptPriorityArbiter.Strategy.PAUSE));
        }
    }

    @Test
    void lowerPrioritiesQueueOrDropAndPromotionFollowsPriorityThenAge() {
        InterruptPriorityArbiter arbiter = new InterruptPriorityArbiter();
        arbiter.setStrategy(AMBIENT_BARK, InterruptPriorityArbiter.Strategy.DUCK);
        arbiter.request("bark", AMBIENT_BARK);
        arbiter.request("einwurf1", TIMED_INTERRUPT);
        assertEquals(InterruptPriorityArbiter.State.DUCKED, arbiter.state("bark").orElseThrow());
        arbiter.request("story", CRITICAL_STORY);
        assertEquals(List.of(t("bark2", InterruptPriorityArbiter.State.DROPPED)),
                arbiter.request("bark2", AMBIENT_BARK));
        arbiter.request("einwurf2", TIMED_INTERRUPT);
        arbiter.finish("story");
        assertEquals("einwurf1", arbiter.active().orElseThrow());
        arbiter.finish("einwurf1");
        assertEquals("einwurf2", arbiter.active().orElseThrow());
        arbiter.finish("einwurf2");
        assertEquals("bark", arbiter.active().orElseThrow());
    }
}

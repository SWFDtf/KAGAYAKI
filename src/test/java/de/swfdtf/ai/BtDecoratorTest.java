package de.swfdtf.ai;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Dekorator-Katalog mit Abbruch-Policies ({@code #4430}).
 */
@Timeout(value = 30, unit = TimeUnit.SECONDS)
class BtDecoratorTest {

    private static final int HIGH = 10;
    private static final int LOW = 11;
    private static final long MS = 1_000_000L;

    /** Skriptbarer Handler mit Protokoll. */
    private static final class Script implements BtLeafHandler {
        final List<String> log = new ArrayList<>();
        BtStatus high = BtStatus.RUNNING;
        BtStatus low = BtStatus.RUNNING;

        @Override
        public BtStatus execute(int agent, int leafId, boolean action) {
            log.add("a" + leafId);
            return leafId == HIGH ? high : low;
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

    private final BlackboardRegistry registry = new BlackboardRegistry();
    private final BlackboardKey<Boolean> alarm =
            registry.define("alarm", Boolean.class, BlackboardScope.ENTITY, false);
    private final Blackboard board = new Blackboard(registry, BlackboardScope.ENTITY, null);

    private BehaviorTreeRuntime guarded(BtAbortPolicy policy, Script s) {
        BehaviorTreeRuntime rt = new BehaviorTreeRuntime(BehaviorTreeProgram.builder()
                .selector()
                    .blackboardCondition(BtBlackboardCondition.equalTo(alarm, true), policy).action(HIGH).end()
                    .action(LOW)
                .end().build(), 1, s);
        rt.bindBlackboards(a -> board);
        return rt;
    }

    @Test
    void lowerPriorityAbortsRunningBranchInTheSameTick() {
        for (BtAbortPolicy policy : new BtAbortPolicy[] {BtAbortPolicy.LOWER_PRIORITY, BtAbortPolicy.BOTH}) {
            board.set(alarm, false);
            Script s = new Script();
            BehaviorTreeRuntime rt = guarded(policy, s);
            rt.tick(0);
            rt.tick(0);
            s.take();
            board.set(alarm, true);
            assertEquals(BtStatus.RUNNING, rt.tick(0));
            assertEquals(List.of("abort11", "a10"), s.take(), policy.name());
        }
    }

    @Test
    void withoutLowerPriorityTheRunningBranchContinues() {
        for (BtAbortPolicy policy : new BtAbortPolicy[] {BtAbortPolicy.NONE, BtAbortPolicy.SELF}) {
            board.set(alarm, false);
            Script s = new Script();
            BehaviorTreeRuntime rt = guarded(policy, s);
            rt.tick(0);
            s.take();
            board.set(alarm, true);
            rt.tick(0);
            assertEquals(List.of("a11"), s.take(), policy.name());
        }
    }

    @Test
    void selfAbortsOwnBranchWhenConditionTurnsFalse() {
        for (BtAbortPolicy policy : BtAbortPolicy.values()) {
            board.set(alarm, true);
            Script s = new Script();
            BehaviorTreeRuntime rt = guarded(policy, s);
            rt.tick(0);
            s.take();
            board.set(alarm, false);
            assertEquals(BtStatus.RUNNING, rt.tick(0));
            boolean self = policy == BtAbortPolicy.SELF || policy == BtAbortPolicy.BOTH;
            assertEquals(self ? List.of("abort10", "a11") : List.of("a10"), s.take(), policy.name());
        }
    }

    @Test
    void cooldownLocksExactlyForItsDuration() {
        Script s = new Script();
        s.high = BtStatus.SUCCESS;
        BehaviorTreeRuntime rt = new BehaviorTreeRuntime(BehaviorTreeProgram.builder()
                .cooldown(500).action(HIGH).end().build(), 2, s);
        long t = -10_000 * MS;
        assertEquals(BtStatus.SUCCESS, rt.tick(0, t), "auch mit negativer Uhr anfangs frei");
        s.take();
        assertEquals(BtStatus.FAILURE, rt.tick(0, t + 1));
        assertEquals(BtStatus.FAILURE, rt.tick(0, t + 500 * MS - 1));
        assertEquals(List.of(), s.take(), "gesperrtes Kind wird nicht ausgeführt");
        assertEquals(BtStatus.SUCCESS, rt.tick(1, t + 1), "Sperre gilt je Agent");
        assertEquals(BtStatus.SUCCESS, rt.tick(0, t + 500 * MS));
        assertEquals(BtStatus.FAILURE, rt.tick(0, t + 999 * MS), "erneut gesperrt");
    }

    @Test
    void runningChildIsNotBlockedByItsOwnCooldown() {
        Script s = new Script();
        BehaviorTreeRuntime rt = new BehaviorTreeRuntime(BehaviorTreeProgram.builder()
                .cooldown(100).action(HIGH).end().build(), 1, s);
        assertEquals(BtStatus.RUNNING, rt.tick(0, 0));
        assertEquals(BtStatus.RUNNING, rt.tick(0, 50 * MS));
        s.high = BtStatus.SUCCESS;
        assertEquals(BtStatus.SUCCESS, rt.tick(0, 90 * MS));
        assertEquals(BtStatus.FAILURE, rt.tick(0, 189 * MS), "Sperre ab Abschluss");
        assertEquals(BtStatus.SUCCESS, rt.tick(0, 190 * MS));
    }

    @Test
    void timeoutAbortsOverdueChild() {
        Script s = new Script();
        BehaviorTreeRuntime rt = new BehaviorTreeRuntime(BehaviorTreeProgram.builder()
                .timeout(200).action(HIGH).end().build(), 1, s);
        assertEquals(BtStatus.RUNNING, rt.tick(0, 0));
        assertEquals(BtStatus.RUNNING, rt.tick(0, 200 * MS - 1));
        s.take();
        assertEquals(BtStatus.FAILURE, rt.tick(0, 200 * MS));
        assertEquals(List.of("abort10"), s.take());
        assertEquals(BtStatus.RUNNING, rt.tick(0, 300 * MS), "neue Aktivierung, neue Frist");
        assertEquals(BtStatus.RUNNING, rt.tick(0, 499 * MS));
    }

    @Test
    void repeaterInverterAndForceSuccess() {
        Script s = new Script();
        s.high = BtStatus.SUCCESS;
        BehaviorTreeRuntime three = new BehaviorTreeRuntime(BehaviorTreeProgram.builder()
                .repeater(3).action(HIGH).end().build(), 1, s);
        assertEquals(BtStatus.RUNNING, three.tick(0));
        assertEquals(BtStatus.RUNNING, three.tick(0));
        assertEquals(BtStatus.SUCCESS, three.tick(0));
        assertEquals(3, s.take().size());
        s.high = BtStatus.FAILURE;
        assertEquals(BtStatus.FAILURE, three.tick(0));

        BehaviorTreeRuntime inverted = new BehaviorTreeRuntime(BehaviorTreeProgram.builder()
                .inverter().action(HIGH).end().build(), 1, s);
        assertEquals(BtStatus.SUCCESS, inverted.tick(0));
        BehaviorTreeRuntime forced = new BehaviorTreeRuntime(BehaviorTreeProgram.builder()
                .forceSuccess().action(HIGH).end().build(), 1, s);
        assertEquals(BtStatus.SUCCESS, forced.tick(0));
        s.high = BtStatus.RUNNING;
        assertEquals(BtStatus.RUNNING, forced.tick(0));
    }
}

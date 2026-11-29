package de.swfdtf.ai;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Deterministische Behavior-Tree-Runtime ({@code #4422}).
 */
class BehaviorTreeRuntimeTest {

    private static final int AGENTS = 1_000;
    private static final int HAS_TARGET = 1;
    private static final int LOW_HEALTH = 2;
    private static final int ATTACK = 10;
    private static final int FLEE = 11;
    private static final int PATROL = 12;
    private static final int RELOAD = 13;
    private static final int IDLE = 14;

    /** Allokationsfreier Blatt-Handler mit agentenlokalem Zustand in Arrays. */
    private static final class Leaves implements BtLeafHandler {
        final int[] health = new int[AGENTS];
        final int[] progress = new int[AGENTS];
        final int[] ammo = new int[AGENTS];
        long tick;

        Leaves() {
            for (int i = 0; i < AGENTS; i++) {
                health[i] = 50 + (i * 37) % 50;
                ammo[i] = i % 7;
            }
        }

        @Override
        public BtStatus execute(int agent, int leafId, boolean action) {
            switch (leafId) {
                case HAS_TARGET:
                    return ((agent + tick) % 5) < 3 ? BtStatus.SUCCESS : BtStatus.FAILURE;
                case LOW_HEALTH:
                    return health[agent] < 60 ? BtStatus.SUCCESS : BtStatus.FAILURE;
                case ATTACK:
                    if (ammo[agent] == 0) {
                        return BtStatus.FAILURE;
                    }
                    ammo[agent]--;
                    return BtStatus.SUCCESS;
                case RELOAD:
                    if (++progress[agent] < 3) {
                        return BtStatus.RUNNING;
                    }
                    progress[agent] = 0;
                    ammo[agent] = 6;
                    return BtStatus.SUCCESS;
                case FLEE:
                    health[agent] = Math.min(100, health[agent] + 1);
                    return BtStatus.RUNNING;
                case PATROL:
                    return (agent + tick) % 4 == 0 ? BtStatus.SUCCESS : BtStatus.RUNNING;
                default:
                    return BtStatus.SUCCESS;
            }
        }
    }

    private static BehaviorTreeProgram combatTree() {
        return BehaviorTreeProgram.builder()
                .selector()
                    .sequence().condition(LOW_HEALTH).action(FLEE).end()
                    .sequence()
                        .condition(HAS_TARGET)
                        .selector()
                            .action(ATTACK)
                            .sequence().action(RELOAD).action(ATTACK).end()
                        .end()
                    .end()
                    .parallel(1).action(PATROL).succeeder().inverter().action(IDLE).end().end().end()
                .end()
                .build();
    }

    @Test
    void thousandAgentsTickWithoutAllocationAndUnderPointFourMillisecondsPerFrame() {
        java.lang.management.ThreadMXBean bean = ManagementFactory.getThreadMXBean();
        assumeTrue(bean instanceof com.sun.management.ThreadMXBean, "HotSpot-Allokationszähler nötig");
        com.sun.management.ThreadMXBean hotspot = (com.sun.management.ThreadMXBean) bean;
        assumeTrue(hotspot.isThreadAllocatedMemorySupported());
        hotspot.setThreadAllocatedMemoryEnabled(true);

        Leaves leaves = new Leaves();
        BehaviorTreeRuntime runtime = new BehaviorTreeRuntime(combatTree(), AGENTS, leaves);
        for (int f = 0; f < 3_000; f++) {
            leaves.tick = f;
            runtime.tickAll();
        }
        long id = Thread.currentThread().threadId();
        int frames = 1_000;
        long before = hotspot.getThreadAllocatedBytes(id);
        long best = Long.MAX_VALUE;
        for (int f = 0; f < frames; f++) {
            leaves.tick = 3_000 + f;
            long t0 = System.nanoTime();
            runtime.tickAll();
            best = Math.min(best, System.nanoTime() - t0);
        }
        long allocated = hotspot.getThreadAllocatedBytes(id) - before;
        System.out.println("BT 1000 Agenten: bester Frame " + best / 1000.0 + " us, Allokation " + allocated
                + " B in " + frames + " Frames, Knoten/Frame " + runtime.nodeEvaluations() / 4_000);
        assertEquals(0L, allocated, "0 B/Tick GC-Allokation");
        assertTrue(best < 400_000L, "bester Frame " + best + " ns >= 0,4 ms");
    }

    @Test
    void runningNodesResumeAndResultsAreDeterministic() {
        BtLeafHandler alwaysTarget = new BtLeafHandler() {
            private final int[] calls = new int[2];

            @Override
            public BtStatus execute(int agent, int leafId, boolean action) {
                if (leafId == 1) {
                    calls[agent]++;
                    return BtStatus.SUCCESS;
                }
                return calls[agent] % 3 == 0 ? BtStatus.SUCCESS : BtStatus.RUNNING;
            }
        };
        BehaviorTreeProgram program = BehaviorTreeProgram.builder()
                .sequence().action(1).action(2).end().build();
        BehaviorTreeRuntime rt = new BehaviorTreeRuntime(program, 2, alwaysTarget);
        assertEquals(BtStatus.RUNNING, rt.tick(0));
        assertEquals(BtStatus.RUNNING, rt.tick(0));
        assertEquals(BtStatus.RUNNING, rt.tick(0), "Aktion 1 wird beim Fortsetzen nicht erneut ausgeführt");
        rt.reset(0);
        assertEquals(BtStatus.RUNNING, rt.tick(0), "nach Reset beginnt die Sequenz von vorn (Aufruf 2)");
        rt.reset(0);
        assertEquals(BtStatus.SUCCESS, rt.tick(0), "Aufruf 3 erfüllt Aktion 2");
        assertEquals(BtStatus.RUNNING, rt.tick(1), "Agent 1 hat eigenen Fortsetzungszustand");

        long a = trace();
        long b = trace();
        assertEquals(a, b, "identische Statusfolgen");
    }

    private static long trace() {
        Leaves leaves = new Leaves();
        BehaviorTreeRuntime rt = new BehaviorTreeRuntime(combatTree(), AGENTS, leaves);
        long h = 17;
        for (int f = 0; f < 200; f++) {
            leaves.tick = f;
            for (int a = 0; a < AGENTS; a++) {
                h = h * 31 + rt.tick(a).ordinal();
            }
        }
        return h;
    }

    @Test
    void bytecodeIsFlatForwardOnlyAndBuilderRejectsMalformedTrees() {
        BehaviorTreeProgram program = combatTree();
        int[] code = program.code();
        assertEquals(program.nodeCount() * BehaviorTreeProgram.HEADER, code.length);
        for (int pc = 0; pc < code.length; pc += BehaviorTreeProgram.HEADER) {
            assertTrue(code[pc + 2] >= BehaviorTreeProgram.HEADER && pc + code[pc + 2] <= code.length,
                    "Teilbaum liegt vorwärts im Array");
        }
        assertEquals(code.length, code[2], "Wurzel umfasst das ganze Programm");
        assertThrows(IllegalStateException.class, () -> BehaviorTreeProgram.builder().sequence().end());
        assertThrows(IllegalStateException.class,
                () -> BehaviorTreeProgram.builder().inverter().action(1).action(2).end());
        assertThrows(IllegalStateException.class, () -> BehaviorTreeProgram.builder().action(1).action(2));
        assertThrows(IllegalStateException.class, () -> BehaviorTreeProgram.builder().sequence().action(1).build());
    }
}

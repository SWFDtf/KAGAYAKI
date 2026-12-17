package de.swfdtf.ai;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link AiLodBudgeter} ({@code #4450}). */
@Timeout(60)
class AiLodBudgeterTest {

    private static final int NPCS = 800;
    private static final long BUDGET = 2_000_000L;

    private static AiLodBudgeter scene(java.util.function.LongSupplier clock) {
        AiLodBudgeter budgeter = new AiLodBudgeter(NPCS, 20f, 60f, 120f, 45f, BUDGET * 3 / 4, clock);
        Random random = new Random(4450);
        for (int i = 0; i < NPCS; i++) {
            budgeter.setPosition(i, random.nextFloat() * 300f - 150f, random.nextFloat() * 300f - 150f);
        }
        budgeter.setCamera(0f, 0f, 1f, 0f);
        return budgeter;
    }

    @Test
    void tiersFollowDistanceViewConeAndQuestRelevance() {
        AiLodBudgeter b = new AiLodBudgeter(7, 10f, 50f, 100f, 45f, BUDGET, System::nanoTime);
        float[][] positions = {{-5, 0}, {30, 0}, {-30, 0}, {80, 0}, {-80, 0}, {500, 0}, {500, 0}};
        for (int i = 0; i < positions.length; i++) {
            b.setPosition(i, positions[i][0], positions[i][1]);
        }
        b.setQuestRelevant(6, true);
        int[] ticks = new int[7];
        for (int f = 0; f < 600; f++) {
            b.update((agent, elapsed) -> ticks[agent]++);
        }
        AiLodTier[] expected = {AiLodTier.FULL, AiLodTier.REDUCED, AiLodTier.SPARSE, AiLodTier.SPARSE,
            AiLodTier.FROZEN, AiLodTier.FROZEN, AiLodTier.FULL};
        for (int i = 0; i < 7; i++) {
            assertEquals(expected[i], b.tier(i), "Agent " + i);
        }
        // 600 Frames = 10 s: 60 Hz, 15 Hz, 2 Hz, eingefroren.
        assertEquals(600, ticks[0]);
        assertEquals(150, ticks[1], 1);
        assertEquals(20, ticks[2], 1);
        assertEquals(20, ticks[3], 1);
        assertEquals(0, ticks[4]);
        assertEquals(0, ticks[5]);
        assertEquals(600, ticks[6]);
    }

    @Test
    void virtualCostStaysInBudgetAndNearActorsReactEveryFrame() {
        long[] now = {0};
        AiLodBudgeter budgeter = scene(() -> now[0]);
        int[] lastSeen = new int[NPCS];
        int[] frame = {0};
        boolean[] sparseTicked = new boolean[NPCS];
        for (int f = 1; f <= 600; f++) {
            frame[0] = f;
            long before = now[0];
            budgeter.update((agent, elapsed) -> {
                now[0] += 20_000L; // 20 µs je Tick: alle 800 wären 16 ms
                lastSeen[agent] = frame[0];
                sparseTicked[agent] = true;
            });
            assertTrue(now[0] - before <= BUDGET, "Frame " + f + ": " + (now[0] - before) + " ns");
            int near = 0;
            for (int i = 0; i < NPCS; i++) {
                if (budgeter.tier(i) == AiLodTier.FULL) {
                    near++;
                    assertEquals(f, lastSeen[i], "naher Akteur reagiert im selben Frame");
                }
            }
            assertTrue(near > 0);
        }
        for (int i = 0; i < NPCS; i++) {
            assertTrue(budgeter.tier(i) == AiLodTier.FROZEN || sparseTicked[i], "Agent " + i + " verhungert");
        }
    }

    @Test
    void realBehaviorTreeSceneWith800NpcsStaysUnderTwoMilliseconds() {
        AiLodBudgeter budgeter = scene(System::nanoTime);
        float[] sink = new float[NPCS];
        BehaviorTreeProgram program = BehaviorTreeProgram.builder().sequence().condition(0).action(1).end().build();
        BehaviorTreeRuntime runtime = new BehaviorTreeRuntime(program, NPCS, (agent, leaf, action) -> {
            // Wahrnehmungs-/Bewertungsarbeit von einigen Mikrosekunden je Blatt
            float value = sink[agent] + agent;
            for (int i = 0; i < 1_500; i++) {
                value = (float) Math.sqrt(value * value + i);
            }
            sink[agent] = value % 1000f;
            return BtStatus.SUCCESS;
        });
        AiLodBudgeter.TickHandler handler = (agent, elapsed) -> runtime.tick(agent);
        long bestFull = Long.MAX_VALUE;
        for (int i = 0; i < 50; i++) {
            long start = System.nanoTime();
            runtime.tickAll();
            bestFull = Math.min(bestFull, System.nanoTime() - start);
        }
        long bestP99 = Long.MAX_VALUE;
        long[] frames = new long[300];
        for (int round = 0; round < 5; round++) {
            for (int f = 0; f < frames.length; f++) {
                long start = System.nanoTime();
                budgeter.update(handler);
                frames[f] = System.nanoTime() - start;
            }
            Arrays.sort(frames);
            bestP99 = Math.min(bestP99, frames[frames.length * 99 / 100]);
        }
        System.out.printf("#4450 800 NPCs: ohne LOD %.3f ms, mit LOD p99 %.3f ms%n",
                bestFull / 1e6, bestP99 / 1e6);
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        if (cores >= 8 && load >= 0 && load < cores * 0.5) {
            assertTrue(bestP99 < BUDGET, "p99 " + bestP99 + " ns");
        }
    }
}

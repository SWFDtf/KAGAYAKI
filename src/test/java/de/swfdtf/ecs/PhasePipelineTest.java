package de.swfdtf.ecs;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests der deterministischen System-Phasen-Pipeline ({@code #3437}).
 */
class PhasePipelineTest {

    /**
     * Akzeptanz {@code #3437}: strikte Phasenreihenfolge und CommandBuffer-Flush zwischen jeder Stufe.
     */
    @Test
    void phasesRunInStrictOrderWithCommandBufferFlushBetweenEveryStage() {
        try (EcsWorld world = new EcsWorld(1024)) {
            ComponentType marker = world.component("Marker", 4);
            List<String> log = Collections.synchronizedList(new ArrayList<>());
            PhasePipeline pipeline = new PhasePipeline();
            List<SystemPhase> phases = new ArrayList<>(List.of(SystemPhase.values()));
            Collections.reverse(phases); // Registrierung bewusst in umgekehrter Reihenfolge
            for (SystemPhase phase : phases) {
                int expectedBefore = phase.ordinal();
                pipeline.add(phase, new EcsSystem() {
                    @Override
                    public void update(EcsWorld w, double dt) {
                        log.add("run:" + phase);
                        // Alle Spawns früherer Stufen müssen bereits geflusht sein ...
                        assertEquals(expectedBefore, w.entityCount(), "flush before " + phase);
                        pipeline.commands().spawn(marker);
                        // ... die eigenen werden erst an der Barriere sichtbar.
                        assertEquals(expectedBefore, w.entityCount(), "deferred inside " + phase);
                    }

                    @Override
                    public String name() {
                        return "sys_" + phase;
                    }
                });
            }
            pipeline.onBarrier((phase, flushed, spawned) -> {
                log.add("flush:" + phase + ":" + flushed);
                assertEquals(1, spawned.length);
                assertTrue(world.isAlive(spawned[0]));
                assertEquals(phase.ordinal() + 1, world.entityCount(), "barrier of " + phase + " flushed");
            });

            pipeline.runSequential(world, 1.0 / 60.0);

            List<String> expected = new ArrayList<>();
            for (SystemPhase phase : SystemPhase.values()) {
                expected.add("run:" + phase);
                expected.add("flush:" + phase + ":1");
            }
            assertEquals(expected, log);
            assertEquals(List.of(SystemPhase.INPUT, SystemPhase.FIXED_UPDATE, SystemPhase.LOGIC,
                    SystemPhase.POST_LOGIC, SystemPhase.RENDER_EXTRACT, SystemPhase.CLEANUP),
                    List.of(SystemPhase.values()));
        }
    }

    @Test
    void parallelSystemsOfOneStageJoinAtTheBarrierAndFlushDeterministically() throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(4);
        try (EcsWorld world = new EcsWorld(4096)) {
            ComponentType a = world.component("A", 4);
            ComponentType b = world.component("B", 4);
            List<String> log = Collections.synchronizedList(new ArrayList<>());
            PhasePipeline pipeline = new PhasePipeline();
            for (int s = 0; s < 4; s++) {
                String name = "logic" + s;
                ComponentType type = s % 2 == 0 ? a : b;
                pipeline.add(SystemPhase.LOGIC, new EcsSystem() {
                    @Override
                    public void update(EcsWorld w, double dt) {
                        for (int i = 0; i < 10; i++) {
                            pipeline.commands().spawn(type);
                        }
                        log.add("run:" + name);
                    }

                    @Override
                    public String name() {
                        return name;
                    }
                }, Set.of(), Set.of());
            }
            pipeline.add(SystemPhase.POST_LOGIC, new EcsSystem() {
                @Override
                public void update(EcsWorld w, double dt) {
                    log.add("post:" + w.entityCount());
                }

                @Override
                public String name() {
                    return "post";
                }
            });
            List<long[]> spawnedPerBarrier = new ArrayList<>();
            pipeline.onBarrier((phase, flushed, spawned) -> {
                if (phase == SystemPhase.LOGIC) {
                    log.add("flush:" + flushed);
                    spawnedPerBarrier.add(spawned);
                }
            });
            pipeline.run(world, 0.016, executor);

            int flushIndex = log.indexOf("flush:40");
            assertTrue(flushIndex == 4, "all 4 logic systems joined before the barrier: " + log);
            assertEquals("post:40", log.get(5));
            // Deterministische Flush-Reihenfolge: Registrierungsreihenfolge der Systeme (Worker-ID).
            long[] spawned = spawnedPerBarrier.get(0);
            for (int i = 0; i < spawned.length; i++) {
                ComponentType expected = (i / 10) % 2 == 0 ? a : b;
                assertTrue(world.hasComponent(spawned[i], expected));
                assertEquals(i, EntityHandle.index(spawned[i]));
            }
        } finally {
            executor.shutdownNow();
        }
    }

    @Test
    void commandsOutsideAnUpdateAreRejected() {
        assertThrows(IllegalStateException.class, () -> new PhasePipeline().commands());
    }
}

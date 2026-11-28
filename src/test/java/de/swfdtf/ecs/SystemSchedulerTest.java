package de.swfdtf.ecs;

import de.swfdtf.core.JobSystem;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für den DAG-System-Scheduler mit Read/Write-Konfliktanalyse ({@code #3424}).
 */
class SystemSchedulerTest {

    @Read("Velocity")
    @Write("Position")
    static final class MovementSystem implements EcsSystem {
        @Override
        public void update(EcsWorld world, double deltaSeconds) {
            // Testsystem ohne Logik.
        }
    }

    @Write("Position")
    static final class TeleportSystem implements EcsSystem {
        @Override
        public void update(EcsWorld world, double deltaSeconds) {
            // Testsystem ohne Logik.
        }
    }

    @Read("Position")
    static final class RenderSyncSystem implements EcsSystem {
        @Override
        public void update(EcsWorld world, double deltaSeconds) {
            // Testsystem ohne Logik.
        }
    }

    @Read({"Velocity", "Health"})
    static final class AudioSystem implements EcsSystem {
        @Override
        public void update(EcsWorld world, double deltaSeconds) {
            // Testsystem ohne Logik.
        }
    }

    @Write("Health")
    static final class DamageSystem implements EcsSystem {
        @Override
        public void update(EcsWorld world, double deltaSeconds) {
            // Testsystem ohne Logik.
        }
    }

    /**
     * Akzeptanz {@code #3424} (Teil 1): Write/Write- und Read/Write-Konflikte werden korrekt erkannt,
     * konfliktfreie Systeme landen im selben Parallel-Batch.
     */
    @Test
    void detectsWriteWriteAndReadWriteConflictsAndBuildsParallelBatches() {
        SystemScheduler.Schedule schedule = new SystemScheduler()
                .add(new MovementSystem())
                .add(new TeleportSystem())
                .add(new RenderSyncSystem())
                .add(new AudioSystem())
                .add(new DamageSystem())
                .build();

        List<SystemScheduler.Conflict> conflicts = schedule.conflicts();
        assertTrue(conflicts.contains(new SystemScheduler.Conflict("MovementSystem", "TeleportSystem",
                SystemScheduler.ConflictKind.WRITE_WRITE, "Position")));
        assertTrue(conflicts.contains(new SystemScheduler.Conflict("MovementSystem", "RenderSyncSystem",
                SystemScheduler.ConflictKind.READ_WRITE, "Position")));
        assertTrue(conflicts.contains(new SystemScheduler.Conflict("TeleportSystem", "RenderSyncSystem",
                SystemScheduler.ConflictKind.READ_WRITE, "Position")));
        assertTrue(conflicts.contains(new SystemScheduler.Conflict("AudioSystem", "DamageSystem",
                SystemScheduler.ConflictKind.READ_WRITE, "Health")));
        assertEquals(4, conflicts.size(), "Read/Read on Velocity must not conflict: " + conflicts);

        assertEquals(List.of(
                List.of("MovementSystem", "AudioSystem"),
                List.of("TeleportSystem", "DamageSystem"),
                List.of("RenderSyncSystem")
        ), schedule.batches());
        assertEquals(List.of("MovementSystem", "TeleportSystem", "RenderSyncSystem", "AudioSystem",
                "DamageSystem"), schedule.order());
    }

    @Test
    void explicitOrderingOverridesRegistrationOrderForConflicts() {
        SystemScheduler.Schedule schedule = new SystemScheduler()
                .add(new MovementSystem())
                .add(new TeleportSystem())
                .runAfter("MovementSystem", "TeleportSystem")
                .build();
        assertEquals(List.of("TeleportSystem", "MovementSystem"), schedule.order());
        assertEquals(List.of(List.of("TeleportSystem"), List.of("MovementSystem")), schedule.batches());
        assertEquals("TeleportSystem", schedule.conflicts().get(0).first());
    }

    /**
     * Akzeptanz {@code #3424} (Teil 2): zyklische Abhängigkeiten werden mit {@link SchedulerCycleException}
     * abgelehnt.
     */
    @Test
    void rejectsCyclicDependenciesWithSchedulerCycleException() {
        SystemScheduler scheduler = new SystemScheduler()
                .add(new MovementSystem())
                .add(new RenderSyncSystem())
                .add(new AudioSystem())
                .runAfter("RenderSyncSystem", "MovementSystem")
                .runAfter("AudioSystem", "RenderSyncSystem")
                .runAfter("MovementSystem", "AudioSystem");
        SchedulerCycleException error = assertThrows(SchedulerCycleException.class, scheduler::build);
        List<String> cycle = error.cycle();
        assertEquals(cycle.get(0), cycle.get(cycle.size() - 1));
        assertEquals(Set.of("MovementSystem", "RenderSyncSystem", "AudioSystem"), Set.copyOf(cycle));
        assertEquals(4, cycle.size());

        assertThrows(IllegalArgumentException.class,
                () -> new SystemScheduler().add(new MovementSystem()).runAfter("MovementSystem", "Ghost").build());
        assertThrows(IllegalArgumentException.class,
                () -> new SystemScheduler().add(new MovementSystem()).add(new MovementSystem()));
    }

    @Test
    void scheduleRunsBatchesInOrderOnJobSystem() {
        List<String> trace = new CopyOnWriteArrayList<>();
        EcsSystem writer = named("Writer", (w, dt) -> trace.add("Writer"));
        EcsSystem readerA = named("ReaderA", (w, dt) -> trace.add("ReaderA"));
        EcsSystem readerB = named("ReaderB", (w, dt) -> trace.add("ReaderB"));
        SystemScheduler.Schedule schedule = new SystemScheduler()
                .add(writer, Set.of(), Set.of("Position"))
                .add(readerA, Set.of("Position"), Set.of())
                .add(readerB, Set.of("Position"), Set.of())
                .build();
        assertEquals(List.of(List.of("Writer"), List.of("ReaderA", "ReaderB")), schedule.batches());
        try (EcsWorld world = new EcsWorld(16); JobSystem jobs = new JobSystem(2)) {
            schedule.run(world, 1.0 / 60.0, jobs);
            schedule.runSequential(world, 1.0 / 60.0);
        }
        assertEquals(6, trace.size());
        assertEquals("Writer", trace.get(0));
        assertEquals(Set.of("ReaderA", "ReaderB"), Set.copyOf(trace.subList(1, 3)));
        assertEquals(List.of("Writer", "ReaderA", "ReaderB"), trace.subList(3, 6));
    }

    private static EcsSystem named(String name, EcsSystem body) {
        return new EcsSystem() {
            @Override
            public void update(EcsWorld world, double deltaSeconds) {
                body.update(world, deltaSeconds);
            }

            @Override
            public String name() {
                return name;
            }
        };
    }
}

package de.swfdtf.ecs;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für kompilierte Queries mit gecachten Archetype-/Chunk-Listen ({@code #3430}).
 */
class EcsQueryTest {

    @Test
    void allAnyNoneFiltersSelectMatchingArchetypes() {
        try (EcsWorld world = new EcsWorld(64)) {
            ComponentType position = world.floatComponent("Position", 2);
            ComponentType velocity = world.floatComponent("Velocity", 2);
            ComponentType sprite = world.component("Sprite", 4);
            ComponentType mesh = world.component("Mesh", 4);
            ComponentType hidden = world.component("Hidden", 4);
            world.spawn(position, velocity, sprite);
            world.spawn(position, mesh);
            world.spawn(position, sprite, hidden);
            world.spawn(velocity, sprite);

            EcsQuery query = world.query(QueryDescriptor.builder()
                    .all(position).any(sprite, mesh).none(hidden).build());
            Set<Long> masks = new HashSet<>();
            for (int i = 0; i < query.archetypeCount(); i++) {
                masks.add(query.archetype(i).mask());
            }
            assertEquals(Set.of(ComponentType.maskOf(position, velocity, sprite), ComponentType.maskOf(position, mesh)),
                    masks);
            assertThrows(IllegalArgumentException.class,
                    () -> QueryDescriptor.builder().all(hidden).none(hidden).build());
        }
    }

    /**
     * Akzeptanz {@code #3430}: Die Query prüft neue Archetypes nur bei deren Erstentstehung; die Frame-Iteration
     * benötigt 0 Bitmask-Recomputations.
     */
    @Test
    void newArchetypesAreEvaluatedOnlyOnCreationAndFrameIterationRecomputesNoMasks() {
        try (EcsWorld world = new EcsWorld(10_000)) {
            ComponentType position = world.floatComponent("Position", 2);
            ComponentType velocity = world.floatComponent("Velocity", 2);
            ComponentType frozen = world.component("Frozen", 4);
            for (int i = 0; i < 1000; i++) {
                world.spawn(position, velocity);
                world.spawn(position);
            }
            EcsQuery query = world.query(QueryDescriptor.builder().all(position, velocity).build());
            assertEquals(2, query.matchEvaluations(), "compile evaluates each existing archetype once");
            assertEquals(1, query.archetypeCount());

            AtomicInteger rows = new AtomicInteger();
            for (int frame = 0; frame < 1000; frame++) {
                rows.set(0);
                query.forEachChunk(chunk -> rows.addAndGet(chunk.size()));
                assertEquals(1000, rows.get());
            }
            assertEquals(2, query.matchEvaluations(), "frame iteration must not re-evaluate any mask");

            // Spawns in bestehende Archetypes prüfen nichts neu.
            for (int i = 0; i < 500; i++) {
                world.spawn(position, velocity);
            }
            assertEquals(2, query.matchEvaluations());

            // Neuer Archetype: genau eine Auswertung bei seiner Erstentstehung.
            long moving = world.spawn(position, velocity);
            world.addComponent(moving, frozen);
            assertEquals(3, query.matchEvaluations());
            assertEquals(2, query.archetypeCount());
            long other = world.spawn(position, velocity);
            world.addComponent(other, frozen);
            world.removeComponent(other, frozen);
            world.addComponent(other, frozen);
            assertEquals(3, query.matchEvaluations(), "re-using the archetype does not re-evaluate");

            rows.set(0);
            query.forEachChunk(chunk -> rows.addAndGet(chunk.size()));
            assertEquals(1502, rows.get());
            assertEquals(3, query.matchEvaluations());
            assertTrue(query.descriptor().matches(ComponentType.maskOf(position, velocity, frozen)));
        }
    }
}

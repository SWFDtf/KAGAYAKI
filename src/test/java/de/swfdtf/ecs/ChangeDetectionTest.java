package de.swfdtf.ecs;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für Change-Detection über Chunk-Versionstempel ({@code #3431}).
 */
class ChangeDetectionTest {

    /**
     * Akzeptanz {@code #3431}: {@code Changed<Transform>} überspringt 100 % unveränderter Chunks in O(ChunkCount) ohne
     * Entity-Array-Zugriff.
     */
    @Test
    void changedTransformSkipsAllUnchangedChunksInChunkCountWithoutEntityAccess() {
        try (EcsWorld world = new EcsWorld(100_000)) {
            ComponentType transform = world.floatComponent("Transform", 12);
            ComponentType health = world.component("Health", 4);
            List<Long> handles = new ArrayList<>();
            for (int i = 0; i < 50_000; i++) {
                handles.add(world.spawn(transform, health));
            }
            Archetype archetype = world.archetypes().get(0);
            int chunkCount = archetype.chunkCount();
            assertTrue(chunkCount >= 50, "test needs many chunks, got " + chunkCount);

            EcsQuery changed = world.query(QueryDescriptor.builder().changed(transform).build());
            // Erster Lauf: alle Chunks sind neu (strukturell gestempelt).
            assertEquals(chunkCount, changed.forEachChangedChunk(chunk -> { }));
            // Ohne Schreibzugriffe: 100 % übersprungen.
            assertEquals(0, changed.forEachChangedChunk(chunk -> { }));

            // Gezielte Änderungen in 3 Chunks (Welt-API, direkter Spaltenzugriff, Health ändert Transform nicht).
            int rows = archetype.chunkCapacity();
            world.setFloat(handles.get(5), transform, 0, 1.0f);
            ArchetypeChunk direct = archetype.chunk(10);
            direct.floatColumnForWrite(transform)[0] = 2.0f;
            ArchetypeChunk viaMark = archetype.chunk(chunkCount - 1);
            viaMark.floatColumn(transform)[3] = 3.0f;
            viaMark.markChanged(transform);
            world.setFloat(handles.get(20 * rows), health, 0, 9.0f);

            long since = changed.lastRunTick();
            long[] entityReadsBefore = entityReads(archetype);
            long testedBefore = changed.chunksTested();
            List<ArchetypeChunk> visited = new ArrayList<>();
            int count = changed.forEachChangedChunk(visited::add);
            assertEquals(3, count);
            assertEquals(Set.of(archetype.chunk(0), direct, viaMark), Set.copyOf(visited));
            assertEquals(chunkCount, changed.chunksTested() - testedBefore, "O(ChunkCount): one test per chunk");
            long[] entityReadsAfter = entityReads(archetype);
            for (int c = 0; c < chunkCount; c++) {
                assertEquals(entityReadsBefore[c], entityReadsAfter[c], "no entity-array access in chunk " + c);
            }
            for (int c = 0; c < chunkCount; c++) {
                ArchetypeChunk chunk = archetype.chunk(c);
                assertEquals(!visited.contains(chunk), chunk.columnVersion(transform) <= since, "chunk " + c);
            }

            // Nach dem Lauf: wieder alles unverändert.
            assertEquals(0, changed.forEachChangedChunk(chunk -> { }));
            assertSame(archetype, world.archetypes().get(0));
        }
    }

    @Test
    void versionStampsAreMonotonicPerColumn() {
        try (EcsWorld world = new EcsWorld(16)) {
            ComponentType transform = world.component("Transform", 16);
            ComponentType tag = world.component("Tag", 4);
            long entity = world.spawn(transform, tag);
            ArchetypeChunk chunk = world.archetypes().get(0).chunk(0);
            long spawnTick = chunk.columnVersion(transform);
            long next = world.advanceChangeTick();
            world.setFloat(entity, transform, 2, 5.0f);
            assertEquals(next, chunk.columnVersion(transform));
            assertEquals(spawnTick, chunk.columnVersion(tag), "other columns keep their stamp");
            assertTrue(chunk.columnVersion(transform) > spawnTick);
        }
    }

    private static long[] entityReads(Archetype archetype) {
        long[] reads = new long[archetype.chunkCount()];
        for (int c = 0; c < reads.length; c++) {
            reads[c] = archetype.chunk(c).entityReads();
        }
        return reads;
    }
}

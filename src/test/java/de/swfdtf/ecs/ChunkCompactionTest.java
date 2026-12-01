package de.swfdtf.ecs;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests der lückenlosen Swap-and-Pop-Kompaktierung beim Despawn ({@code #3438}).
 */
class ChunkCompactionTest {

    private static final int ENTITIES = 30_000;

    /**
     * Akzeptanz {@code #3438}: Nach Entfernen von 50 % zufälliger Entities weisen alle betroffenen Chunks 0 Lücken
     * auf und alle IDs zeigen korrekt.
     */
    @Test
    void removingHalfOfRandomEntitiesLeavesZeroGapsAndAllIdsPointCorrectly() {
        try (EcsWorld world = new EcsWorld(ENTITIES)) {
            ComponentType position = world.floatComponent("Position", 3);
            ComponentType health = world.component("Health", 4);
            ComponentType id = world.component("Id", 8);
            List<Long> handles = new ArrayList<>();
            Map<Long, Integer> payload = new HashMap<>();
            for (int i = 0; i < ENTITIES; i++) {
                long handle = i % 3 == 0 ? world.spawn(position, health, id) : world.spawn(position, id);
                ArchetypeChunk chunk = world.chunkOf(handle);
                int row = world.rowOf(handle);
                chunk.setFloat(position, row, 0, i);
                chunk.setFloat(position, row, 2, -i);
                chunk.setLong(id, row, 0, handle);
                if (i % 3 == 0) {
                    chunk.setInt(health, row, 0, i * 7);
                }
                handles.add(handle);
                payload.put(handle, i);
            }
            int chunksBefore = 0;
            for (Archetype archetype : world.archetypes()) {
                chunksBefore += archetype.chunkCount();
            }

            List<Long> shuffled = new ArrayList<>(handles);
            Collections.shuffle(shuffled, new Random(3438));
            List<Long> removed = shuffled.subList(0, ENTITIES / 2);
            List<Long> survivors = shuffled.subList(ENTITIES / 2, ENTITIES);
            for (long handle : removed) {
                long copiesBefore = world.componentCopies;
                int types = Long.bitCount(world.archetypeMask(handle));
                assertTrue(world.despawn(handle));
                // O(1): höchstens eine Zeile (die letzte) wird in die Lücke kopiert.
                assertTrue(world.componentCopies - copiesBefore <= types);
            }

            assertEquals(ENTITIES / 2, world.entityCount());
            int chunksAfter = 0;
            for (Archetype archetype : world.archetypes()) {
                assertEquals(0, archetype.gapCount(), "gaps in archetype " + archetype.types());
                chunksAfter += archetype.chunkCount();
                int rows = 0;
                for (int c = 0; c < archetype.chunkCount(); c++) {
                    ArchetypeChunk chunk = archetype.chunk(c);
                    if (c < archetype.chunkCount() - 1) {
                        assertTrue(chunk.isFull(), "non-last chunk must be full");
                    }
                    for (int row = 0; row < chunk.size(); row++) {
                        long handle = chunk.entity(row);
                        assertTrue(world.isAlive(handle));
                        assertSame(chunk, world.chunkOf(handle));
                        assertEquals(row, world.rowOf(handle));
                    }
                    rows += chunk.size();
                }
                assertEquals(archetype.entityCount(), rows);
            }
            assertTrue(chunksAfter < chunksBefore, "freed chunks return to the pool");

            for (long handle : survivors) {
                int i = payload.get(handle);
                ArchetypeChunk chunk = world.chunkOf(handle);
                int row = world.rowOf(handle);
                assertEquals(handle, chunk.entity(row), "location table points at the entity's row");
                assertEquals(handle, chunk.getLong(id, row, 0), "component data moved with the entity");
                assertEquals((float) i, world.getFloat(handle, position, 0));
                assertEquals((float) -i, world.getFloat(handle, position, 2));
                if (i % 3 == 0) {
                    assertEquals(i * 7, chunk.getInt(health, row, 0));
                }
            }
            for (long handle : removed) {
                assertFalse(world.isAlive(handle));
            }
        }
    }
}

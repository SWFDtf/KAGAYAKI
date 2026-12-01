package de.swfdtf.ecs;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für den Sparse-Set-Tag-Speicher ({@code #3428}).
 */
class SparseTagStorageTest {

    private static final int ENTITIES = 100_000;

    @Test
    void insertDeleteLookupAreConsistentAndGenerationAware() {
        try (EcsWorld world = new EcsWorld(64)) {
            ComponentType position = world.floatComponent("Position", 2);
            long a = world.spawn(position);
            long b = world.spawn(position);
            long c = world.spawn(position);
            SparseTagStorage stunned = world.sparseTag("Stunned");
            assertTrue(stunned.add(a));
            assertTrue(stunned.add(b));
            assertTrue(stunned.add(c));
            assertFalse(stunned.add(b));
            assertTrue(stunned.remove(a));
            assertFalse(stunned.has(a));
            assertTrue(stunned.has(b) && stunned.has(c));
            assertEquals(2, stunned.size());
            assertFalse(stunned.toggle(b));
            assertTrue(stunned.toggle(a));
            assertTrue(stunned.has(a) && !stunned.has(b));

            // Despawn entfernt das Tag; ein recyceltes Handle (neue Generation) ist nicht getaggt.
            world.despawn(c);
            assertFalse(stunned.has(c));
            long recycled = world.spawn(position);
            assertEquals(EntityHandle.index(c), EntityHandle.index(recycled));
            assertFalse(stunned.has(recycled));
            assertEquals(1, stunned.size());
        }
    }

    /**
     * Akzeptanz {@code #3428}: 100.000 Tag-Wechsel pro Frame unterschreiten 0,4 ms Laufzeit ohne
     * Chunk-Umkopiervorgänge (best-of-N; harte Zeitgrenze nur auf ruhiger Maschine mit ≥ 8 Kernen).
     */
    @Test
    void hundredThousandTagTogglesPerFrameStayBelowPointFourMillisWithoutChunkCopies() {
        try (EcsWorld world = new EcsWorld(ENTITIES)) {
            ComponentType position = world.floatComponent("Position", 3);
            ComponentType health = world.component("Health", 4);
            long[] handles = new long[ENTITIES];
            for (int i = 0; i < ENTITIES; i++) {
                handles[i] = world.spawn(position, health);
            }
            SparseTagStorage tags = world.sparseTag("Highlighted");
            int archetypesBefore = world.archetypes().size();
            Archetype archetype = world.archetypes().get(0);
            int chunksBefore = archetype.chunkCount();
            long copiesBefore = world.componentCopies;
            long lookupsBefore = world.archetypeLookups;

            long best = Long.MAX_VALUE;
            int checksum = 0;
            for (int frame = 0; frame < 200; frame++) {
                long t0 = System.nanoTime();
                for (int i = 0; i < ENTITIES; i++) {
                    if (tags.toggle(handles[i])) {
                        checksum++;
                    }
                }
                best = Math.min(best, System.nanoTime() - t0);
            }
            System.out.printf("#3428 100k tag toggles/frame: best %.3f ms%n", best / 1e6);

            assertEquals(100 * ENTITIES, checksum, "every second frame tags all entities");
            assertEquals(0, tags.size(), "even number of frames toggles every tag back off");
            assertEquals(0L, world.componentCopies - copiesBefore, "tag toggles must not copy chunk rows");
            assertEquals(0L, world.archetypeLookups - lookupsBefore, "tag toggles must not touch archetypes");
            assertEquals(archetypesBefore, world.archetypes().size());
            assertEquals(chunksBefore, archetype.chunkCount());
            for (long handle : handles) {
                assertEquals(archetype.mask(), world.archetypeMask(handle));
            }
            if (quietMachine()) {
                assertTrue(best < 400_000L, "100k tag toggles must take < 0.4 ms, best=" + best + " ns");
            }
        }
    }

    private static boolean quietMachine() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < cores * 0.75;
    }
}

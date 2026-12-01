package de.swfdtf.ecs;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests des Prefab-Archetype-Klonens mit Entity-ID-Remapping ({@code #3442}).
 */
class PrefabTest {

    private static final int PREFAB_ENTITIES = 10;
    private static final int INSTANCES = 1_000;

    /**
     * Akzeptanz {@code #3442}: Instanziierung eines 10-Entity-Prefabs 1.000-mal benötigt &lt; 2 ms und remappt alle
     * internen Parent-Handles korrekt (best-of-N; harte Zeitgrenze nur auf ruhiger Maschine mit ≥ 8 Kernen).
     */
    @Test
    void instantiatingTenEntityPrefabThousandTimesTakesBelowTwoMillisAndRemapsParents() {
        int worldCapacity = PREFAB_ENTITIES + 12 * INSTANCES * PREFAB_ENTITIES;
        try (EcsWorld world = new EcsWorld(worldCapacity)) {
            ComponentType transform = world.floatComponent("Transform", 3);
            ComponentType sprite = world.component("Sprite", 8);
            ComponentType parent = world.component("Parent", 8);
            long external = world.spawn(transform);
            long[] template = new long[PREFAB_ENTITIES];
            for (int i = 0; i < PREFAB_ENTITIES; i++) {
                template[i] = i == 0 ? world.spawn(transform, sprite, parent) : world.spawn(transform, parent);
            }
            for (int i = 0; i < PREFAB_ENTITIES; i++) {
                ArchetypeChunk chunk = world.chunkOf(template[i]);
                int row = world.rowOf(template[i]);
                chunk.setFloat(transform, row, 0, i);
                chunk.setFloat(transform, row, 1, i * 10);
                // Baum: 0 ist Wurzel (Parent = externe Entity), i hängt an (i - 1) / 2.
                chunk.setLong(parent, row, 0, i == 0 ? external : template[(i - 1) / 2]);
                if (i == 0) {
                    chunk.setInt(sprite, row, 0, 42);
                    chunk.setInt(sprite, row, 1, 7);
                }
            }
            Prefab prefab = Prefab.capture(world, template, parent);
            assertEquals(PREFAB_ENTITIES, prefab.entityCount());

            long[] out = new long[INSTANCES * PREFAB_ENTITIES];
            long best = Long.MAX_VALUE;
            for (int round = 0; round < 30; round++) {
                long t0 = System.nanoTime();
                for (int n = 0; n < INSTANCES; n++) {
                    prefab.instantiate(world, out, n * PREFAB_ENTITIES);
                }
                best = Math.min(best, System.nanoTime() - t0);
                if (round < 29) {
                    for (long handle : out) {
                        world.despawn(handle);
                    }
                }
            }
            System.out.printf("#3442 10-entity prefab x1000: best %.3f ms%n", best / 1e6);

            assertEquals(1 + PREFAB_ENTITIES + INSTANCES * PREFAB_ENTITIES, world.entityCount());
            Set<Long> unique = new HashSet<>();
            for (int n = 0; n < INSTANCES; n++) {
                for (int i = 0; i < PREFAB_ENTITIES; i++) {
                    long handle = out[n * PREFAB_ENTITIES + i];
                    assertTrue(unique.add(handle));
                    assertEquals(world.archetypeMask(template[i]), world.archetypeMask(handle));
                    ArchetypeChunk chunk = world.chunkOf(handle);
                    int row = world.rowOf(handle);
                    long expectedParent = i == 0 ? external : out[n * PREFAB_ENTITIES + (i - 1) / 2];
                    assertEquals(expectedParent, chunk.getLong(parent, row, 0), "parent remapped " + n + "/" + i);
                    assertEquals((float) i, chunk.getFloat(transform, row, 0));
                    assertEquals((float) i * 10, chunk.getFloat(transform, row, 1));
                    if (i == 0) {
                        assertEquals(42, chunk.getInt(sprite, row, 0));
                        assertEquals(7, chunk.getInt(sprite, row, 1));
                    }
                }
            }
            // Das Template selbst bleibt unverändert.
            for (int i = 1; i < PREFAB_ENTITIES; i++) {
                ArchetypeChunk chunk = world.chunkOf(template[i]);
                assertEquals(template[(i - 1) / 2], chunk.getLong(parent, world.rowOf(template[i]), 0));
            }
            for (ComponentType type : new ComponentType[] {transform, parent}) {
                assertNotEquals(0L, world.chunkOf(out[out.length - 1]).columnVersion(type));
            }
            if (quietMachine()) {
                assertTrue(best < 2_000_000L, "1000 prefab instantiations must take < 2 ms, best=" + best + " ns");
            }
        }
    }

    @Test
    void handleFieldsMustBeEightByteOffHeapComponents() {
        try (EcsWorld world = new EcsWorld(16)) {
            ComponentType position = world.floatComponent("Position", 2);
            long entity = world.spawn(position);
            assertThrows(IllegalArgumentException.class,
                    () -> Prefab.capture(world, new long[] {entity}, position));
        }
    }

    private static boolean quietMachine() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < cores * 0.75;
    }
}

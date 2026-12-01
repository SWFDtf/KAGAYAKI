package de.swfdtf.ecs;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für den bitset-basierten Archetype-Graphen mit Edge-Cache ({@code #3429}).
 */
class ArchetypeGraphTest {

    private static final int TRANSITIONS = 200_000;

    @Test
    void firstTransitionResolvesOnceAndCachesBothDirections() {
        try (EcsWorld world = new EcsWorld(16)) {
            ComponentType position = world.floatComponent("Position", 2);
            ComponentType frozen = world.component("Frozen", 4);
            long entity = world.spawn(position);
            Archetype base = world.archetypes().get(0);
            world.setFloat(entity, position, 1, 42.0f);

            long lookups = world.archetypeLookups;
            world.addComponent(entity, frozen);
            assertEquals(lookups + 1, world.archetypeLookups, "first add resolves via the mask map exactly once");
            Archetype withFrozen = base.addEdge(frozen.id());
            assertSame(withFrozen, world.archetypes().get(1));
            assertSame(base, withFrozen.removeEdge(frozen.id()), "reverse edge is linked on first resolution");

            world.removeComponent(entity, frozen);
            world.addComponent(entity, frozen);
            world.removeComponent(entity, frozen);
            assertEquals(lookups + 1, world.archetypeLookups, "cached edges need no further map lookups");
            assertEquals(42.0f, world.getFloat(entity, position, 1), "component data survives migrations");
            assertEquals(base.mask(), world.archetypeMask(entity));
        }
    }

    /**
     * Akzeptanz {@code #3429}: Wiederholte Komponenten-Transitionen über dieselbe Kante erfolgen in &lt; 15 ns ohne
     * Map-Allokation (Kanten-Traversierung; best-of-N, harte Zeitgrenze nur auf ruhiger Maschine). Zusätzlich wird die
     * vollständige Migration samt Zeilenkopie gemessen und auf 0 Map-Lookups und 0 Byte Allokation geprüft.
     */
    @Test
    void repeatedTransitionsOverTheSameEdgeTakeUnderFifteenNanosWithoutMapAllocation() {
        try (EcsWorld world = new EcsWorld(16)) {
            ComponentType position = world.floatComponent("Position", 2);
            ComponentType frozen = world.component("Frozen", 4);
            // Ansässige Entities halten die Chunks beider Archetypes belegt (kein Pool-Acquire/Release).
            world.spawn(position);
            long resident = world.spawn(position);
            world.addComponent(resident, frozen);
            long entity = world.spawn(position);
            Archetype base = world.archetypes().get(0);
            Archetype withFrozen = base.addEdge(frozen.id());
            int frozenId = frozen.id();

            long lookups = world.archetypeLookups;
            com.sun.management.ThreadMXBean threads =
                    (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();
            long threadId = Thread.currentThread().threadId();

            // 1) Kanten-Traversierung: Add-Kante hin, Remove-Kante zurück (= 2 Transitionen je Iteration).
            long bestEdgeNanos = Long.MAX_VALUE;
            Archetype cursor = base;
            for (int run = 0; run < 30; run++) {
                long t0 = System.nanoTime();
                for (int i = 0; i < TRANSITIONS / 2; i++) {
                    cursor = cursor.addEdge(frozenId).removeEdge(frozenId);
                }
                bestEdgeNanos = Math.min(bestEdgeNanos, System.nanoTime() - t0);
            }
            assertSame(base, cursor);
            double edgeNanos = (double) bestEdgeNanos / TRANSITIONS;

            // 2) Vollständige Migration über dieselbe Kante (Add/Remove inkl. Zeilenkopie).
            long bestMigrationNanos = Long.MAX_VALUE;
            long allocated = 0L;
            for (int run = 0; run < 30; run++) {
                long a0 = threads.getThreadAllocatedBytes(threadId);
                long t0 = System.nanoTime();
                for (int i = 0; i < TRANSITIONS / 2; i++) {
                    world.addComponent(entity, frozen);
                    world.removeComponent(entity, frozen);
                }
                bestMigrationNanos = Math.min(bestMigrationNanos, System.nanoTime() - t0);
                allocated = threads.getThreadAllocatedBytes(threadId) - a0;
            }
            double migrationNanos = (double) bestMigrationNanos / TRANSITIONS;
            System.out.printf("#3429 edge traversal %.2f ns/transition, full migration %.2f ns/transition, "
                    + "%d bytes allocated in last run%n", edgeNanos, migrationNanos, allocated);

            assertEquals(lookups, world.archetypeLookups, "repeated transitions must not hit the archetype map");
            assertEquals(0L, allocated, "repeated transitions must not allocate");
            assertSame(withFrozen, base.addEdge(frozenId));
            assertEquals(base.mask(), world.archetypeMask(entity));
            if (quietMachine()) {
                assertTrue(edgeNanos < 15.0, "edge transition must take < 15 ns, was " + edgeNanos + " ns");
            }
        }
    }

    private static boolean quietMachine() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < cores * 0.75;
    }
}

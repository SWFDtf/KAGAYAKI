package de.swfdtf.ecs;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests der Entity-Relationship-Pairs ({@code #3450}).
 */
class RelationPairTest {

    /**
     * Akzeptanz {@code #3450}: Query nach {@code (ChildOf, parentEntity)} liefert ausschließlich direkte Kinder und
     * besucht nur die passenden Archetypes — unabhängig von der Gesamtzahl der Archetypes.
     */
    @Test
    void childOfQueryReturnsOnlyDirectChildrenInMatchingArchetypesOnly() {
        try (EcsWorld world = new EcsWorld(1 << 16)) {
            ComponentType position = world.floatComponent("Position", 2);
            ComponentType sprite = world.component("Sprite", 8);
            ComponentType health = world.component("Health", 4);
            RelationType childOf = world.relation("ChildOf");
            RelationType equippedIn = world.relation("EquippedIn");
            RelationType targets = world.relation("Targets");

            long parent = world.spawn(position);
            long otherParent = world.spawn(position);
            Set<Long> directChildren = new HashSet<>();
            // Direkte Kinder in drei verschiedenen Komponenten-Kombinationen.
            for (int i = 0; i < 300; i++) {
                long child = i % 3 == 0 ? world.spawn(position)
                        : i % 3 == 1 ? world.spawn(position, sprite) : world.spawn(position, sprite, health);
                world.addPair(child, childOf, parent);
                directChildren.add(child);
                if (i % 10 == 0) {
                    world.addPair(child, targets, otherParent); // zusätzliches Paar → weiterer Archetype
                }
                if (i % 50 == 0) {
                    // Enkel: Kinder des Kindes, nicht des Elternteils.
                    long grandChild = world.spawn(position);
                    world.addPair(grandChild, childOf, child);
                }
            }
            for (int i = 0; i < 100; i++) {
                long foreign = world.spawn(position, health);
                world.addPair(foreign, childOf, otherParent); // Kinder eines anderen Elternteils
                long item = world.spawn(sprite);
                world.addPair(item, equippedIn, parent); // andere Relation, gleiches Ziel
            }
            // Komponente nach dem Paar hinzufügen: das Paar bleibt Archetype-Bestandteil.
            long late = world.spawn(position, sprite);
            world.addPair(late, childOf, parent);
            world.addComponent(late, health);
            directChildren.add(late);
            assertTrue(world.hasPair(late, childOf, parent));

            Set<Long> found = queryChildren(world, childOf, parent);
            assertEquals(directChildren, found, "genau die direkten Kinder");

            int matching = world.pairArchetypes(childOf, parent).size();
            assertEquals(6, matching, "3 Komponenten-Kombinationen × {ohne, mit Targets-Paar}");
            long visitsBefore = world.pairArchetypeVisits;
            queryChildren(world, childOf, parent);
            assertEquals(matching, world.pairArchetypeVisits - visitsBefore, "O(MatchingArchetypes)");

            // Tausend zusätzliche, nicht passende Archetypes ändern die Query-Kosten nicht.
            int archetypesBefore = world.archetypes().size();
            for (int i = 0; i < 1000; i++) {
                long noise = world.spawn(position);
                world.addPair(noise, childOf, world.spawn(sprite));
            }
            assertTrue(world.archetypes().size() >= archetypesBefore + 1000);
            visitsBefore = world.pairArchetypeVisits;
            assertEquals(directChildren, queryChildren(world, childOf, parent));
            assertEquals(matching, world.pairArchetypeVisits - visitsBefore, "unabhängig von der Archetype-Zahl");

            // Entfernen des Paares verschiebt die Entity aus dem Ergebnis.
            long removed = directChildren.iterator().next();
            assertTrue(world.removePair(removed, childOf, parent));
            assertFalse(world.hasPair(removed, childOf, parent));
            directChildren.remove(removed);
            assertEquals(directChildren, queryChildren(world, childOf, parent));
        }
    }

    @Test
    void pairEncodingKeepsRelationAndTarget() {
        try (EcsWorld world = new EcsWorld(64)) {
            RelationType childOf = world.relation("ChildOf");
            assertEquals(childOf, world.relation("ChildOf"));
            long target = world.spawn();
            long pair = childOf.pair(target);
            assertEquals(childOf.id(), RelationType.relationId(pair));
            assertEquals(target, RelationType.target(pair));
            long child = world.spawn();
            assertTrue(world.addPair(child, childOf, target));
            assertFalse(world.addPair(child, childOf, target));
            assertEquals(1, world.chunkOf(child).archetype().pairCount());
            assertEquals(pair, world.chunkOf(child).archetype().pair(0));
        }
    }

    private static Set<Long> queryChildren(EcsWorld world, RelationType relation, long parent) {
        Set<Long> found = new HashSet<>();
        world.forEachPairChunk(relation, parent, chunk -> {
            for (int row = 0; row < chunk.size(); row++) {
                assertTrue(found.add(chunk.entity(row)), "keine Duplikate");
            }
        });
        return found;
    }
}

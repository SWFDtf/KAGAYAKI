package de.swfdtf.gameplay;

import de.swfdtf.tools.CardDeckbuilderStarter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztests für {@link DeckMapGenerator} ({@code #3067}, {@code CARD_DECKBUILDER}):
 * prozedurale verzweigte Pfadkarten mit Kampf-, Elite-, Lagerfeuer-, Ereignis-, Schatz- und Bossknoten;
 * 1.000 generierte Maps bestehen alle die Graph-Konnektivitäts- und Mindestabstands-Prüfung.
 */
@Timeout(60)
class DeckMapGeneratorTest {

    @Test
    void oneThousandGeneratedMapsAllPassConnectivityBossReachabilityAndMinDistanceChecks() {
        DeckMapGenerator.Config config = DeckMapGenerator.Config.defaults();
        DeckMapGenerator generator = new DeckMapGenerator(config);

        int branchingMaps = 0;
        for (long index = 1L; index <= 1_000L; index++) {
            long seed = index;
            DeckMapGenerator.DeckMap map = generator.generate(seed);
            DeckMapGenerator.ValidationResult result = DeckMapGenerator.validate(map, config);

            assertTrue(result.valid(),
                    () -> "Seed " + seed + " verletzte Karten-Invarianten: " + result.violations());
            assertTrue(result.minObservedDist() >= config.minNodeDistance(),
                    () -> "Seed " + seed + " unterschritt Mindestabstand: " + result.minObservedDist());
            assertEquals(DeckMapGenerator.NodeType.BOSS, map.node(map.bossNodeId()).type());
            assertTrue(map.startNodeIds().size() >= 2,
                    () -> "Seed " + seed + " hat zu wenige Startknoten: " + map.startNodeIds());

            boolean hasBranch = map.nodes().stream().anyMatch(n -> n.nextIds().size() >= 2);
            if (hasBranch) {
                branchingMaps++;
            }
        }
        assertEquals(1_000, branchingMaps, "Alle 1.000 Maps müssen verzweigte Pfade enthalten");
    }

    @Test
    void generationIsDeterministicAndIntegratedIntoCardDeckbuilderStarter() {
        DeckMapGenerator.DeckMap first = CardDeckbuilderStarter.generateRunMap(3067L);
        DeckMapGenerator.DeckMap second = CardDeckbuilderStarter.generateRunMap(3067L);
        assertEquals(first, second, "Gleicher Seed muss bitidentische Karte liefern");

        CardDeckbuilderStarter.RunSession session = new CardDeckbuilderStarter.RunSession(3067L);
        DeckMapGenerator.ValidationResult check =
                DeckMapGenerator.validate(session.runMap(), DeckMapGenerator.Config.defaults());
        assertTrue(check.valid(), () -> check.violations().toString());
        List<DeckMapGenerator.MapNode> bossFloor = session.runMap().nodesOnFloor(session.runMap().floors());
        assertEquals(1, bossFloor.size());
        assertEquals(DeckMapGenerator.NodeType.BOSS, bossFloor.get(0).type());
    }
}

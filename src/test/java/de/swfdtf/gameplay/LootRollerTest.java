package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft gewichtete, verschachtelte Loot-Tabellen mit Pity-Timer ({@code #4046}). */
class LootRollerTest {

    private static final int ROLLS = 50_000;
    /** Kritischer Chi-Quadrat-Wert für df = 2 bei α = 0,001. */
    private static final double CHI2_CRITICAL_DF2 = 13.816;

    private static LootRoller.Node item(String id, int weight) {
        return new LootRoller.Node(LootRoller.Kind.ITEM, id, weight, false, null, 0);
    }

    @Test
    void weightedDistributionMatchesTargetsWithinOnePercentAndChiSquare() {
        LootRoller roller = new LootRoller();
        roller.register("t", List.of(item("a", 10), item("b", 20), item("c", 70)));
        SeededRandom random = new SeededRandom(42L);
        Map<String, Integer> counts = new java.util.TreeMap<>();
        for (int i = 0; i < ROLLS; i++) {
            for (String drop : roller.roll("t", Set.of(), random)) {
                counts.merge(drop, 1, Integer::sum);
            }
        }
        double[] expected = {0.10, 0.20, 0.70};
        String[] ids = {"a", "b", "c"};
        double chi2 = 0.0;
        for (int i = 0; i < ids.length; i++) {
            double observed = counts.getOrDefault(ids[i], 0) / (double) ROLLS;
            assertTrue(Math.abs(observed - expected[i]) <= 0.01, ids[i] + " " + observed);
            double e = expected[i] * ROLLS;
            chi2 += Math.pow(counts.getOrDefault(ids[i], 0) - e, 2) / e;
        }
        assertTrue(chi2 < CHI2_CRITICAL_DF2, "chi2=" + chi2);
    }

    @Test
    void nestedTablesProduceCombinedProbabilities() {
        LootRoller roller = new LootRoller();
        roller.register("root", List.of(
                new LootRoller.Node(LootRoller.Kind.TABLE, "sub", 1, false, null, 0), item("coin", 1)));
        roller.register("sub", List.of(item("gem", 1), item("stone", 3)));
        SeededRandom random = new SeededRandom(9L);
        Map<String, Integer> counts = new java.util.TreeMap<>();
        for (int i = 0; i < ROLLS; i++) {
            for (String drop : roller.roll("root", Set.of(), random)) {
                counts.merge(drop, 1, Integer::sum);
            }
        }
        assertTrue(Math.abs(counts.getOrDefault("gem", 0) / (double) ROLLS - 0.125) <= 0.01);
        assertTrue(Math.abs(counts.getOrDefault("stone", 0) / (double) ROLLS - 0.375) <= 0.01);
        assertTrue(Math.abs(counts.getOrDefault("coin", 0) / (double) ROLLS - 0.5) <= 0.01);
    }

    @Test
    void guaranteedEntryDropsOnEveryRoll() {
        LootRoller roller = new LootRoller();
        roller.register("g", List.of(
                new LootRoller.Node(LootRoller.Kind.ITEM, "token", 1, true, null, 0), item("junk", 5)));
        SeededRandom random = new SeededRandom(3L);
        for (int i = 0; i < 200; i++) {
            assertTrue(roller.roll("g", Set.of(), random).contains("token"));
        }
    }

    @Test
    void conditionFilterHidesEntryUntilFlagIsSet() {
        LootRoller roller = new LootRoller();
        roller.register("q", List.of(
                new LootRoller.Node(LootRoller.Kind.ITEM, "quest_item", 1, false, "quest_active", 0),
                item("junk", 1)));
        SeededRandom random = new SeededRandom(5L);
        for (int i = 0; i < 300; i++) {
            assertEquals(List.of("junk"), roller.roll("q", Set.of(), random));
        }
        List<String> withFlag = new ArrayList<>();
        for (int i = 0; i < 300; i++) {
            withFlag.addAll(roller.roll("q", Set.of("quest_active"), random));
        }
        assertTrue(withFlag.contains("quest_item"));
    }

    @Test
    void pityLimitGuaranteesRareDropWithinLimit() {
        final int pity = 50;
        LootRoller roller = new LootRoller();
        roller.register("rare", List.of(
                new LootRoller.Node(LootRoller.Kind.ITEM, "rare_ore", 1, false, null, pity),
                item("dust", 1_000_000)));
        SeededRandom random = new SeededRandom(11L);
        List<Integer> hits = new ArrayList<>();
        for (int draw = 1; draw <= 500; draw++) {
            if (roller.roll("rare", Set.of(), random).contains("rare_ore")) {
                hits.add(draw);
            }
        }
        assertTrue(hits.size() >= 500 / pity, "Treffer: " + hits.size());
        assertTrue(hits.get(0) <= pity, "erster Drop bei " + hits.get(0));
        for (int i = 1; i < hits.size(); i++) {
            assertTrue(hits.get(i) - hits.get(i - 1) <= pity, "Lücke bei " + hits.get(i));
        }
    }

    @Test
    void cyclicTableIsRejectedByDepthLimit() {
        LootRoller roller = new LootRoller();
        roller.register("loop", List.of(new LootRoller.Node(LootRoller.Kind.TABLE, "loop", 1, false, null, 0)));
        assertThrows(IllegalStateException.class, () -> roller.roll("loop", Set.of(), new SeededRandom(1L)));
    }
}

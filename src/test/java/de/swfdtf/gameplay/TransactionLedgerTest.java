package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #4027}: identischer Seed → bitgenau identischer Endzustand von Wallet und Inventar. */
class TransactionLedgerTest {

    private static ItemRegistry registry() {
        ItemRegistry r = new ItemRegistry();
        r.register(new ItemDefinition("herb", ItemCategory.MATERIAL, 20, 0.1, Set.of("alchemy")));
        r.register(new ItemDefinition("ore", ItemCategory.MATERIAL, 10, 2.0, Set.of("smithing")));
        r.register(new ItemDefinition("potion", ItemCategory.CONSUMABLE, 5, 0.5, Set.of()));
        r.register(new ItemDefinition("ingot", ItemCategory.MATERIAL, 10, 1.5, Set.of()));
        r.register(new ItemDefinition("sword", ItemCategory.WEAPON, 1, 4.0, Set.of()));
        return r;
    }

    private static final LootTable CAVE = new LootTable("cave", 2, List.of(
            new LootTable.Entry("herb", 50, 1, 4),
            new LootTable.Entry("ore", 35, 1, 3),
            new LootTable.Entry("potion", 15, 1, 1)), "gold", 0, 12);
    private static final Recipe BREW = new Recipe("brew", new TreeMap<>(Map.of("herb", 3)), "potion", 1,
            800);
    private static final Recipe SMELT = new Recipe("smelt", new TreeMap<>(Map.of("ore", 2)), "ingot", 1,
            650);
    private static final Recipe FORGE = new Recipe("forge", new TreeMap<>(Map.of("ingot", 3)), "sword", 1,
            500);
    private static final List<MerchantOffer> OFFERS = List.of(
            new MerchantOffer("smith", "ore", 2, "gold", 9),
            new MerchantOffer("herbalist", "herb", 5, "gold", 6),
            new MerchantOffer("alchemist", "potion", 1, "gold", 15));

    /** 100 Käufe, 100 Drops und 100 Crafts in einer vom Seed abhängigen, deterministischen Reihenfolge. */
    private static TransactionLedger simulate(long seed) {
        TransactionLedger ledger = new TransactionLedger(seed, registry(), 40);
        ledger.grant("gold", 250, "start");
        SeededRandom script = SeededRandom.derive(seed, "script");
        int purchases = 0;
        int drops = 0;
        int crafts = 0;
        while (purchases < 100 || drops < 100 || crafts < 100) {
            int kind = script.nextInt(3);
            if (kind == 0 && purchases < 100) {
                ledger.purchase(OFFERS.get(script.nextInt(OFFERS.size())));
                purchases++;
            } else if (kind == 1 && drops < 100) {
                ledger.rollLoot(CAVE);
                drops++;
            } else if (kind == 2 && crafts < 100) {
                List<Recipe> recipes = List.of(BREW, SMELT, FORGE);
                ledger.craft(recipes.get(script.nextInt(recipes.size())));
                crafts++;
            }
        }
        return ledger;
    }

    @Test
    void identicalSeedsProduceBitIdenticalWalletAndInventory() {
        TransactionLedger first = simulate(0xC0FFEEL);
        TransactionLedger second = simulate(0xC0FFEEL);

        assertEquals(301, first.entries().size());
        assertArrayEquals(first.snapshotBytes(), second.snapshotBytes(), "bitgenau identischer Endzustand");
        assertEquals(first.wallet().balances(), second.wallet().balances());
        assertEquals(first.inventory().contents(), second.inventory().contents(), "inkl. UUIDs");
        assertEquals(first.headHash(), second.headHash());
        assertTrue(first.verify());

        long accepted = first.entries().stream().filter(LedgerEntry::accepted).count();
        long rejected = first.entries().size() - accepted;
        assertTrue(accepted > 150, "überwiegend gebuchte Transaktionen: " + accepted);
        assertTrue(rejected > 0, "auch abgelehnte Versuche protokolliert: " + rejected);
        assertTrue(first.entries().stream().anyMatch(e -> "failed".equals(e.detail())), "Crafting-Fehlschläge");
        assertTrue(first.entries().stream().anyMatch(e -> e.itemDelta().containsKey("sword")), "Kette bis Schwert");

        TransactionLedger other = simulate(0xC0FFEFL);
        assertFalse(Arrays.equals(first.snapshotBytes(), other.snapshotBytes()), "Seed wirkt");
    }

    @Test
    void verifyDetectsTamperingOutsideTheLedger() {
        TransactionLedger ledger = simulate(42L);
        assertTrue(ledger.verify());
        String someItem = ledger.inventory().contents().get(0).definition().id();
        assertFalse(ledger.inventory().tryExtract(someItem, 1).isEmpty(), "Bestand an der Buchhaltung vorbei");
        assertFalse(ledger.verify(), "Bestandsmanipulation wird erkannt");

        TransactionLedger money = simulate(43L);
        money.wallet().credit("gold", 1);
        assertFalse(money.verify());
    }

    @Test
    void seededRandomIsStableAndUnbiased() {
        SeededRandom a = new SeededRandom(1234);
        SeededRandom b = new SeededRandom(1234);
        for (int i = 0; i < 1000; i++) {
            assertEquals(a.nextLong(), b.nextLong());
        }
        // Referenzwert SplitMix64(seed = 0): erster Ausgabewert.
        assertEquals(0xE220A8397B1DCDAFL, new SeededRandom(0).nextLong());
        assertNotEquals(SeededRandom.derive(1, "loot").nextLong(), SeededRandom.derive(1, "craft").nextLong());
        int[] buckets = new int[6];
        SeededRandom r = new SeededRandom(99);
        for (int i = 0; i < 60_000; i++) {
            buckets[r.nextInt(6)]++;
        }
        for (int bucket : buckets) {
            assertTrue(Math.abs(bucket - 10_000) < 500, "gleichverteilt: " + bucket);
        }
        assertEquals(4, new SeededRandom(5).nextUuid().version());
    }
}

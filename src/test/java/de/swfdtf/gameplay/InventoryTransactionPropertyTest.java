package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #4024}: 10.000 zufällige Transfer-/Split-Operationen erhalten die Gesamtmenge invariant. */
class InventoryTransactionPropertyTest {

    private static final String[] IDS = {"herb", "ore", "arrow", "potion", "sword"};

    private static ItemRegistry registry() {
        ItemRegistry r = new ItemRegistry();
        r.register(new ItemDefinition("herb", ItemCategory.MATERIAL, 20, 0.1, Set.of()));
        r.register(new ItemDefinition("ore", ItemCategory.MATERIAL, 10, 2.0, Set.of()));
        r.register(new ItemDefinition("arrow", ItemCategory.MISC, 64, 0.05, Set.of()));
        r.register(new ItemDefinition("potion", ItemCategory.CONSUMABLE, 5, 0.5, Set.of()));
        r.register(new ItemDefinition("sword", ItemCategory.WEAPON, 1, 4.0, Set.of()));
        return r;
    }

    private static Map<String, Integer> totals(InventoryContainer a, InventoryContainer b) {
        Map<String, Integer> out = new TreeMap<>();
        for (String id : IDS) {
            out.put(id, a.count(id) + b.count(id));
        }
        return out;
    }

    @Test
    void tenThousandRandomTransfersAndSplitsKeepTotalQuantityInvariant() {
        ItemRegistry registry = registry();
        SeededRandom rng = new SeededRandom(4024);
        SlotInventory left = new SlotInventory(24, rng::nextUuid);
        SlotInventory right = new SlotInventory(12, 60.0, rng::nextUuid);
        for (String id : IDS) {
            ItemDefinition def = registry.get(id);
            for (int i = 0; i < 3; i++) {
                assertTrue(left.tryInsert(ItemInstance.of(rng.nextUuid(), def, def.maxStack())));
            }
        }
        Map<String, Integer> expected = totals(left, right);
        long expectedTotal = left.totalQuantity() + right.totalQuantity();

        int transfers = 0;
        int rejected = 0;
        int splits = 0;
        int rolledBack = 0;
        for (int op = 0; op < 10_000; op++) {
            boolean forward = rng.nextInt(2) == 0;
            SlotInventory src = forward ? left : right;
            SlotInventory dst = forward ? right : left;
            int kind = rng.nextInt(10);
            if (kind < 5) {
                String id = IDS[rng.nextInt(IDS.length)];
                int count = 1 + rng.nextInt(80);
                if (src.transferTo(dst, id, count)) {
                    transfers++;
                } else {
                    rejected++;
                }
            } else if (kind < 8) {
                int slot = rng.nextInt(src.slotCount());
                ItemInstance s = src.slot(slot);
                int amount = s == null || s.count() < 2 ? 1 : 1 + rng.nextInt(s.count() - 1);
                if (src.splitStack(slot, amount)) {
                    splits++;
                }
            } else {
                // Abgebrochene Mehrschritt-Transaktion: Arbeitskopie ändern, dann verwerfen.
                try (InventoryTransaction tx = src.begin()) {
                    List<ItemInstance> taken = tx.extract(IDS[rng.nextInt(IDS.length)], 1 + rng.nextInt(10));
                    tx.split(rng.nextInt(src.slotCount()), 1);
                    if (!taken.isEmpty()) {
                        rolledBack++;
                    }
                }
            }
            assertEquals(expectedTotal, left.totalQuantity() + right.totalQuantity(), "Operation " + op);
        }
        assertEquals(expected, totals(left, right), "Menge je Item-ID invariant");
        assertTrue(transfers > 500, "genug erfolgreiche Transfers: " + transfers);
        assertTrue(rejected > 100, "auch abgelehnte (zurückgerollte) Transfers: " + rejected);
        assertTrue(splits > 100, "genug Splits: " + splits);
        assertTrue(rolledBack > 100, "genug verworfene Transaktionen: " + rolledBack);
        assertTrue(right.weight() <= 60.0 + 1e-9, "Gewichtsgrenze eingehalten");

        Set<UUID> uuids = new HashSet<>();
        for (ItemInstance s : left.contents()) {
            assertTrue(uuids.add(s.uuid()), "keine duplizierte Instanz");
        }
        for (ItemInstance s : right.contents()) {
            assertTrue(uuids.add(s.uuid()), "keine duplizierte Instanz");
            assertTrue(s.count() <= s.definition().maxStack());
        }
    }

    @Test
    void failedTransferRollsBackBothSidesAndStaleTransactionCannotCommit() {
        ItemRegistry registry = registry();
        SeededRandom rng = new SeededRandom(7);
        SlotInventory big = new SlotInventory(4, rng::nextUuid);
        SlotInventory tiny = new SlotInventory(1, rng::nextUuid);
        ItemDefinition ore = registry.get("ore");
        assertTrue(big.tryInsert(ItemInstance.of(rng.nextUuid(), ore, 10)));
        assertTrue(big.tryInsert(ItemInstance.of(rng.nextUuid(), ore, 10)));
        long bigVersion = big.version();
        assertFalse(big.transferTo(tiny, "ore", 15), "15 Erz passen nicht in einen 10er-Slot");
        assertEquals(20, big.count("ore"));
        assertEquals(0, tiny.count("ore"));
        assertEquals(bigVersion, big.version(), "kein Commit bei Abbruch");

        InventoryTransaction stale = big.begin();
        assertFalse(stale.extract("ore", 5).isEmpty());
        assertTrue(big.splitStack(0, 3));
        assertFalse(stale.prepare());
        assertThrows(IllegalStateException.class, stale::commit);
        stale.rollback();
        assertEquals(20, big.count("ore"));
    }
}

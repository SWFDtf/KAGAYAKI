package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft Kauf, Verkauf und Rückkauf-Ringpuffer ({@code #4047}). */
class MerchantSessionTest {

    private static ItemRegistry registry() {
        ItemRegistry items = new ItemRegistry();
        items.register(new ItemDefinition("blade_unique", ItemCategory.WEAPON, 1, 1.0, Set.of()));
        items.register(new ItemDefinition("potion", ItemCategory.CONSUMABLE, 10, 0.1, Set.of()));
        return items;
    }

    private static MerchantSession session(ItemRegistry items) {
        return new MerchantSession("smith", "gold",
                List.of(new MerchantOffer("smith", "potion", 1, "gold", 50)),
                Map.of("blade_unique", 300L), items);
    }

    private static ItemInstance unique(ItemRegistry items) {
        return ItemInstance.of(UUID.randomUUID(), items.get("blade_unique"), 1)
                .withData("affix", new TagValue.IntTag(7));
    }

    @Test
    void sellThenBuybackRestoresExactInstanceAtExactPrice() {
        ItemRegistry items = registry();
        MerchantSession shop = session(items);
        SlotInventory inventory = new SlotInventory(4, UUID::randomUUID);
        Wallet wallet = new Wallet();
        wallet.credit("gold", 100);
        ItemInstance blade = unique(items);
        inventory.tryInsert(blade);

        assertEquals(MerchantSession.Outcome.OK, shop.sell(blade.uuid(), wallet, inventory));
        assertEquals(400, wallet.balance("gold"));
        assertEquals(0, inventory.count("blade_unique"));

        assertEquals(MerchantSession.Outcome.OK, shop.buyback(0, wallet, inventory));
        assertEquals(100, wallet.balance("gold"));
        assertTrue(inventory.contents().contains(blade));
        assertEquals(blade.data(), inventory.contents().get(0).data());
    }

    @Test
    void buybackBufferKeepsOnlyTheLastTenSales() {
        ItemRegistry items = registry();
        MerchantSession shop = session(items);
        SlotInventory inventory = new SlotInventory(12, UUID::randomUUID);
        Wallet wallet = new Wallet();
        List<UUID> sold = new java.util.ArrayList<>();
        for (int i = 0; i < 11; i++) {
            ItemInstance blade = unique(items);
            inventory.tryInsert(blade);
            sold.add(blade.uuid());
            assertEquals(MerchantSession.Outcome.OK, shop.sell(blade.uuid(), wallet, inventory));
        }
        List<MerchantSession.Sold> entries = shop.buybackEntries();
        assertEquals(MerchantSession.BUYBACK_CAPACITY, entries.size());
        assertTrue(entries.stream().noneMatch(e -> e.original().uuid().equals(sold.get(0))));
    }

    @Test
    void buyChargesOfferPriceAndFailsWithoutFunds() {
        ItemRegistry items = registry();
        MerchantSession shop = session(items);
        SlotInventory inventory = new SlotInventory(2, UUID::randomUUID);
        Wallet empty = new Wallet();

        assertEquals(MerchantSession.Outcome.NO_FUNDS, shop.buy(0, empty, inventory, UUID::randomUUID));
        assertEquals(0, inventory.count("potion"));

        Wallet funded = new Wallet();
        funded.credit("gold", 120);
        assertEquals(MerchantSession.Outcome.OK, shop.buy(0, funded, inventory, UUID::randomUUID));
        assertEquals(70, funded.balance("gold"));
        assertEquals(1, inventory.count("potion"));
    }

    @Test
    void buyFailsWhenInventoryIsFull() {
        ItemRegistry items = registry();
        MerchantSession shop = session(items);
        SlotInventory inventory = new SlotInventory(1, UUID::randomUUID);
        inventory.tryInsert(unique(items));
        Wallet wallet = new Wallet();
        wallet.credit("gold", 100);

        assertEquals(MerchantSession.Outcome.INVENTORY_FULL, shop.buy(0, wallet, inventory, UUID::randomUUID));
        assertEquals(100, wallet.balance("gold"));
    }
}

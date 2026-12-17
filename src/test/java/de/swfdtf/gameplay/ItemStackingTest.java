package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für Auffüllen, Teilen und Zusammenführen von Stapeln ({@code #4030}). */
class ItemStackingTest {

    /** Stapelbarer Gegenstand mit {@code maxStack > 1}; ohne das würde jedes Stapel-Ergebnis trivial sein. */
    private static final ItemDefinition POTION =
            new ItemDefinition("potion.small", ItemCategory.CONSUMABLE, 10, 0.5, Set.of());

    private static ItemInstance potion(int count) {
        return ItemInstance.of(UUID.randomUUID(), POTION, count);
    }

    @Test
    void partialStacksAreFilledFirstAndOverflowGoesToNextSlotAtExactlyMaxStack() {
        SlotInventory inventory = new SlotInventory(3, UUID::randomUUID);
        assertTrue(inventory.tryInsert(potion(7)));
        assertTrue(inventory.tryInsert(potion(5)));

        assertEquals(10, inventory.slot(0).count(), "erster Stapel ist exakt bis maxStack aufgefüllt");
        assertEquals(2, inventory.slot(1).count(), "der Rest liegt im nächsten Slot");
        assertEquals(12, inventory.totalQuantity());
    }

    @Test
    void differentDurabilityDoesNotStack() {
        SlotInventory inventory = new SlotInventory(3, UUID::randomUUID);
        ItemInstance worn = new ItemInstance(UUID.randomUUID(), POTION, 3, 5, null);
        ItemInstance fresh = new ItemInstance(UUID.randomUUID(), POTION, 3, 7, null);
        assertTrue(inventory.tryInsert(worn));
        assertTrue(inventory.tryInsert(fresh));

        assertEquals(5, inventory.slot(0).durability(), "unterschiedliche Haltbarkeit bleibt in eigenem Slot");
        assertEquals(7, inventory.slot(1).durability());
        assertFalse(inventory.mergeSlots(1, 0), "Zusammenführen verschiedener Haltbarkeit scheitert");
        assertEquals(3, inventory.slot(0).count());
        assertEquals(3, inventory.slot(1).count());
    }

    @Test
    void differentAffixDataIsNotMergedButIdenticalAffixStacks() {
        SlotInventory inventory = new SlotInventory(3, UUID::randomUUID);
        ItemInstance fire = potion(2).withData("affix", TagValue.of("fire"));
        ItemInstance ice = potion(2).withData("affix", TagValue.of("ice"));
        assertTrue(inventory.tryInsert(fire));
        assertTrue(inventory.tryInsert(ice));

        assertEquals(2, inventory.slot(0).count(), "unterschiedlicher Affix darf nicht gestapelt werden");
        assertEquals(2, inventory.slot(1).count());
        assertFalse(inventory.mergeSlots(1, 0));

        assertTrue(inventory.tryInsert(fire.copyAs(UUID.randomUUID(), 2)));
        assertEquals(4, inventory.slot(0).count(), "identischer Affix wird gestapelt");
    }

    @Test
    void mergeFillsCompatibleStackToMaxStackAndLeavesTheRemainder() {
        SlotInventory inventory = new SlotInventory(3, UUID::randomUUID);
        assertTrue(inventory.tryInsert(potion(10)));
        assertTrue(inventory.splitStack(0, 5));
        assertTrue(inventory.tryInsert(potion(5)));
        assertEquals(10, inventory.slot(0).count());
        assertEquals(5, inventory.slot(1).count());

        assertFalse(inventory.mergeSlots(1, 0), "voller Ziel-Stapel nimmt nichts auf");

        assertTrue(inventory.splitStack(0, 3));
        assertEquals(7, inventory.slot(0).count());
        assertEquals(3, inventory.slot(2).count());

        assertTrue(inventory.mergeSlots(1, 0));
        assertEquals(10, inventory.slot(0).count(), "Ziel ist exakt bis maxStack aufgefüllt");
        assertEquals(2, inventory.slot(1).count(), "der übrige Teil bleibt im Quell-Slot");
        assertEquals(3, inventory.slot(2).count(), "unbeteiligter Stapel bleibt unverändert");
        assertEquals(15, inventory.totalQuantity());
    }

    @Test
    void mergingAllStacksEmptiesSourceSlot() {
        SlotInventory inventory = new SlotInventory(2, UUID::randomUUID);
        assertTrue(inventory.tryInsert(potion(10)));
        assertTrue(inventory.splitStack(0, 4));
        assertTrue(inventory.mergeSlots(1, 0));

        assertEquals(10, inventory.slot(0).count());
        assertNull(inventory.slot(1));
        assertFalse(inventory.mergeSlots(0, 0), "gleicher Slot ist kein Zusammenführen");
    }
}

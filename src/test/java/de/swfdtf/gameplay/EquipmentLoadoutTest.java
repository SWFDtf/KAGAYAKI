package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link EquipmentLoadout} ({@code #4029}). */
class EquipmentLoadoutTest {

    private static final ItemDefinition ARMOR_DEF =
            new ItemDefinition("armor.leather", ItemCategory.ARMOR, 1, 4.0, Set.of("equip.armor"));
    private static final ItemDefinition SWORD_DEF =
            new ItemDefinition("sword.iron", ItemCategory.WEAPON, 1, 3.0, Set.of("equip.main_hand"));
    private static final ItemDefinition RING_DEF =
            new ItemDefinition("ring.gold", ItemCategory.MISC, 1, 0.1, Set.of("equip.accessory"));

    private static StatContainer stats() {
        StatContainer stats = new StatContainer();
        stats.defineBase("Defense", 10.0);
        stats.defineBase("MaxHP", 100.0);
        return stats;
    }

    private static List<EquipmentLoadout.StatBonus> bonuses(ItemInstance item) {
        return switch (item.definition().id()) {
            case "armor.leather" -> List.of(
                    new EquipmentLoadout.StatBonus("Defense", ModifierLayer.FLAT, 5.0),
                    new EquipmentLoadout.StatBonus("MaxHP", ModifierLayer.ADDITIVE_PERCENT, 0.20));
            case "ring.gold" -> List.of(new EquipmentLoadout.StatBonus("Defense", ModifierLayer.FLAT, 2.0));
            default -> List.of();
        };
    }

    @Test
    void equippingArmorUpdatesDefenseAndMaxHpImmediatelyAndUnequipRestoresBaseValues() {
        StatContainer stats = stats();
        EquipmentLoadout loadout = new EquipmentLoadout(stats, EquipmentLoadoutTest::bonuses);
        ItemInstance armor = ItemInstance.of(UUID.randomUUID(), ARMOR_DEF, 1);

        assertTrue(loadout.equip(EquipmentLoadout.Slot.ARMOR, armor));
        assertEquals(15.0, stats.get("Defense"), 0.0, "Defense sofort aktualisiert");
        assertEquals(120.0, stats.get("MaxHP"), 1e-9, "MaxHP sofort aktualisiert");

        assertEquals(Optional.of(armor), loadout.unequip(EquipmentLoadout.Slot.ARMOR));
        assertEquals(10.0, stats.get("Defense"), 0.0, "nach dem Ablegen exakt der Basiswert");
        assertEquals(100.0, stats.get("MaxHP"), 0.0, "nach dem Ablegen exakt der Basiswert");
        assertTrue(stats.modifiers("Defense").isEmpty());
        assertTrue(stats.modifiers("MaxHP").isEmpty());
    }

    @Test
    void wrongTagOrOccupiedSlotReturnsFalseAndLeavesStatsUntouched() {
        StatContainer stats = stats();
        EquipmentLoadout loadout = new EquipmentLoadout(stats, EquipmentLoadoutTest::bonuses);

        assertFalse(loadout.equip(EquipmentLoadout.Slot.ARMOR, ItemInstance.of(UUID.randomUUID(), SWORD_DEF, 1)));
        assertEquals(10.0, stats.get("Defense"), 0.0);
        assertTrue(stats.modifiers("Defense").isEmpty());
        assertTrue(loadout.item(EquipmentLoadout.Slot.ARMOR).isEmpty());

        assertTrue(loadout.equip(EquipmentLoadout.Slot.ARMOR, ItemInstance.of(UUID.randomUUID(), ARMOR_DEF, 1)));
        assertFalse(loadout.equip(EquipmentLoadout.Slot.ARMOR, ItemInstance.of(UUID.randomUUID(), ARMOR_DEF, 1)));
        assertEquals(15.0, stats.get("Defense"), 0.0);
        assertEquals(1, stats.modifiers("Defense").size(), "nur der erste Rüstungsbonus ist aktiv");
    }

    @Test
    void unequipRemovesOnlyTheItemsOwnModifiers() {
        StatContainer stats = stats();
        EquipmentLoadout loadout = new EquipmentLoadout(stats, EquipmentLoadoutTest::bonuses);
        ItemInstance armor = ItemInstance.of(UUID.randomUUID(), ARMOR_DEF, 1);
        ItemInstance ring = ItemInstance.of(UUID.randomUUID(), RING_DEF, 1);
        assertTrue(loadout.equip(EquipmentLoadout.Slot.ARMOR, armor));
        assertTrue(loadout.equip(EquipmentLoadout.Slot.ACCESSORY, ring));
        assertEquals(17.0, stats.get("Defense"), 0.0);

        loadout.unequip(EquipmentLoadout.Slot.ARMOR);

        assertEquals(12.0, stats.get("Defense"), 0.0, "der Ring behält seinen Bonus");
        assertEquals(100.0, stats.get("MaxHP"), 0.0);
        assertEquals(List.of(ring), loadout.equippedItems());
    }

    @Test
    void unknownStatInBonusIsRejectedBeforeAnythingIsBound() {
        StatContainer stats = stats();
        EquipmentLoadout loadout = new EquipmentLoadout(stats, item -> List.of(
                new EquipmentLoadout.StatBonus("Defense", ModifierLayer.FLAT, 1.0),
                new EquipmentLoadout.StatBonus("Strength", ModifierLayer.FLAT, 1.0)));
        ItemInstance armor = ItemInstance.of(UUID.randomUUID(), ARMOR_DEF, 1);

        assertThrows(IllegalArgumentException.class,
                () -> loadout.equip(EquipmentLoadout.Slot.ARMOR, armor));
        assertEquals(10.0, stats.get("Defense"), 0.0, "kein Teilbonus darf gebunden worden sein");
        assertTrue(loadout.item(EquipmentLoadout.Slot.ARMOR).isEmpty());
    }
}

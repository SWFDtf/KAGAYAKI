package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link EncumbranceSystem} ({@code #4031}). */
class EncumbranceSystemTest {

    private static final ItemDefinition ORE =
            new ItemDefinition("ore.iron", ItemCategory.MATERIAL, 1, 25.0, Set.of());
    private static final ItemDefinition ARMOR =
            new ItemDefinition("armor.leather", ItemCategory.ARMOR, 1, 4.0, Set.of("equip.armor"));

    private static StatContainer stats() {
        StatContainer stats = new StatContainer();
        stats.defineBase(EncumbranceSystem.CARRY_CAPACITY, 100.0);
        stats.defineBase(EncumbranceSystem.MOVE_SPEED, 5.0);
        stats.defineBase(EncumbranceSystem.EVASION, 20.0);
        return stats;
    }

    private static boolean hasSource(StatContainer stats, String stat, String source) {
        return stats.modifiers(stat).stream().anyMatch(m -> m.source().equals(source));
    }

    @Test
    void equippedItemsCountAndExceedingCapacityActivatesOverburdenedDebuffsReducingMoveSpeed() {
        StatContainer stats = stats();
        EncumbranceSystem system = new EncumbranceSystem(stats, EncumbranceSystem.Rules.DEFAULT);
        EquipmentLoadout loadout = new EquipmentLoadout(stats, item -> List.of());
        SlotInventory inventory = new SlotInventory(5, UUID::randomUUID);
        for (int i = 0; i < 3; i++) {
            assertTrue(inventory.tryInsert(ItemInstance.of(UUID.randomUUID(), ORE, 1)));
        }
        assertTrue(loadout.equip(EquipmentLoadout.Slot.ARMOR, ItemInstance.of(UUID.randomUUID(), ARMOR, 1)));

        // 75 Inventar + 4 Rüstung = 79 %: nur das Ausrüstungsgewicht macht den Unterschied zu NORMAL.
        assertEquals(79.0, EncumbranceSystem.totalWeight(inventory, loadout), 1e-9);
        assertEquals(EncumbranceSystem.Load.ENCUMBERED,
                system.update(EncumbranceSystem.totalWeight(inventory, loadout)));
        assertEquals(4.5, stats.get(EncumbranceSystem.MOVE_SPEED), 1e-9);
        assertTrue(hasSource(stats, EncumbranceSystem.MOVE_SPEED, "Encumbered"));
        assertFalse(hasSource(stats, EncumbranceSystem.MOVE_SPEED, "Overburdened"));

        // 104 %: Overburdened ersetzt Encumbered, MoveSpeed sinkt genau um 25 %.
        assertTrue(inventory.tryInsert(ItemInstance.of(UUID.randomUUID(), ORE, 1)));
        assertEquals(EncumbranceSystem.Load.OVERBURDENED,
                system.update(EncumbranceSystem.totalWeight(inventory, loadout)));
        assertTrue(hasSource(stats, EncumbranceSystem.MOVE_SPEED, "Overburdened"));
        assertFalse(hasSource(stats, EncumbranceSystem.MOVE_SPEED, "Encumbered"), "Stufen sind exklusiv");
        assertEquals(1, stats.modifiers(EncumbranceSystem.MOVE_SPEED).size());
        assertEquals(3.75, stats.get(EncumbranceSystem.MOVE_SPEED), 1e-9);
        assertEquals(17.0, stats.get(EncumbranceSystem.EVASION), 1e-9, "Ausweichen −15 % bei Overburdened");

        // Zurück unter 75 %: alle Debuffs verschwinden, die Basiswerte gelten exakt.
        inventory.tryExtract("ore.iron", 2);
        assertEquals(EncumbranceSystem.Load.NORMAL,
                system.update(EncumbranceSystem.totalWeight(inventory, loadout)));
        assertEquals(5.0, stats.get(EncumbranceSystem.MOVE_SPEED), 0.0);
        assertEquals(20.0, stats.get(EncumbranceSystem.EVASION), 0.0);
        assertTrue(stats.modifiers(EncumbranceSystem.MOVE_SPEED).isEmpty());
        assertTrue(stats.modifiers(EncumbranceSystem.EVASION).isEmpty());
    }

    @Test
    void exactlyFullCapacityIsEncumberedNotOverburdenedAndOnlyStrictlyAboveIsOverburdened() {
        StatContainer stats = stats();
        EncumbranceSystem system = new EncumbranceSystem(stats, EncumbranceSystem.Rules.DEFAULT);

        assertEquals(EncumbranceSystem.Load.ENCUMBERED, system.update(100.0));
        assertFalse(hasSource(stats, EncumbranceSystem.MOVE_SPEED, "Overburdened"));
        assertEquals(4.5, stats.get(EncumbranceSystem.MOVE_SPEED), 1e-9);

        assertEquals(EncumbranceSystem.Load.OVERBURDENED, system.update(Math.nextUp(100.0)));
        assertEquals(3.75, stats.get(EncumbranceSystem.MOVE_SPEED), 1e-9);
    }

    @Test
    void rejectsContainerWithoutRequiredStatsAndInvalidThresholds() {
        StatContainer incomplete = new StatContainer();
        incomplete.defineBase(EncumbranceSystem.CARRY_CAPACITY, 100.0);
        assertThrows(IllegalArgumentException.class,
                () -> new EncumbranceSystem(incomplete, EncumbranceSystem.Rules.DEFAULT));
        assertThrows(IllegalArgumentException.class,
                () -> new EncumbranceSystem.Rules(1.0, 0.75, 0.1, 0.25, 0.05, 0.15));
    }
}

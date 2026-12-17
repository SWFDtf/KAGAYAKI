package de.swfdtf.gameplay;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft Crafting, Tag-Platzhalter und atomare Transaktion ({@code #4045}). */
class RecipeRegistryTest {

    private ItemRegistry items;
    private RecipeRegistry recipes;
    private SlotInventory inventory;
    private SeededRandom random;

    @BeforeEach
    void setUp() {
        items = new ItemRegistry();
        items.register(new ItemDefinition("oak_log", ItemCategory.MATERIAL, 64, 0.1, Set.of("AnyWood")));
        items.register(new ItemDefinition("birch_log", ItemCategory.MATERIAL, 64, 0.1, Set.of("AnyWood")));
        items.register(new ItemDefinition("iron_ore", ItemCategory.MATERIAL, 64, 0.1, Set.of("Ore")));
        items.register(new ItemDefinition("sword", ItemCategory.WEAPON, 1, 1.0, Set.of()));
        recipes = new RecipeRegistry();
        inventory = new SlotInventory(8, UUID::randomUUID);
        random = new SeededRandom(7L);
    }

    private static Recipe sword(int permille) {
        TreeMap<String, Integer> inputs = new TreeMap<>(Map.of("#AnyWood", 2, "iron_ore", 1));
        return new Recipe("sword", inputs, "sword", 1, permille);
    }

    private void fill(String... defIds) {
        for (String id : defIds) {
            inventory.tryInsert(ItemInstance.of(UUID.randomUUID(), items.get(id), 1));
        }
    }

    @Test
    void craftConsumesIngredientsByTagAndPlacesResultAtomically() {
        recipes.register(sword(1000), null);
        fill("oak_log", "birch_log", "iron_ore");

        assertEquals(RecipeRegistry.Outcome.CRAFTED,
                recipes.craft("sword", inventory, items, Set.of(), random, UUID::randomUUID));

        assertEquals(0, inventory.count("oak_log"));
        assertEquals(0, inventory.count("birch_log"));
        assertEquals(0, inventory.count("iron_ore"));
        assertEquals(1, inventory.count("sword"));
    }

    @Test
    void missingIngredientsLeaveInventoryUnchanged() {
        recipes.register(sword(1000), null);
        fill("oak_log", "iron_ore");
        List<ItemInstance> before = inventory.contents();

        assertEquals(RecipeRegistry.Outcome.MISSING_INGREDIENTS,
                recipes.craft("sword", inventory, items, Set.of(), random, UUID::randomUUID));
        assertEquals(before, inventory.contents());
    }

    @Test
    void lockedRecipeNeedsRequiredFlag() {
        recipes.register(sword(1000), "smithy");
        fill("oak_log", "birch_log", "iron_ore");

        assertEquals(RecipeRegistry.Outcome.LOCKED,
                recipes.craft("sword", inventory, items, Set.of(), random, UUID::randomUUID));
        assertEquals(RecipeRegistry.Outcome.CRAFTED,
                recipes.craft("sword", inventory, items, Set.of("smithy"), random, UUID::randomUUID));
    }

    @Test
    void failedRollConsumesIngredientsWithoutResult() {
        recipes.register(sword(0), null);
        fill("oak_log", "birch_log", "iron_ore");

        assertEquals(RecipeRegistry.Outcome.FAILED_ROLL,
                recipes.craft("sword", inventory, items, Set.of(), random, UUID::randomUUID));
        assertEquals(0, inventory.count("oak_log") + inventory.count("birch_log") + inventory.count("iron_ore"));
        assertEquals(0, inventory.count("sword"));
    }

    @Test
    void fullTargetBlocksResultAndKeepsIngredients() {
        SlotInventory tight = new SlotInventory(8, 10.0, UUID::randomUUID);
        ItemRegistry heavyItems = new ItemRegistry();
        heavyItems.register(new ItemDefinition("oak_log", ItemCategory.MATERIAL, 64, 0.1, Set.of("AnyWood")));
        heavyItems.register(new ItemDefinition("birch_log", ItemCategory.MATERIAL, 64, 0.1, Set.of("AnyWood")));
        heavyItems.register(new ItemDefinition("iron_ore", ItemCategory.MATERIAL, 64, 0.1, Set.of("Ore")));
        heavyItems.register(new ItemDefinition("sword", ItemCategory.WEAPON, 1, 50.0, Set.of()));
        recipes.register(sword(1000), null);
        tight.tryInsert(ItemInstance.of(UUID.randomUUID(), heavyItems.get("oak_log"), 1));
        tight.tryInsert(ItemInstance.of(UUID.randomUUID(), heavyItems.get("birch_log"), 1));
        tight.tryInsert(ItemInstance.of(UUID.randomUUID(), heavyItems.get("iron_ore"), 1));
        List<ItemInstance> before = tight.contents();

        assertEquals(RecipeRegistry.Outcome.OUTPUT_BLOCKED,
                recipes.craft("sword", tight, heavyItems, Set.of(), random, UUID::randomUUID));
        assertEquals(before, tight.contents());
        assertTrue(tight.count("sword") == 0);
    }
}

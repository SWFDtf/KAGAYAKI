package de.swfdtf.gameplay;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanz {@code #4023}: Round-Trip JSON/Binär erhält alle Instanzwerte bei gleicher Definitionsreferenz. */
class ItemInstanceCodecTest {

    private static ItemRegistry registry() {
        ItemRegistry registry = new ItemRegistry();
        registry.register(new ItemDefinition("sword.iron", ItemCategory.WEAPON, 1, 3.5, Set.of("melee", "metal")));
        registry.register(new ItemDefinition("herb.red", ItemCategory.MATERIAL, 99, 0.1, Set.of("alchemy")));
        return registry;
    }

    private static ItemInstance richInstance(ItemRegistry registry) {
        TreeMap<String, TagValue> enchant = new TreeMap<>();
        enchant.put("id", TagValue.of("fire"));
        enchant.put("level", TagValue.of(3));
        TagValue.CompoundTag data = TagValue.CompoundTag.EMPTY
                .with("affixes", new TagValue.ListTag(List.of(TagValue.of("sharp"), TagValue.of("of_the_bear"))))
                .with("enchant", new TagValue.CompoundTag(enchant))
                .with("kills", TagValue.of(Long.MAX_VALUE - 7))
                .with("crit", TagValue.of(0.1 + 0.2))
                .with("negZero", TagValue.of(-0.0))
                .with("tiny", TagValue.of(Double.MIN_VALUE))
                .with("nan", TagValue.of(Double.NaN))
                .with("soulbound", TagValue.of(true))
                .with("engraving", TagValue.of("Für Schneewittchen ✿ \"\\n\""));
        return new ItemInstance(UUID.fromString("0f8fad5b-d9cb-469f-a165-70867728950e"),
                registry.get("sword.iron"), 1, 87, data);
    }

    @Test
    void jsonRoundTripPreservesAllInstanceValuesAndDefinitionReference() {
        ItemRegistry registry = registry();
        ItemInstance original = richInstance(registry);
        String json = ItemInstanceCodec.toJson(original);
        ItemInstance restored = ItemInstanceCodec.fromJson(json, registry);

        assertEquals(original, restored);
        assertSame(registry.get("sword.iron"), restored.definition(), "Definition muss die Registry-Referenz sein");
        assertEquals(original.uuid(), restored.uuid());
        assertEquals(87, restored.durability());
        assertEquals(Long.MAX_VALUE - 7, ((TagValue.LongTag) restored.data().get("kills")).value());
        assertEquals(Double.doubleToRawLongBits(0.1 + 0.2),
                Double.doubleToRawLongBits(((TagValue.DoubleTag) restored.data().get("crit")).value()));
        assertEquals(Double.doubleToRawLongBits(-0.0),
                Double.doubleToRawLongBits(((TagValue.DoubleTag) restored.data().get("negZero")).value()));
        assertEquals(json, ItemInstanceCodec.toJson(restored), "Re-Serialisierung ist identisch");
    }

    @Test
    void binaryRoundTripIsBitExactAndKeepsDefinitionReference() {
        ItemRegistry registry = registry();
        ItemInstance original = richInstance(registry);
        byte[] bytes = ItemInstanceCodec.toBinary(original);
        ItemInstance restored = ItemInstanceCodec.fromBinary(bytes, registry);
        assertEquals(original, restored);
        assertSame(registry.get("sword.iron"), restored.definition());
        assertArrayEquals(bytes, ItemInstanceCodec.toBinary(restored));

        ItemInstance herbs = ItemInstance.of(UUID.randomUUID(), registry.get("herb.red"), 42);
        ItemInstance herbsBack = ItemInstanceCodec.fromBinary(ItemInstanceCodec.toBinary(herbs), registry);
        assertEquals(herbs, herbsBack);
        assertSame(herbs.definition(), herbsBack.definition());
        assertEquals(ItemInstance.NO_DURABILITY, herbsBack.durability());
    }

    @Test
    void definitionsAreImmutableAndRegistryGuardsIds() {
        ItemRegistry registry = registry();
        ItemDefinition sword = registry.get("sword.iron");
        assertThrows(UnsupportedOperationException.class, () -> sword.tags().add("x"));
        assertSame(sword, registry.register(new ItemDefinition("sword.iron", ItemCategory.WEAPON, 1, 3.5,
                Set.of("metal", "melee"))));
        assertThrows(IllegalArgumentException.class, () -> registry.register(
                new ItemDefinition("sword.iron", ItemCategory.WEAPON, 2, 3.5, Set.of())));
        assertThrows(IllegalArgumentException.class, () -> ItemInstance.of(UUID.randomUUID(), sword, 2));

        ItemRegistry other = new ItemRegistry();
        String json = ItemInstanceCodec.toJson(richInstance(registry));
        assertThrows(IllegalArgumentException.class, () -> ItemInstanceCodec.fromJson(json, other));
        byte[] truncated = new byte[10];
        assertThrows(IllegalArgumentException.class, () -> ItemInstanceCodec.fromBinary(truncated, registry));
        assertTrue(sword.hasTag("metal"));
    }
}

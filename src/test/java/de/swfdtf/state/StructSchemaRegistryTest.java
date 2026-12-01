package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests der Schema-Versionierung und Migrations-Hooks ({@code #1039}).
 */
class StructSchemaRegistryTest {

    private static final StructSchema PLAYER_V1 = StructSchema.struct("Player", 1,
            "name", "String", "hp", "Int", "speed", "Float", "flags", "List[String]");
    private static final StructSchema PLAYER_V2 = StructSchema.struct("Player", 2,
            "name", "String", "health", "Int", "speed", "Float", "flags", "List[String]");
    private static final StructSchema MOOD_V1 = StructSchema.enumeration("Mood", 1, "Happy", "Sad");
    private static final StructSchema MOOD_V2 = StructSchema.enumeration("Mood", 2, "Joyful", "Sad");

    /** Migrations-Hooks wie {@code @migrate(from=1, to=2)} im Skript. */
    static final class Hooks {
        @Migrate(type = "Player", from = 1, to = 2)
        Map<String, Object> renameHpToHealth(Map<String, Object> v1) {
            Map<String, Object> v2 = new LinkedHashMap<>();
            for (Map.Entry<String, Object> e : v1.entrySet()) {
                v2.put("hp".equals(e.getKey()) ? "health" : e.getKey(), e.getValue());
            }
            return v2;
        }

        @Migrate(type = "Mood", from = 1, to = 2)
        Map<String, Object> renameHappy(Map<String, Object> v1) {
            return "Happy".equals(v1.get(StructSchemaRegistry.VARIANT_FIELD))
                    ? Map.of(StructSchemaRegistry.VARIANT_FIELD, "Joyful") : v1;
        }
    }

    /**
     * Akzeptanz {@code #1039}: Laden eines v1-Saves nach Umbenennung eines Struct-Feldes migriert alle Instanzen
     * verlustfrei nach v2.
     */
    @Test
    void loadingV1SaveAfterFieldRenameMigratesAllInstancesLosslesslyToV2() {
        StructSchemaRegistry v1 = new StructSchemaRegistry().register(PLAYER_V1).register(MOOD_V1);
        List<StructSchemaRegistry.Instance> original = new ArrayList<>();
        for (int i = 0; i < 250; i++) {
            Map<String, Object> fields = new LinkedHashMap<>();
            fields.put("name", "hero-" + i);
            fields.put("hp", (long) (i * 7 - 300));
            fields.put("speed", i * 0.1 + Math.ulp(1.0));
            fields.put("flags", List.of("f" + i, "g"));
            original.add(new StructSchemaRegistry.Instance("Player", fields));
            original.add(new StructSchemaRegistry.Instance("Mood",
                    Map.of(StructSchemaRegistry.VARIANT_FIELD, i % 2 == 0 ? "Happy" : "Sad")));
        }
        String v1Save = v1.toJson(original);
        assertTrue(v1Save.contains(PLAYER_V1.fingerprint()), "Fingerprint im Savegame verankert");

        StructSchemaRegistry v2 = new StructSchemaRegistry().register(PLAYER_V2).register(MOOD_V2)
                .registerMigrations(new Hooks());
        List<StructSchemaRegistry.Instance> loaded = v2.fromJson(v1Save);

        assertEquals(original.size(), loaded.size(), "alle Instanzen");
        for (int i = 0; i < original.size(); i++) {
            StructSchemaRegistry.Instance before = original.get(i);
            StructSchemaRegistry.Instance after = loaded.get(i);
            assertEquals(before.type(), after.type());
            if ("Player".equals(before.type())) {
                assertEquals(PLAYER_V2.fieldNames(), List.copyOf(after.fields().keySet()));
                assertEquals(before.fields().get("hp"), after.fields().get("health"));
                assertEquals(Long.class, after.fields().get("health").getClass());
                assertEquals(before.fields().get("name"), after.fields().get("name"));
                assertEquals(Double.doubleToRawLongBits((Double) before.fields().get("speed")),
                        Double.doubleToRawLongBits((Double) after.fields().get("speed")));
                assertEquals(before.fields().get("flags"), after.fields().get("flags"));
            } else {
                Object variant = before.fields().get(StructSchemaRegistry.VARIANT_FIELD);
                assertEquals("Happy".equals(variant) ? "Joyful" : variant,
                        after.fields().get(StructSchemaRegistry.VARIANT_FIELD));
            }
        }
        // Erneutes Speichern/Laden in v2 ist ein No-Op.
        assertEquals(loaded, v2.fromJson(v2.toJson(loaded)));
    }

    @Test
    void fingerprintIsDeterministicAndDetectsUnversionedChanges() {
        assertEquals(PLAYER_V1.fingerprint(), StructSchema.struct("Player", 7,
                "name", "String", "hp", "Int", "speed", "Float", "flags", "List[String]").fingerprint());
        assertNotEquals(PLAYER_V1.fingerprint(), PLAYER_V2.fingerprint());
        assertEquals("STRUCT Player{name:String;hp:Int;speed:Float;flags:List[String];}", PLAYER_V1.canonicalForm());

        String save = new StructSchemaRegistry().register(PLAYER_V1)
                .toJson(List.of(new StructSchemaRegistry.Instance("Player",
                        Map.of("name", "a", "hp", 1L, "speed", 1.0, "flags", List.of()))));
        StructSchemaRegistry renamedWithoutBump = new StructSchemaRegistry()
                .register(StructSchema.struct("Player", 1, "name", "String", "health", "Int", "speed", "Float",
                        "flags", "List[String]"));
        assertThrows(StructSchemaRegistry.SchemaMigrationException.class, () -> renamedWithoutBump.fromJson(save));

        StructSchemaRegistry noHook = new StructSchemaRegistry().register(PLAYER_V2);
        assertThrows(StructSchemaRegistry.SchemaMigrationException.class, () -> noHook.fromJson(save));

        StructSchemaRegistry lossy = new StructSchemaRegistry().register(PLAYER_V2)
                .migration("Player", 1, 2, f -> {
                    f.remove("hp"); // verliert das Feld → muss abgelehnt werden
                    return f;
                });
        assertThrows(StructSchemaRegistry.SchemaMigrationException.class, () -> lossy.fromJson(save));
        assertFalse(save.isEmpty());
    }
}

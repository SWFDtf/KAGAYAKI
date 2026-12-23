package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests für die Hot-State-Preservation bei Live-Typ-Erweiterungen ({@code #1200}).
 */
class HotStateMigratorTest {

    private static final StructSchema PLAYER_V1 = new StructSchema(StructSchema.Kind.STRUCT, "Player", 1,
            List.of(new StructSchema.Field("hp", "Int"), new StructSchema.Field("pos", "Vec2")));

    private static final StructSchema PLAYER_V2 = new StructSchema(StructSchema.Kind.STRUCT, "Player", 2,
            List.of(new StructSchema.Field("hp", "Int"), new StructSchema.Field("pos", "Vec2"),
                    new StructSchema.Field("stamina", "Float")));

    @Test
    void addingOptionalFieldKeepsRunningHpAndPosition() {
        Map<String, Object> current = Map.of("hp", 87, "pos", "vec(4,9)");

        HotStateMigrator.Result result = HotStateMigrator.extend(PLAYER_V1, PLAYER_V2, current,
                Map.of("stamina", 100.0f));

        assertEquals(87, result.values().get("hp"));
        assertEquals("vec(4,9)", result.values().get("pos"));
        assertEquals(100.0f, result.values().get("stamina"));
        assertEquals(List.of("stamina"), result.added());
        assertEquals(List.of(), result.dropped());
    }

    @Test
    void newFieldWithoutDefaultIsRejectedAndChangedTypeIsReported() {
        Map<String, Object> current = Map.of("hp", 87, "pos", "vec(4,9)");
        assertThrows(IllegalArgumentException.class,
                () -> HotStateMigrator.extend(PLAYER_V1, PLAYER_V2, current, Map.of()));

        StructSchema hpAsFloat = new StructSchema(StructSchema.Kind.STRUCT, "Player", 3,
                List.of(new StructSchema.Field("hp", "Float"), new StructSchema.Field("pos", "Vec2")));
        HotStateMigrator.Result result = HotStateMigrator.extend(PLAYER_V1, hpAsFloat, current,
                Map.of("hp", 100.0f));
        assertEquals(100.0f, result.values().get("hp"));
        assertEquals(List.of("hp"), result.added());
        assertEquals(List.of("hp"), result.dropped());
    }
}
